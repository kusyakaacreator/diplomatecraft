package com.diplomatecraft.world;

import com.diplomatecraft.election.ElectionSystem;
import com.diplomatecraft.games.PoliticalGamesSystem;
import com.diplomatecraft.government.CabinetSystem;
import com.diplomatecraft.legislation.LegislationSystem;
import com.diplomatecraft.politics.PartyRelationsSystem;
import com.diplomatecraft.politics.PoliticsSystem;
import com.diplomatecraft.politics.AlliancePathSystem;
import com.diplomatecraft.war.CivilWarAndRegimeSystem;
import com.diplomatecraft.war.WarCampaignSystem;
import com.diplomatecraft.war.InterventionSystem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.Random;

public class DiplomateWorldData extends SavedData {
    public static final String DATA_NAME="diplomatecraft_1_1_0_data";
    private final ElectionSystem elections=new ElectionSystem();
    private final LegislationSystem legislation=new LegislationSystem();
    private final PoliticsSystem politics=new PoliticsSystem();
    private final PoliticalGamesSystem politicalGames=new PoliticalGamesSystem();
    private final SettlementAndEconomySystem settlementsAndEconomy=new SettlementAndEconomySystem();
    private final CivilWarAndRegimeSystem warAndRegime=new CivilWarAndRegimeSystem();
    private final WarCampaignSystem warCampaign=new WarCampaignSystem();
    private final InterventionSystem interventions=new InterventionSystem();
    private final CabinetSystem cabinet=new CabinetSystem();
    private final PartyRelationsSystem partyRelations=new PartyRelationsSystem();
    private final AlliancePathSystem alliancePaths=new AlliancePathSystem();
    private final GovernmentEventsSystem governmentEvents=new GovernmentEventsSystem();
    private final Random random=new Random();
    public static DiplomateWorldData get(MinecraftServer server){ServerLevel level=server.overworld();return level.getDataStorage().computeIfAbsent(DiplomateWorldData::load,DiplomateWorldData::new,DATA_NAME);}
    public ElectionSystem getElections(){return elections;} public LegislationSystem getLegislation(){return legislation;} public PoliticsSystem getPolitics(){return politics;} public AlliancePathSystem getAlliancePaths(){return alliancePaths;} public InterventionSystem getInterventions(){return interventions;}
    public PoliticalGamesSystem getPoliticalGames(){return politicalGames;} public SettlementAndEconomySystem getSettlementsAndEconomy(){return settlementsAndEconomy;}
    public CivilWarAndRegimeSystem getWarAndRegime(){return warAndRegime;} public WarCampaignSystem getWarCampaign(){return warCampaign;} public CabinetSystem getCabinet(){return cabinet;} public PartyRelationsSystem getPartyRelations(){return partyRelations;} public GovernmentEventsSystem getGovernmentEvents(){return governmentEvents;}
    public record CoupOutcome(boolean allowed,boolean succeeded,int newUnrest){}
    public CoupOutcome attemptCoup(String challengerParty){int unrest=politics.getPublicUnrest();if(unrest<=70)return new CoupOutcome(false,false,unrest);int chance=Math.min(85,35+(unrest-70));boolean succeeded=random.nextInt(100)<chance;if(succeeded){if(challengerParty!=null&&!challengerParty.isBlank()){politics.setRulingPartyName(challengerParty);politics.adjustPartyRating(challengerParty,10);}politics.adjustPublicUnrest(-35);}else politics.adjustPublicUnrest(10);setDirty();return new CoupOutcome(true,succeeded,politics.getPublicUnrest());}
    public CompoundTag save(){return save(new CompoundTag());}
    @Override public CompoundTag save(CompoundTag tag){tag.put("Elections",elections.save());tag.put("Legislation",legislation.save());tag.put("Politics",politics.save());tag.put("PoliticalGames",politicalGames.save());tag.put("SettlementsAndEconomy",settlementsAndEconomy.save());tag.put("WarAndRegime",warAndRegime.save());tag.put("WarCampaign",warCampaign.save());tag.put("Interventions",interventions.save());tag.put("Cabinet",cabinet.save());tag.put("PartyRelations",partyRelations.save());tag.put("AlliancePaths",alliancePaths.save());tag.put("GovernmentEvents",governmentEvents.save());return tag;}
    public static DiplomateWorldData load(CompoundTag tag){DiplomateWorldData data=new DiplomateWorldData();if(tag.contains("Elections"))data.elections.load(tag.getCompound("Elections"));if(tag.contains("Legislation"))data.legislation.load(tag.getCompound("Legislation"));if(tag.contains("Politics"))data.politics.load(tag.getCompound("Politics"));if(tag.contains("PoliticalGames"))data.politicalGames.load(tag.getCompound("PoliticalGames"));if(tag.contains("SettlementsAndEconomy"))data.settlementsAndEconomy.load(tag.getCompound("SettlementsAndEconomy"));if(tag.contains("WarAndRegime"))data.warAndRegime.load(tag.getCompound("WarAndRegime"));if(tag.contains("WarCampaign"))data.warCampaign.load(tag.getCompound("WarCampaign"));if(tag.contains("Interventions"))data.interventions.load(tag.getCompound("Interventions"));if(tag.contains("Cabinet"))data.cabinet.load(tag.getCompound("Cabinet"));if(tag.contains("PartyRelations"))data.partyRelations.load(tag.getCompound("PartyRelations"));if(tag.contains("AlliancePaths"))data.alliancePaths.load(tag.getCompound("AlliancePaths"));if(tag.contains("GovernmentEvents"))data.governmentEvents.load(tag.getCompound("GovernmentEvents"));return data;}
}
