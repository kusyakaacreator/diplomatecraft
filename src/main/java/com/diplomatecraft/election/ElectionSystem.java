package com.diplomatecraft.election;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Timed, persisted elections with live AI ballots and a two-candidate runoff below 45%. */
public class ElectionSystem {
    public static final int ELECTION_DURATION_TICKS = 2 * 60 * 20;
    public static final int RUNOFF_THRESHOLD_PERCENT = 45;
    private static final int VOTERS_PER_SECOND = 8;
    private static final int MAX_TURNOUT = 960;
    private final Random random = new Random();

    public enum UpdateKind { UPDATED, RUNOFF_STARTED, FINISHED }
    public record ElectionUpdate(ElectionType type, UpdateKind kind, String winnerName) {}

    public static class Candidate {
        public final String id;
        public final String displayName;
        public final String partyName;
        public int votes;
        public int supportWeight;
        public Candidate(String id, String displayName, String partyName, int votes) {
            this(id, displayName, partyName, votes, 50);
        }
        public Candidate(String id, String displayName, String partyName, int votes, int supportWeight) {
            this.id=id; this.displayName=displayName; this.partyName=partyName; this.votes=votes; this.supportWeight=Math.max(1,supportWeight);
        }
        public CompoundTag save() {
            CompoundTag tag=new CompoundTag(); tag.putString("Id",id); tag.putString("Name",displayName);
            tag.putString("Party",partyName); tag.putInt("Votes",votes); tag.putInt("Support",supportWeight); return tag;
        }
        public static Candidate load(CompoundTag tag) {
            return new Candidate(tag.getString("Id"),tag.getString("Name"),tag.getString("Party"),tag.getInt("Votes"),tag.contains("Support")?tag.getInt("Support"):50);
        }
    }

    public static class Election {
        public final UUID electionId;
        public final ElectionType type;
        public boolean open;
        public String winnerId="", winnerName="";
        public final List<Candidate> candidates=new ArrayList<>();
        public final Set<String> voterIds=new HashSet<>();
        public int round=1;
        public int ticksRemaining=ELECTION_DURATION_TICKS;
        private int ticksSinceBallot;
        public Election(UUID id,ElectionType type,boolean open){this.electionId=id;this.type=type;this.open=open;}
        public CompoundTag save(){
            CompoundTag tag=new CompoundTag();tag.putUUID("ElectionId",electionId);tag.putString("Type",type.name());tag.putBoolean("Open",open);
            tag.putString("WinnerId",winnerId);tag.putString("WinnerName",winnerName);tag.putInt("Round",round);tag.putInt("TicksRemaining",ticksRemaining);tag.putInt("TicksSinceBallot",ticksSinceBallot);
            ListTag cs=new ListTag();for(Candidate c:candidates)cs.add(c.save());tag.put("Candidates",cs);
            ListTag vs=new ListTag();for(String voter:voterIds)vs.add(StringTag.valueOf(voter));tag.put("Voters",vs);return tag;
        }
        public static Election load(CompoundTag tag){
            Election e=new Election(tag.hasUUID("ElectionId")?tag.getUUID("ElectionId"):UUID.randomUUID(),safeType(tag.getString("Type")),tag.getBoolean("Open"));
            e.winnerId=tag.getString("WinnerId");e.winnerName=tag.getString("WinnerName");e.round=Math.max(1,Math.min(2,tag.getInt("Round")));
            e.ticksRemaining=tag.contains("TicksRemaining")?Math.max(0,Math.min(ELECTION_DURATION_TICKS,tag.getInt("TicksRemaining"))):ELECTION_DURATION_TICKS;
            e.ticksSinceBallot=Math.max(0,tag.getInt("TicksSinceBallot"));
            ListTag cs=tag.getList("Candidates",Tag.TAG_COMPOUND);for(int i=0;i<cs.size();i++)e.candidates.add(Candidate.load(cs.getCompound(i)));
            ListTag vs=tag.getList("Voters",Tag.TAG_STRING);for(int i=0;i<vs.size();i++)e.voterIds.add(vs.getString(i));return e;
        }
    }

