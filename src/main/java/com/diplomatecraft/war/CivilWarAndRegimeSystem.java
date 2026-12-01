package com.diplomatecraft.war;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class CivilWarAndRegimeSystem {

    public enum RegimeType {
        DEMOCRACY("democracy"),
        TYRANNY("tyranny"),
        MILITARY_DICTATORSHIP("military_dictatorship");

        private final String id;

        RegimeType(String id) {
            this.id = id;
        }

        public String getTranslationKey() {
            return "regime.diplomatecraft." + id;
        }
    }

    public enum WarSide {
        NONE,
        MILITARY,
        REBEL
    }

    public record CampaignPromise(
            String id,
            String titleKey,
            String descKey,
            int supportBonus,
            double gdpDelta
    ) {}

    private RegimeType regime = RegimeType.DEMOCRACY;
    private int freeSpeech = 85; // 0..100%
    private boolean electionsCancelled = false;
    private String supremeLeaderName = "";
    private int dictatorshipRebellionTicksLeft = 0;

    // Гражданская война
    private boolean civilWarActive = false;
    private int currentStage = 0; // 1..3
    private int remainingEnemiesInStage = 0;
    private BlockPos warCenter = BlockPos.ZERO;
    private UUID coupLeaderId = null;
    private final Map<UUID, WarSide> playerSides = new HashMap<>();

    // Принудительные скины режима / сторон конфликта
    private final Map<UUID, String> forcedSkins = new HashMap<>();

    // Предвыборные обещания
    private final List<CampaignPromise> currentCampaignOffers = new ArrayList<>();
    private final Random random = new Random();

    public void enactTyranny(String leaderName) {
        this.regime = RegimeType.TYRANNY;
        this.supremeLeaderName = leaderName;
        this.freeSpeech = Math.max(0, this.freeSpeech - 45);
    }

    public void enactMilitaryDictatorship(String leaderName) {
        this.regime = RegimeType.MILITARY_DICTATORSHIP;
        this.supremeLeaderName = leaderName;
        this.freeSpeech = Math.max(0, this.freeSpeech - 55);
        this.dictatorshipRebellionTicksLeft = 24000 * 3; // первые 3 игровых дня/срока
    }

    public void restoreDemocracy() {
        this.regime = RegimeType.DEMOCRACY;
        this.electionsCancelled = false;
        this.supremeLeaderName = "";
        this.freeSpeech = Math.min(100, this.freeSpeech + 35);
    }

    public void setElectionsCancelled(boolean cancelled) {
        if (regime != RegimeType.DEMOCRACY) {
            this.electionsCancelled = cancelled;
        }
    }

    public boolean areElectionsCancelled() {
        return electionsCancelled && regime != RegimeType.DEMOCRACY;
    }

    public void suppressOpposition() {
        this.freeSpeech = Math.max(0, this.freeSpeech - 12);
    }

    public void setPlayerForcedSkin(UUID playerId, String skinId) {
        forcedSkins.put(playerId, skinId);
    }

    public String getPlayerForcedSkin(UUID playerId) {
        return forcedSkins.get(playerId);
    }

    public boolean removePlayerForcedSkin(UUID playerId) {
        return forcedSkins.remove(playerId) != null;
    }

    public List<CampaignPromise> generateRandomCampaignOffers() {
        List<CampaignPromise> pool = List.of(
                new CampaignPromise("tax_cut", "campaign.diplomatecraft.tax_cut.title", "campaign.diplomatecraft.tax_cut.desc", 9, -4.0),
                new CampaignPromise("infra_boom", "campaign.diplomatecraft.infra.title", "campaign.diplomatecraft.infra.desc", 12, 6.5),
                new CampaignPromise("social_aid", "campaign.diplomatecraft.social.title", "campaign.diplomatecraft.social.desc", 14, -5.5),
                new CampaignPromise("anti_corrupt", "campaign.diplomatecraft.anticorrupt.title", "campaign.diplomatecraft.anticorrupt.desc", 11, 3.0),
                new CampaignPromise("army_reform", "campaign.diplomatecraft.army.title", "campaign.diplomatecraft.army.desc", 7, -2.5),
                new CampaignPromise("free_press", "campaign.diplomatecraft.press.title", "campaign.diplomatecraft.press.desc", 8, 1.5),
                new CampaignPromise("trade_open", "campaign.diplomatecraft.trade.title", "campaign.diplomatecraft.trade.desc", 10, 8.0),
                new CampaignPromise("agro_support", "campaign.diplomatecraft.agro.title", "campaign.diplomatecraft.agro.desc", 6, 4.0)
        );

        List<CampaignPromise> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled, random);
        int count = 3 + random.nextInt(6); // от 3 до 8 обещаний
        currentCampaignOffers.clear();
        currentCampaignOffers.addAll(shuffled.subList(0, Math.min(count, shuffled.size())));
        return Collections.unmodifiableList(currentCampaignOffers);
    }

    public void startCivilWar(BlockPos capitalPos, UUID initiatorId, Collection<UUID> onlinePlayers) {
        this.civilWarActive = true;
        this.currentStage = 1;
        this.warCenter = capitalPos;
        this.coupLeaderId = initiatorId;
        this.remainingEnemiesInStage = 6;

        playerSides.clear();
        for (UUID playerId : onlinePlayers) {
            playerSides.put(playerId, playerId.equals(initiatorId) ? WarSide.REBEL : WarSide.MILITARY);
        }
    }

    public WarSide getPlayerSide(UUID playerId) {
        if (!civilWarActive) return WarSide.NONE;
        return playerSides.getOrDefault(playerId, WarSide.MILITARY);
    }

    public void setPlayerSide(UUID playerId, WarSide side) {
        playerSides.put(playerId, side);
    }

    public boolean advanceStageOrFinish() {
        if (!civilWarActive) return false;
        if (currentStage < 3) {
            currentStage++;
            remainingEnemiesInStage = 6 + currentStage * 3;
            return false; // война продолжается
        } else {
            civilWarActive = false;
            currentStage = 0;
            playerSides.clear();
            return true; // война завершена
        }
    }

    public boolean isCivilWarActive() { return civilWarActive; }
    public int getCurrentStage() { return currentStage; }
    public BlockPos getWarCenter() { return warCenter; }
    public UUID getCoupLeaderId() { return coupLeaderId; }
    public RegimeType getRegime() { return regime; }
    public int getFreeSpeech() { return freeSpeech; }
    public String getSupremeLeaderName() { return supremeLeaderName; }
    public int getDictatorshipRebellionTicksLeft() { return dictatorshipRebellionTicksLeft; }
    public void decrementDictatorshipTicks(int ticks) {
        if (dictatorshipRebellionTicksLeft > 0) {
            dictatorshipRebellionTicksLeft = Math.max(0, dictatorshipRebellionTicksLeft - ticks);
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Regime", regime.name());
        tag.putInt("FreeSpeech", freeSpeech);
        tag.putBoolean("ElectionsCancelled", electionsCancelled);
        tag.putString("SupremeLeader", supremeLeaderName);
        tag.putInt("DictatorshipTicks", dictatorshipRebellionTicksLeft);
        tag.putBoolean("CivilWarActive", civilWarActive);
        tag.putInt("Stage", currentStage);
        tag.putInt("RemainingEnemies", remainingEnemiesInStage);
        tag.putLong("WarCenter", warCenter.asLong());
        if (coupLeaderId != null) tag.putUUID("CoupLeader", coupLeaderId);

        ListTag sidesList = new ListTag();
        for (Map.Entry<UUID, WarSide> entry : playerSides.entrySet()) {
            CompoundTag st = new CompoundTag();
            st.putUUID("Player", entry.getKey());
            st.putString("Side", entry.getValue().name());
            sidesList.add(st);
        }
        tag.put("PlayerSides", sidesList);
        return tag;
    }

    public void load(CompoundTag tag) {
        regime = RegimeType.valueOf(tag.contains("Regime") ? tag.getString("Regime") : "DEMOCRACY");
        freeSpeech = tag.contains("FreeSpeech") ? tag.getInt("FreeSpeech") : 85;
        electionsCancelled = tag.getBoolean("ElectionsCancelled");
        supremeLeaderName = tag.getString("SupremeLeader");
        dictatorshipRebellionTicksLeft = tag.getInt("DictatorshipTicks");
        civilWarActive = tag.getBoolean("CivilWarActive");
        currentStage = tag.getInt("Stage");
        remainingEnemiesInStage = tag.getInt("RemainingEnemies");
        warCenter = BlockPos.of(tag.getLong("WarCenter"));
        coupLeaderId = tag.hasUUID("CoupLeader") ? tag.getUUID("CoupLeader") : null;

        playerSides.clear();
        ListTag sidesList = tag.getList("PlayerSides", Tag.TAG_COMPOUND);
        for (int i = 0; i < sidesList.size(); i++) {
            CompoundTag st = sidesList.getCompound(i);
            playerSides.put(st.getUUID("Player"), WarSide.valueOf(st.getString("Side")));
        }
    }
}
