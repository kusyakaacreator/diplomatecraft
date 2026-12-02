package com.diplomatecraft.legislation;

import com.diplomatecraft.politics.Ideology;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Bills and a reproducible, saved 60-seat parliament ballot for each submitted bill. */
public class LegislationSystem {
    public enum SeatVote { FOR, AGAINST, NOT_VOTED, ABSENT }

    public static final class ParliamentSeat {
        public final int index;
        public final int x;
        public final int y;
        public final String partyName;
        public SeatVote vote;

        private ParliamentSeat(int index, int x, int y, String partyName, SeatVote vote) {
            this.index = index; this.x = x; this.y = y; this.partyName = partyName; this.vote = vote;
        }
        private CompoundTag save() {
            CompoundTag tag = new CompoundTag(); tag.putInt("Index", index); tag.putInt("X", x); tag.putInt("Y", y);
            tag.putString("Party", partyName); tag.putString("Vote", vote.name()); return tag;
        }
        private static ParliamentSeat load(CompoundTag tag) {
            SeatVote vote;
            try { vote = SeatVote.valueOf(tag.getString("Vote")); }
            catch (IllegalArgumentException ex) { vote = SeatVote.NOT_VOTED; }
            return new ParliamentSeat(tag.getInt("Index"), tag.getInt("X"), tag.getInt("Y"), tag.getString("Party"), vote);
        }
    }

    public static class Bill {
        public final UUID id;
        public String title;
        public String description;
        public String authorName;
        public String authorParty;
        public BillStatus status;
        public int votesFor;
        public int votesAgainst;
        public int votesAbstain;
        public final Set<String> voters = new HashSet<>();
        public final List<ParliamentSeat> seats = new ArrayList<>();
        public boolean parliamentReady;
        public boolean tyrannyVote;

        public Bill(UUID id, String title, String description, String authorName, BillStatus status) {
            this.id = id; this.title = title; this.description = description; this.authorName = authorName; this.status = status;
            this.authorParty = authorName;
        }
        public List<ParliamentSeat> seats() { return Collections.unmodifiableList(seats); }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag(); tag.putUUID("Id", id); tag.putString("Title", title);
            tag.putString("Description", description); tag.putString("Author", authorName);
            tag.putString("AuthorParty", authorParty); tag.putString("Status", status.name());
            tag.putInt("For", votesFor); tag.putInt("Against", votesAgainst); tag.putInt("Abstain", votesAbstain);
            tag.putBoolean("ParliamentReady", parliamentReady); tag.putBoolean("TyrannyVote", tyrannyVote);
            ListTag vList = new ListTag();
            for (String voter : voters) { CompoundTag row = new CompoundTag(); row.putString("Voter", voter); vList.add(row); }
            tag.put("Voters", vList);
            ListTag seatList = new ListTag(); for (ParliamentSeat seat : seats) seatList.add(seat.save());
            tag.put("ParliamentSeats", seatList); return tag;
        }

