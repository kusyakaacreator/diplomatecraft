package com.diplomatecraft.politics;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class PoliticsSystem {
    public static class Coalition {
        public final UUID id;
        public String name;
        public final List<String> members = new ArrayList<>();
        public final Set<String> pendingInvites = new HashSet<>();
        public Coalition(UUID id, String name, String founderParty) {
            this.id=id; this.name=name;
            if (founderParty!=null&&!founderParty.isBlank()) members.add(founderParty);
        }
        public CompoundTag save() {
            CompoundTag tag=new CompoundTag();tag.putUUID("Id",id);tag.putString("Name",name);
            ListTag membersTag=new ListTag();for(String member:members){CompoundTag row=new CompoundTag();row.putString("Party",member);membersTag.add(row);}tag.put("Members",membersTag);
            ListTag invitesTag=new ListTag();for(String invite:pendingInvites){CompoundTag row=new CompoundTag();row.putString("Party",invite);invitesTag.add(row);}tag.put("Invites",invitesTag);return tag;
        }
        public static Coalition load(CompoundTag tag) {
            Coalition coalition=new Coalition(tag.hasUUID("Id")?tag.getUUID("Id"):UUID.randomUUID(),tag.getString("Name"),"");
            ListTag members=tag.getList("Members",Tag.TAG_COMPOUND);for(int i=0;i<members.size();i++)coalition.members.add(members.getCompound(i).getString("Party"));
            ListTag invites=tag.getList("Invites",Tag.TAG_COMPOUND);for(int i=0;i<invites.size();i++)coalition.pendingInvites.add(invites.getCompound(i).getString("Party"));return coalition;
        }
    }
    public static class Rally {
        public final UUID id; public final String reason; public final String relatedBillTitle; public final long createdGameTime;
        public Rally(UUID id,String reason,String relatedBillTitle,long createdGameTime){this.id=id;this.reason=reason;this.relatedBillTitle=relatedBillTitle;this.createdGameTime=createdGameTime;}
        public CompoundTag save(){CompoundTag tag=new CompoundTag();tag.putUUID("Id",id);tag.putString("Reason",reason);tag.putString("Bill",relatedBillTitle);tag.putLong("Time",createdGameTime);return tag;}
        public static Rally load(CompoundTag tag){return new Rally(tag.hasUUID("Id")?tag.getUUID("Id"):UUID.randomUUID(),tag.getString("Reason"),tag.getString("Bill"),tag.getLong("Time"));}
    }

    private final Map<String,Integer> partyRatings=new LinkedHashMap<>();
    private final Map<String,Ideology> partyIdeologies=new LinkedHashMap<>();
    private final List<Coalition> coalitions=new ArrayList<>();
    private UUID rulingCoalitionId;
    private String rulingPartyName="";
    private int publicUnrest=15;
    private final List<Rally> activeRallies=new ArrayList<>();

    public void registerOrUpdateParty(String partyName,Ideology ideology,int initialRating){
        if(partyName==null||partyName.isBlank())return;
        partyIdeologies.putIfAbsent(partyName,ideology==null?Ideology.DEMOCRACY:ideology);
        partyRatings.putIfAbsent(partyName,clampPercent(initialRating));
        if(rulingPartyName.isEmpty())rulingPartyName=partyName;
    }
    public int getPartyRating(String partyName){return partyRatings.getOrDefault(partyName,50);}
    public void adjustPartyRating(String partyName,int delta){if(partyName!=null&&!partyName.isBlank())partyRatings.put(partyName,clampPercent(getPartyRating(partyName)+delta));}
    public Ideology getPartyIdeology(String partyName){return partyIdeologies.getOrDefault(partyName,Ideology.DEMOCRACY);}
    public Map<String,Ideology> getPartyIdeologies(){return Collections.unmodifiableMap(partyIdeologies);}
    public void setPartyIdeology(String partyName,Ideology ideology){if(partyName==null||partyName.isBlank())return;partyIdeologies.put(partyName,ideology==null?Ideology.DEMOCRACY:ideology);}
    public int getPublicUnrest(){return publicUnrest;}
    public void adjustPublicUnrest(int delta){publicUnrest=clampPercent(publicUnrest+delta);}
    public Coalition createCoalition(String name,String founderParty){Coalition coalition=new Coalition(UUID.randomUUID(),name,founderParty);coalitions.add(coalition);if(rulingCoalitionId==null)rulingCoalitionId=coalition.id;return coalition;}
    public boolean inviteToCoalition(UUID coalitionId,String partyName){return findCoalition(coalitionId).map(c->{if(c.members.contains(partyName))return false;c.pendingInvites.add(partyName);return true;}).orElse(false);}
    public boolean respondToInvite(UUID coalitionId,String partyName,boolean accept){return findCoalition(coalitionId).map(c->{if(!c.pendingInvites.remove(partyName))return false;if(accept&&!c.members.contains(partyName))c.members.add(partyName);return true;}).orElse(false);}
    public boolean dissolveCoalition(UUID coalitionId){boolean removed=coalitions.removeIf(c->c.id.equals(coalitionId));if(removed&&coalitionId.equals(rulingCoalitionId))rulingCoalitionId=coalitions.isEmpty()?null:coalitions.get(0).id;return removed;}
    public boolean switchRulingCoalition(UUID coalitionId){Optional<Coalition> found=findCoalition(coalitionId);if(found.isEmpty())return false;rulingCoalitionId=coalitionId;if(!found.get().members.isEmpty())rulingPartyName=found.get().members.get(0);return true;}
    public void setRulingPartyName(String partyName){rulingPartyName=partyName==null?"":partyName;}
    public String getRulingPartyName(){return rulingPartyName;}
    public Optional<Coalition> getRulingCoalition(){return rulingCoalitionId==null?Optional.empty():findCoalition(rulingCoalitionId);}
    public List<Coalition> getCoalitions(){return Collections.unmodifiableList(coalitions);}
    public List<String> getOppositionParties(Collection<String> allParties){Set<String> government=new HashSet<>();if(!rulingPartyName.isEmpty())government.add(rulingPartyName);getRulingCoalition().ifPresent(c->government.addAll(c.members));List<String> result=new ArrayList<>();for(String p:allParties)if(!government.contains(p))result.add(p);return result;}
    public Rally startRally(String reason,String relatedBillTitle,long gameTime){Rally rally=new Rally(UUID.randomUUID(),reason,relatedBillTitle,gameTime);activeRallies.add(rally);adjustPublicUnrest(10);return rally;}
    public List<Rally> getActiveRallies(){return Collections.unmodifiableList(activeRallies);}
    private Optional<Coalition> findCoalition(UUID id){return coalitions.stream().filter(c->c.id.equals(id)).findFirst();}
    private static int clampPercent(int value){return Math.max(0,Math.min(100,value));}
    public CompoundTag save(){
        CompoundTag tag=new CompoundTag();tag.putInt("Unrest",publicUnrest);tag.putString("RulingParty",rulingPartyName);if(rulingCoalitionId!=null)tag.putUUID("RulingCoalition",rulingCoalitionId);
        ListTag parties=new ListTag();for(Map.Entry<String,Integer> entry:partyRatings.entrySet()){CompoundTag row=new CompoundTag();row.putString("Party",entry.getKey());row.putInt("Rating",entry.getValue());row.putString("Ideology",partyIdeologies.getOrDefault(entry.getKey(),Ideology.DEMOCRACY).name());parties.add(row);}tag.put("PartiesMeta",parties);
        ListTag coalitionTags=new ListTag();for(Coalition coalition:coalitions)coalitionTags.add(coalition.save());tag.put("Coalitions",coalitionTags);
        ListTag rallyTags=new ListTag();for(Rally rally:activeRallies)rallyTags.add(rally.save());tag.put("Rallies",rallyTags);return tag;
    }
    public void load(CompoundTag tag){
        partyRatings.clear();partyIdeologies.clear();coalitions.clear();activeRallies.clear();publicUnrest=clampPercent(tag.contains("Unrest")?tag.getInt("Unrest"):15);rulingPartyName=tag.getString("RulingParty");rulingCoalitionId=tag.hasUUID("RulingCoalition")?tag.getUUID("RulingCoalition"):null;
        ListTag parties=tag.getList("PartiesMeta",Tag.TAG_COMPOUND);for(int i=0;i<parties.size();i++){CompoundTag row=parties.getCompound(i);String party=row.getString("Party");if(!party.isBlank()){partyRatings.put(party,clampPercent(row.getInt("Rating")));partyIdeologies.put(party,Ideology.fromId(row.getString("Ideology")));}}
        ListTag coalitionTags=tag.getList("Coalitions",Tag.TAG_COMPOUND);for(int i=0;i<coalitionTags.size();i++)coalitions.add(Coalition.load(coalitionTags.getCompound(i)));
        ListTag rallyTags=tag.getList("Rallies",Tag.TAG_COMPOUND);for(int i=0;i<rallyTags.size();i++)activeRallies.add(Rally.load(rallyTags.getCompound(i)));
    }
}
