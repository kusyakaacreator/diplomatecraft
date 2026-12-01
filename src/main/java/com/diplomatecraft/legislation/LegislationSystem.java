package com.diplomatecraft.legislation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class LegislationSystem {

    public static class Bill {
        public final UUID id;
        public String title;
        public String description;
        public String authorName;
        public BillStatus status;
        public int votesFor;
        public int votesAgainst;
        public int votesAbstain;
        public final Set<String> voters = new HashSet<>();

        public Bill(UUID id, String title, String description, String authorName, BillStatus status) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.authorName = authorName;
            this.status = status;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putString("Title", title);
            tag.putString("Description", description);
            tag.putString("Author", authorName);
            tag.putString("Status", status.name());
            tag.putInt("For", votesFor);
            tag.putInt("Against", votesAgainst);
            tag.putInt("Abstain", votesAbstain);

            ListTag vList = new ListTag();
            for (String v : voters) {
                CompoundTag vt = new CompoundTag();
                vt.putString("Voter", v);
                vList.add(vt);
            }
            tag.put("Voters", vList);
            return tag;
        }

        public static Bill load(CompoundTag tag) {
            Bill b = new Bill(
                    tag.getUUID("Id"),
                    tag.getString("Title"),
                    tag.getString("Description"),
                    tag.getString("Author"),
                    BillStatus.valueOf(tag.getString("Status"))
            );
            b.votesFor = tag.getInt("For");
            b.votesAgainst = tag.getInt("Against");
            b.votesAbstain = tag.getInt("Abstain");

            ListTag vList = tag.getList("Voters", Tag.TAG_COMPOUND);
            for (int i = 0; i < vList.size(); i++) {
                b.voters.add(vList.getCompound(i).getString("Voter"));
            }
            return b;
        }
    }

    private final List<Bill> bills = new ArrayList<>();
    private final List<Bill> enactedLaws = new ArrayList<>();

    public Bill createBill(String title, String description, String authorName) {
        Bill bill = new Bill(UUID.randomUUID(), title, description, authorName, BillStatus.DRAFT);
        bills.add(bill);
        return bill;
    }

    public boolean submitToVote(UUID billId) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.DRAFT && bill.status != BillStatus.RECONSIDERATION) return false;
        bill.votesFor = 0;
        bill.votesAgainst = 0;
        bill.votesAbstain = 0;
        bill.voters.clear();
        bill.status = BillStatus.VOTING;
        return true;
    }

    public boolean vote(UUID billId, String voterId, VoteChoice choice) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.VOTING || voterId == null || voterId.isBlank()) return false;
        if (bill.voters.contains(voterId)) return false;

        switch (choice) {
            case FOR -> bill.votesFor++;
            case AGAINST -> bill.votesAgainst++;
            case ABSTAIN -> bill.votesAbstain++;
        }
        bill.voters.add(voterId);
        return true;
    }

    public boolean tallyVotes(UUID billId) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.VOTING) return false;

        if (bill.votesFor > bill.votesAgainst) {
            bill.status = BillStatus.PASSED_AWAITING_SIGNATURE;
        } else {
            bill.status = BillStatus.REJECTED;
        }
        return true;
    }

    public boolean signByPresident(UUID billId) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.PASSED_AWAITING_SIGNATURE) return false;

        bill.status = BillStatus.ENACTED;
        if (enactedLaws.stream().noneMatch(l -> l.id.equals(bill.id))) {
            enactedLaws.add(bill);
        }
        return true;
    }

    public boolean vetoByPresident(UUID billId) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.PASSED_AWAITING_SIGNATURE) return false;
        bill.status = BillStatus.VETOED;
        return true;
    }

    public boolean sendToReconsideration(UUID billId) {
        Optional<Bill> opt = findBill(billId);
        if (opt.isEmpty()) return false;
        Bill bill = opt.get();
        if (bill.status != BillStatus.VETOED) return false;
        bill.status = BillStatus.RECONSIDERATION;
        return true;
    }

    public Optional<Bill> findBill(UUID billId) {
        return bills.stream().filter(b -> b.id.equals(billId)).findFirst();
    }

    public List<Bill> getBills() {
        return Collections.unmodifiableList(bills);
    }

    public List<Bill> getEnactedLaws() {
        return Collections.unmodifiableList(enactedLaws);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag bList = new ListTag();
        for (Bill b : bills) bList.add(b.save());
        tag.put("Bills", bList);

        ListTag eList = new ListTag();
        for (Bill l : enactedLaws) eList.add(l.save());
        tag.put("EnactedLaws", eList);
        return tag;
    }

    public void load(CompoundTag tag) {
        bills.clear();
        enactedLaws.clear();
        ListTag bList = tag.getList("Bills", Tag.TAG_COMPOUND);
        for (int i = 0; i < bList.size(); i++) {
            bills.add(Bill.load(bList.getCompound(i)));
        }
        ListTag eList = tag.getList("EnactedLaws", Tag.TAG_COMPOUND);
        for (int i = 0; i < eList.size(); i++) {
            enactedLaws.add(Bill.load(eList.getCompound(i)));
        }
    }
}