        public static Bill load(CompoundTag tag) {
            Bill bill = new Bill(tag.hasUUID("Id") ? tag.getUUID("Id") : UUID.randomUUID(), tag.getString("Title"),
                    tag.getString("Description"), tag.getString("Author"), readStatus(tag.getString("Status")));
            bill.authorParty = tag.contains("AuthorParty") ? tag.getString("AuthorParty") : bill.authorName;
            bill.votesFor = tag.getInt("For"); bill.votesAgainst = tag.getInt("Against"); bill.votesAbstain = tag.getInt("Abstain");
            bill.parliamentReady = tag.getBoolean("ParliamentReady"); bill.tyrannyVote = tag.getBoolean("TyrannyVote");
            ListTag vList = tag.getList("Voters", Tag.TAG_COMPOUND);
            for (int i = 0; i < vList.size(); i++) bill.voters.add(vList.getCompound(i).getString("Voter"));
            ListTag seatList = tag.getList("ParliamentSeats", Tag.TAG_COMPOUND);
            for (int i = 0; i < seatList.size(); i++) bill.seats.add(ParliamentSeat.load(seatList.getCompound(i)));
            return bill;
        }
    }

    private static final String[] DEFAULT_PARTIES = {"Civic Union", "People's Front", "National Bloc", "Reform Party"};
    // Row lengths form a compact semicircular chamber, similar to the supplied seating chart.
    private static final int[] ROW_LENGTHS = {5, 7, 9, 11, 13, 15};
    private final List<Bill> bills = new ArrayList<>();
    private final List<Bill> enactedLaws = new ArrayList<>();
    private final Random random = new Random();

    public Bill createBill(String title, String description, String authorName) {
        return createBill(title, description, authorName, authorName);
    }

    public Bill createBill(String title, String description, String authorName, String authorParty) {
        Bill bill = new Bill(UUID.randomUUID(), title, description, authorName, BillStatus.DRAFT);
        bill.authorParty = authorParty == null || authorParty.isBlank() ? authorName : authorParty;
        bills.add(bill);
        return bill;
    }

    /** Start parliamentary review. Attendance and AI votes are randomized but then persisted. */
    public boolean submitToVote(UUID billId) { return submitToVote(billId, Arrays.asList(DEFAULT_PARTIES), Map.of(), false); }

    public boolean submitToVote(UUID billId, List<String> parties, Map<String, Ideology> ideologies, boolean tyranny) {
        Optional<Bill> found = findBill(billId);
        if (found.isEmpty()) return false;
        Bill bill = found.get();
        if (bill.status != BillStatus.DRAFT && bill.status != BillStatus.RECONSIDERATION) return false;
        bill.votesFor = 0; bill.votesAgainst = 0; bill.votesAbstain = 0; bill.voters.clear(); bill.seats.clear();
        bill.tyrannyVote = tyranny; bill.status = BillStatus.VOTING;
        List<String> roster = parties == null || parties.isEmpty() ? List.of(DEFAULT_PARTIES) : parties.stream().filter(p -> p != null && !p.isBlank()).distinct().toList();
        if (roster.isEmpty()) roster = List.of("Independent MPs");
        int quality = assessBillQuality(bill.title, bill.description);
        int seatIndex = 0;
        for (int row = 0; row < ROW_LENGTHS.length; row++) {
            int count = ROW_LENGTHS[row];
            for (int col = 0; col < count; col++) {
                String party = roster.get(seatIndex % roster.size());
                SeatVote vote;
                if (random.nextInt(100) < 9) {
                    vote = SeatVote.ABSENT;
                } else if (random.nextInt(100) < 5) {
                    vote = SeatVote.NOT_VOTED;
                } else {
                    int support = tyranny ? 999 : supportChance(quality, party, bill.authorParty, ideologies);
                    vote = random.nextInt(1000) < support ? SeatVote.FOR : SeatVote.AGAINST;
                }
                int x = col - count / 2;
                int y = row;
                ParliamentSeat seat = new ParliamentSeat(seatIndex++, x, y, party, vote);
                bill.seats.add(seat);
                countVote(bill, vote);
            }
        }
        bill.parliamentReady = true;
        return true;
    }

    public boolean vote(UUID billId, String voterId, VoteChoice choice) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.VOTING || voterId == null || voterId.isBlank() || choice == null || !bill.voters.add(voterId)) return false;
        SeatVote vote = switch (choice) { case FOR -> SeatVote.FOR; case AGAINST -> SeatVote.AGAINST; case ABSTAIN -> SeatVote.NOT_VOTED; };
        // A connected player vote replaces one random AI vote so totals still represent 60 seats.
        int replace = -1;
        for (int i = bill.seats.size() - 1; i >= 0; i--) {
            ParliamentSeat seat = bill.seats.get(i);
            if (seat.vote == SeatVote.FOR || seat.vote == SeatVote.AGAINST || seat.vote == SeatVote.NOT_VOTED) { replace = i; break; }
        }
        if (replace >= 0) {
            ParliamentSeat seat = bill.seats.get(replace);
            decrementVote(bill, seat.vote); seat.vote = vote;
        }
        countVote(bill, vote);
        return true;
    }

    public boolean tallyVotes(UUID billId) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.VOTING || !bill.parliamentReady) return false;
        bill.status = bill.votesFor > bill.votesAgainst ? BillStatus.PASSED_AWAITING_SIGNATURE : BillStatus.REJECTED;
        return true;
    }

    public boolean signByPresident(UUID billId) {
        Optional<Bill> opt = findBill(billId); if (opt.isEmpty()) return false;
        Bill bill = opt.get(); if (bill.status != BillStatus.PASSED_AWAITING_SIGNATURE) return false;
        bill.status = BillStatus.ENACTED;
        if (enactedLaws.stream().noneMatch(law -> law.id.equals(bill.id))) enactedLaws.add(bill);
        return true;
    }
    public boolean vetoByPresident(UUID billId) {
        Optional<Bill> opt = findBill(billId); if (opt.isEmpty()) return false;
        Bill bill = opt.get(); if (bill.status != BillStatus.PASSED_AWAITING_SIGNATURE) return false;
        bill.status = BillStatus.VETOED; return true;
    }
    public boolean sendToReconsideration(UUID billId) {
        Optional<Bill> opt = findBill(billId); if (opt.isEmpty()) return false;
        Bill bill = opt.get(); if (bill.status != BillStatus.VETOED) return false;
        bill.status = BillStatus.RECONSIDERATION; bill.parliamentReady = false; bill.seats.clear(); return true;
    }
    public Optional<Bill> findBill(UUID billId) { return bills.stream().filter(bill -> bill.id.equals(billId)).findFirst(); }
    public List<Bill> getBills() { return Collections.unmodifiableList(bills); }
    public List<Bill> getEnactedLaws() { return Collections.unmodifiableList(enactedLaws); }
    public Optional<Bill> getActiveBill() { return bills.stream().filter(bill -> bill.status == BillStatus.VOTING).max(Comparator.comparingLong(bill -> bill.id.getLeastSignificantBits())); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag(); ListTag billList = new ListTag();
        for (Bill bill : bills) billList.add(bill.save()); tag.put("Bills", billList);
        ListTag enactedList = new ListTag(); for (Bill law : enactedLaws) enactedList.add(law.save()); tag.put("EnactedLaws", enactedList);
        return tag;
    }
    public void load(CompoundTag tag) {
        bills.clear(); enactedLaws.clear();
        ListTag billList = tag.getList("Bills", Tag.TAG_COMPOUND);
        for (int i = 0; i < billList.size(); i++) bills.add(Bill.load(billList.getCompound(i)));
        ListTag enactedList = tag.getList("EnactedLaws", Tag.TAG_COMPOUND);
        for (int i = 0; i < enactedList.size(); i++) enactedLaws.add(Bill.load(enactedList.getCompound(i)));
    }

    private static int assessBillQuality(String title, String description) {
        String text = ((title == null ? "" : title) + " " + (description == null ? "" : description)).toLowerCase(Locale.ROOT);
        int score = 50;
        for (String word : new String[]{"health", "education", "jobs", "housing", "rights", "welfare", "infrastructure", "safety", "environment", "anti-corruption", "public"}) if (text.contains(word)) score += 7;
        for (String word : new String[]{"ban", "tax", "cut", "restrict", "mandatory", "privatize", "censorship", "abolish"}) if (text.contains(word)) score -= 5;
        return Math.max(10, Math.min(90, score));
    }
    private static int supportChance(int quality, String party, String author, Map<String, Ideology> ideologies) {
        int support = quality;
        if (party.equalsIgnoreCase(author)) support += 15;
        Ideology own = ideologies == null ? null : ideologies.get(party);
        Ideology authorIdeology = ideologies == null ? null : ideologies.get(author);
        if (own != null && authorIdeology != null && own != authorIdeology) support -= 12;
        return Math.max(5, Math.min(95, support)) * 10;
    }
    private static void countVote(Bill bill, SeatVote vote) {
        switch (vote) { case FOR -> bill.votesFor++; case AGAINST -> bill.votesAgainst++; case NOT_VOTED, ABSENT -> { } }
    }
    private static void decrementVote(Bill bill, SeatVote vote) {
        switch (vote) { case FOR -> bill.votesFor--; case AGAINST -> bill.votesAgainst--; case NOT_VOTED, ABSENT -> { } }
    }
    private static BillStatus readStatus(String value) {
        try { return BillStatus.valueOf(value); } catch (IllegalArgumentException ex) { return BillStatus.DRAFT; }
    }
}