    private Election presidentElection, primeMinisterElection;
    private String currentPresidentName="", currentPrimeMinisterName="";
    public Election getOrCreateElection(ElectionType type){
        if(type==ElectionType.PRESIDENT){if(presidentElection==null)presidentElection=new Election(UUID.randomUUID(),type,false);return presidentElection;}
        if(primeMinisterElection==null)primeMinisterElection=new Election(UUID.randomUUID(),type,false);return primeMinisterElection;
    }
    public boolean nominateCandidate(ElectionType type,String id,String name,String party){
        Election election=getOrCreateElection(type);if(!election.open||id==null||id.isBlank())return false;
        if(election.candidates.stream().anyMatch(c->c.id.equals(id)))return false;
        election.candidates.add(new Candidate(id,name==null?id:name,party==null?"":party,0,50));return true;
    }
    /** Opens the election and installs AI/player candidates. */
    public boolean startElection(ElectionType type,List<Candidate> candidates){
        if(candidates==null||candidates.size()<2)return false;
        Election election=new Election(UUID.randomUUID(),type,true);
        for(Candidate candidate:candidates){if(candidate!=null&&candidate.id!=null&&!candidate.id.isBlank()&&election.candidates.stream().noneMatch(c->c.id.equals(candidate.id)))election.candidates.add(new Candidate(candidate.id,candidate.displayName,candidate.partyName,0,candidate.supportWeight));}
        if(election.candidates.size()<2)return false;
        if(type==ElectionType.PRESIDENT)presidentElection=election;else primeMinisterElection=election;
        return true;
    }
    public boolean castVote(ElectionType type,String voterId,String candidateId){
        Election election=getOrCreateElection(type);if(!election.open||voterId==null||voterId.isBlank()||election.voterIds.contains(voterId))return false;
        for(Candidate candidate:election.candidates)if(candidate.id.equals(candidateId)){candidate.votes++;election.voterIds.add(voterId);return true;}return false;
    }
    /** Call on the server thread once each server tick. */
    public List<ElectionUpdate> tick(){
        List<ElectionUpdate> updates=new ArrayList<>(2);
        tickOne(presidentElection,updates);tickOne(primeMinisterElection,updates);return updates;
    }
    private void tickOne(Election election,List<ElectionUpdate> updates){
        if(election==null||!election.open)return;
        election.ticksRemaining=Math.max(0,election.ticksRemaining-1);
        election.ticksSinceBallot++;
        if(election.ticksSinceBallot>=20&&election.voterIds.size()<MAX_TURNOUT){
            election.ticksSinceBallot=0;
            for(int i=0;i<VOTERS_PER_SECOND&&election.voterIds.size()<MAX_TURNOUT;i++)castAIBallot(election);
            updates.add(new ElectionUpdate(election.type,UpdateKind.UPDATED,""));
        }
        if(election.ticksRemaining==0)resolve(election,updates);
    }
    private void castAIBallot(Election election){
        if(election.candidates.isEmpty())return;
        long total=election.candidates.stream().mapToLong(c->Math.max(1,c.supportWeight)).sum();
        long roll=(long)(random.nextDouble()*total);
        for(Candidate c:election.candidates){roll-=Math.max(1,c.supportWeight);if(roll<0){c.votes++;return;}}
        election.candidates.get(election.candidates.size()-1).votes++;
    }
    private void resolve(Election election,List<ElectionUpdate> updates){
        Candidate winner=election.candidates.stream().max(Comparator.comparingInt(c->c.votes)).orElse(null);
        int total=election.candidates.stream().mapToInt(c->c.votes).sum();
        int share=winner==null||total==0?0:(winner.votes*100/total);
        if(election.round==1&&share<RUNOFF_THRESHOLD_PERCENT&&election.candidates.size()>1){
            List<Candidate> top=election.candidates.stream().sorted(Comparator.comparingInt((Candidate c)->c.votes).reversed()).limit(2).toList();
            election.candidates.clear();for(Candidate candidate:top)election.candidates.add(new Candidate(candidate.id,candidate.displayName,candidate.partyName,0,candidate.supportWeight));
            election.voterIds.clear();election.round=2;election.ticksRemaining=ELECTION_DURATION_TICKS;election.ticksSinceBallot=0;
            updates.add(new ElectionUpdate(election.type,UpdateKind.RUNOFF_STARTED,""));return;
        }
        election.open=false;
        if(winner!=null){election.winnerId=winner.id;election.winnerName=winner.displayName;if(election.type==ElectionType.PRESIDENT)currentPresidentName=winner.displayName;else currentPrimeMinisterName=winner.displayName;}
        updates.add(new ElectionUpdate(election.type,UpdateKind.FINISHED,winner==null?"":winner.displayName));
    }
    /** Legacy manual close; same 45% runoff rule applies. */
    public Optional<Candidate> finishAndCountVotes(ElectionType type){
        Election election=getOrCreateElection(type);if(!election.open)return Optional.empty();List<ElectionUpdate> updates=new ArrayList<>();election.ticksRemaining=0;resolve(election,updates);
        return election.open?Optional.empty():election.candidates.stream().filter(c->c.id.equals(election.winnerId)).findFirst();
    }
    public Election startRepeatElection(ElectionType type){Election e=new Election(UUID.randomUUID(),type,true);if(type==ElectionType.PRESIDENT)presidentElection=e;else primeMinisterElection=e;return e;}
    public String getCurrentPresidentName(){return currentPresidentName;}
    public String getCurrentPrimeMinisterName(){return currentPrimeMinisterName;}
    public CompoundTag save(){CompoundTag tag=new CompoundTag();tag.putString("President",currentPresidentName);tag.putString("PrimeMinister",currentPrimeMinisterName);if(presidentElection!=null)tag.put("PresElection",presidentElection.save());if(primeMinisterElection!=null)tag.put("PmElection",primeMinisterElection.save());return tag;}
    public void load(CompoundTag tag){currentPresidentName=tag.getString("President");currentPrimeMinisterName=tag.getString("PrimeMinister");if(tag.contains("PresElection"))presidentElection=Election.load(tag.getCompound("PresElection"));if(tag.contains("PmElection"))primeMinisterElection=Election.load(tag.getCompound("PmElection"));}
    private static ElectionType safeType(String value){try{return ElectionType.valueOf(value);}catch(IllegalArgumentException ex){return ElectionType.PRESIDENT;}}
}
