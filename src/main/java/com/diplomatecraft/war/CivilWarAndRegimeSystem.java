package com.diplomatecraft.war;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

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
        REBEL;

        public String getTranslationKey() {
            return "civil_war.side.diplomatecraft." + name().toLowerCase(Locale.ROOT);
        }
    }

    public record CivilWarUpdate(String translationKey, String pointKey, BlockPos position, int stage, WarSide side) {}

    private static final int CAPTURE_TICKS = 30 * 20;
    private static final int FIRST_STAGE_TICKS = 5 * 60 * 20;
    private static final int FINAL_STAGE_TICKS = 7 * 60 * 20;

    private static final class CapturePoint {
        private final String id;
        private final BlockPos position;
        private WarSide owner = WarSide.NONE;
        private WarSide capturingSide = WarSide.NONE;
        private int captureTicks;

        private CapturePoint(String id, BlockPos position) {
            this.id = id;
            this.position = position;
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", id);
            tag.putLong("Position", position.asLong());
            tag.putString("Owner", owner.name());
            tag.putString("CapturingSide", capturingSide.name());
            tag.putInt("CaptureTicks", captureTicks);
            return tag;
        }

        private static CapturePoint load(CompoundTag tag) {
            CapturePoint point = new CapturePoint(tag.getString("Id"), BlockPos.of(tag.getLong("Position")));
            point.owner = readWarSide(tag.getString("Owner"));
            point.capturingSide = readWarSide(tag.getString("CapturingSide"));
            point.captureTicks = Math.max(0, Math.min(CAPTURE_TICKS, tag.getInt("CaptureTicks")));
            return point;
        }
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
    private int stageTicksRemaining;
    private WarSide civilWarWinner = WarSide.NONE;
    private int remainingEnemiesInStage = 0;
    private BlockPos warCenter = BlockPos.ZERO;
    private UUID coupLeaderId = null;
    private final Map<UUID, WarSide> playerSides = new HashMap<>();
    private final List<CapturePoint> capturePoints = new ArrayList<>();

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
        this.civilWarWinner = WarSide.NONE;
        this.stageTicksRemaining = FIRST_STAGE_TICKS;
        configureCapturePoints();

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
            stageTicksRemaining = currentStage == 3 ? FINAL_STAGE_TICKS : FIRST_STAGE_TICKS;
            configureCapturePoints();
            return false; // война продолжается
        } else {
            finishCivilWar(WarSide.REBEL);
            return true; // война завершена
        }
    }

    public List<CivilWarUpdate> tickCivilWar(MinecraftServer server) {
        if (!civilWarActive) return List.of();
        List<CivilWarUpdate> updates = new ArrayList<>();
        for (CapturePoint point : capturePoints) {
            boolean rebelPresent = false;
            boolean militaryPresent = false;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.serverLevel() != server.overworld() || player.blockPosition().distSqr(point.position) > 64) continue;
                WarSide side = getPlayerSide(player.getUUID());
                rebelPresent |= side == WarSide.REBEL;
                militaryPresent |= side == WarSide.MILITARY;
            }
            WarSide presentSide = rebelPresent == militaryPresent ? WarSide.NONE
                    : rebelPresent ? WarSide.REBEL : WarSide.MILITARY;
            if (presentSide == WarSide.NONE) {
                point.capturingSide = WarSide.NONE;
                point.captureTicks = 0;
            } else if (point.owner != presentSide) {
                if (point.capturingSide != presentSide) {
                    point.capturingSide = presentSide;
                    point.captureTicks = 0;
                }
                if (++point.captureTicks >= CAPTURE_TICKS) {
                    point.owner = presentSide;
                    point.capturingSide = WarSide.NONE;
                    point.captureTicks = 0;
                    updates.add(new CivilWarUpdate("message.diplomatecraft.civil_war.point_captured",
                            "civil_war.point.diplomatecraft." + point.id, point.position, currentStage, presentSide));
                    if (currentStage == 3 && point.id.equals("administrative") && presentSide == WarSide.REBEL) {
                        finishCivilWar(WarSide.REBEL);
                        updates.add(new CivilWarUpdate("message.diplomatecraft.civil_war.finished",
                                "", point.position, currentStage, WarSide.REBEL));
                        return updates;
                    }
                }
            } else {
                point.capturingSide = WarSide.NONE;
                point.captureTicks = 0;
            }
        }

        if (--stageTicksRemaining <= 0) {
            long rebelPoints = capturePoints.stream().filter(point -> point.owner == WarSide.REBEL).count();
            if (currentStage < 3 && rebelPoints == capturePoints.size()) {
                currentStage++;
                remainingEnemiesInStage = 6 + currentStage * 3;
                stageTicksRemaining = currentStage == 3 ? FINAL_STAGE_TICKS : FIRST_STAGE_TICKS;
                configureCapturePoints();
                updates.add(new CivilWarUpdate("message.diplomatecraft.civil_war.stage_started", "",
                        warCenter, currentStage, WarSide.NONE));
            } else {
                finishCivilWar(WarSide.MILITARY);
                updates.add(new CivilWarUpdate("message.diplomatecraft.civil_war.finished", "",
                        warCenter, currentStage, WarSide.MILITARY));
            }
        }
        return updates;
    }

    private void configureCapturePoints() {
        capturePoints.clear();
        if (currentStage == 1) {
            capturePoints.add(new CapturePoint("residential_west", warCenter.offset(-24, 0, -12)));
            capturePoints.add(new CapturePoint("residential_east", warCenter.offset(24, 0, -12)));
        } else if (currentStage == 2) {
            capturePoints.add(new CapturePoint("residential_north", warCenter.offset(-24, 0, 12)));
            capturePoints.add(new CapturePoint("residential_south", warCenter.offset(24, 0, 12)));
        } else if (currentStage == 3) {
            capturePoints.add(new CapturePoint("residential_west", warCenter.offset(-24, 0, -12)));
            capturePoints.add(new CapturePoint("residential_east", warCenter.offset(24, 0, -12)));
            capturePoints.add(new CapturePoint("administrative", warCenter));
        }
    }

    private void finishCivilWar(WarSide winner) {
        civilWarActive = false;
        currentStage = 0;
        stageTicksRemaining = 0;
        civilWarWinner = winner;
        playerSides.clear();
        capturePoints.clear();
    }

    public boolean isCivilWarActive() { return civilWarActive; }
    public int getCurrentStage() { return currentStage; }
    public int getStageTicksRemaining() { return stageTicksRemaining; }
    public WarSide getCivilWarWinner() { return civilWarWinner; }
    public Map<String, BlockPos> getCapturePoints() {
        Map<String, BlockPos> positions = new LinkedHashMap<>();
        for (CapturePoint point : capturePoints) positions.put(point.id, point.position);
        return Collections.unmodifiableMap(positions);
    }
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
        tag.putInt("StageTicksRemaining", stageTicksRemaining);
        tag.putString("CivilWarWinner", civilWarWinner.name());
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
        ListTag pointsList = new ListTag();
        for (CapturePoint point : capturePoints) pointsList.add(point.save());
        tag.put("CapturePoints", pointsList);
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
        stageTicksRemaining = Math.max(0, tag.getInt("StageTicksRemaining"));
        civilWarWinner = readWarSide(tag.getString("CivilWarWinner"));
        remainingEnemiesInStage = tag.getInt("RemainingEnemies");
        warCenter = BlockPos.of(tag.getLong("WarCenter"));
        coupLeaderId = tag.hasUUID("CoupLeader") ? tag.getUUID("CoupLeader") : null;

        playerSides.clear();
        ListTag sidesList = tag.getList("PlayerSides", Tag.TAG_COMPOUND);
        for (int i = 0; i < sidesList.size(); i++) {
            CompoundTag st = sidesList.getCompound(i);
            playerSides.put(st.getUUID("Player"), readWarSide(st.getString("Side")));
        }

        capturePoints.clear();
        ListTag pointsList = tag.getList("CapturePoints", Tag.TAG_COMPOUND);
        for (int i = 0; i < pointsList.size(); i++) {
            capturePoints.add(CapturePoint.load(pointsList.getCompound(i)));
        }
        if (civilWarActive && capturePoints.isEmpty() && currentStage > 0) {
            if (stageTicksRemaining <= 0) stageTicksRemaining = currentStage == 3 ? FINAL_STAGE_TICKS : FIRST_STAGE_TICKS;
            configureCapturePoints();
        }
    }

    private static WarSide readWarSide(String value) {
        try {
            return WarSide.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return WarSide.NONE;
        }
    }
}
