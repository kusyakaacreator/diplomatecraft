package com.diplomatecraft.war;

import com.diplomatecraft.politics.PoliticsSystem;
import com.diplomatecraft.world.SettlementAndEconomySystem;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class WarCampaignSystem {
    public enum Country {
        RUSSIA, UKRAINE, USA;

        public String getTranslationKey() {
            return "war.country.diplomatecraft." + name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Target {
        UKRAINE(Country.RUSSIA, true,
                "Kyiv airfield", "Village on the road to Kyiv", "Kyiv",
                "Kharkiv airfield", "Village on the road to Kharkiv", "Kharkiv"),
        LITHUANIA(Country.RUSSIA, true, "Vilnius outskirts", "Vilnius"),
        GEORGIA(Country.RUSSIA, true, "Tbilisi outskirts", "Tbilisi", "Batumi"),
        TRANSNISTRIA(Country.UKRAINE, true, "Tiraspol outskirts", "Tiraspol"),
        CUBA(Country.USA, true, "Havana"),
        CANADA(Country.USA, true, "Ottawa outskirts", "Ottawa");

        private final Country attacker;
        private final List<String> objectives;
        private final int capitalObjective;

        Target(Country attacker, boolean hasCapital, String... objectives) {
            this.attacker = attacker;
            this.objectives = List.of(objectives);
            this.capitalObjective = hasCapital ? findCapitalObjective(this.objectives) : -1;
        }

        private static int findCapitalObjective(List<String> objectives) {
            for (int i = 0; i < objectives.size(); i++) {
                String name = objectives.get(i).toLowerCase(Locale.ROOT);
                if (!name.contains("outskirts") && !name.contains("airfield") && !name.contains("village")) {
                    if (name.equals("kyiv") || name.equals("vilnius") || name.equals("tbilisi")
                            || name.equals("tiraspol") || name.equals("havana") || name.equals("ottawa")) return i;
                }
            }
            return -1;
        }

        public Country attacker() { return attacker; }
        public List<String> objectives() { return objectives; }
        public int capitalObjective() { return capitalObjective; }
        public String getTranslationKey() {
            return "war.target.diplomatecraft." + name().toLowerCase(Locale.ROOT);
        }
        public String getObjectiveTranslationKey(int index) {
            return getTranslationKey() + ".objective." + index;
        }
    }

    public enum Conscription { NONE, CONTRACT, MOBILIZATION, TOTAL_MOBILIZATION }
    public enum Status {
        IDLE, PREPARING, ACTIVE, NEGOTIATION, VICTORY, DEFEAT;

        public String getTranslationKey() {
            return "war.status.diplomatecraft." + name().toLowerCase(Locale.ROOT);
        }
    }
    public enum TerritoryOutcome { NONE, ANNEXED, PUPPET }

    public record Update(String translationKey, String detailTranslationKey) {}
    public record Result(boolean success, String translationKey, Object... arguments) {}

    private static final int TICKS_PER_FRONT_REPORT = 1200;
    private static final int NEGOTIATION_DEADLINE_TICKS = 12_000;
    private final Random random = new Random();
    private Country country;
    private Target target;
    private Status status = Status.IDLE;
    private Conscription conscription = Conscription.NONE;
    private TerritoryOutcome territoryOutcome = TerritoryOutcome.NONE;
    private int defenseBudgetPercent;
    private double militaryFunds;
    private int politicalPower = 100;
    private int propagandaCampaigns;
    private int militaryStrength;
    private int elapsedTicks;
    private int ticksUntilReport = TICKS_PER_FRONT_REPORT;
    private int objectiveIndex;
    private int failedAssaults;
    private boolean warPowersLawPassed;
    private boolean budgetVotePassed;
    private boolean foreignObservers;
    private boolean capitalCaptured;
    private boolean referendumHeld;
    private boolean referendumPassed;
    private int referendumSupport;
    private int lastVoteFor;
    private int lastVoteAgainst;

    public Country getCountry() { return country; }
    public Target getTarget() { return target; }
    public Status getStatus() { return status; }
    public Conscription getConscription() { return conscription; }
    public TerritoryOutcome getTerritoryOutcome() { return territoryOutcome; }
    public double getMilitaryFunds() { return militaryFunds; }
    public int getPoliticalPower() { return politicalPower; }
    public int getMilitaryStrength() { return militaryStrength; }
    public int getObjectiveIndex() { return objectiveIndex; }
    public int getLastVoteFor() { return lastVoteFor; }
    public int getLastVoteAgainst() { return lastVoteAgainst; }
    public boolean isForeignObservers() { return foreignObservers; }
    public boolean isReferendumHeld() { return referendumHeld; }
    public boolean isReferendumPassed() { return referendumPassed; }
    public int getReferendumSupport() { return referendumSupport; }
    public int getPropagandaCampaigns() { return propagandaCampaigns; }
    public int getElapsedTicks() { return elapsedTicks; }

    public Result selectCountry(Country selected) {
        if (status == Status.ACTIVE || status == Status.NEGOTIATION) return result(false, "war_country_locked");
        if (status == Status.VICTORY || status == Status.DEFEAT) resetCampaign();
        else if (status == Status.PREPARING && country != selected) resetCampaign();
        country = selected;
        target = null;
        status = Status.PREPARING;
        return result(true, "war_country_selected");
    }

    public Result passWarPowersLaw(int seats, int unrest, boolean tyranny) {
        if (status != Status.PREPARING || country == null) return result(false, "war_not_preparing");
        if (warPowersLawPassed) return result(false, "war_law_already_passed");
        int total = clamp(seats, 120, 350);
        lastVoteFor = 0;
        lastVoteAgainst = 0;
        int supportChance = tyranny ? 999 : clamp(55 - unrest / 3 + (politicalPower - 50) / 5, 10, 90);
        for (int i = 0; i < total; i++) {
            if (tyranny ? random.nextInt(1000) < 999 : random.nextInt(100) < supportChance) lastVoteFor++;
            else lastVoteAgainst++;
        }
        warPowersLawPassed = lastVoteFor > total / 2;
        return result(warPowersLawPassed, warPowersLawPassed ? "war_law_passed" : "war_law_failed", lastVoteFor, lastVoteAgainst);
    }

    public Result passDefenseBudget(int percent, int seats, int unrest, double gdp, boolean tyranny) {
        if (status != Status.PREPARING || country == null) return result(false, "war_not_preparing");
        if (!warPowersLawPassed) return result(false, "war_law_required");
        if (percent < 1 || percent > 50) return result(false, "war_budget_invalid");
        if (budgetVotePassed) return result(false, "war_budget_already_passed");
        int total = clamp(seats, 120, 350);
        lastVoteFor = 0;
        lastVoteAgainst = 0;
        int supportChance = tyranny ? 999 : clamp(45 + percent / 2 - unrest / 4 + (politicalPower - 50) / 4, 5, 95);
        for (int i = 0; i < total; i++) {
            if (tyranny ? random.nextInt(1000) < 999 : random.nextInt(100) < supportChance) lastVoteFor++;
            else lastVoteAgainst++;
        }
        budgetVotePassed = lastVoteFor > total / 2;
        if (budgetVotePassed) {
            defenseBudgetPercent = percent;
            militaryFunds = Math.min(1000.0, militaryFunds + Math.max(5.0, gdp * percent / 10.0));
        }
        return result(budgetVotePassed, budgetVotePassed ? "war_budget_passed" : "war_budget_failed", lastVoteFor, lastVoteAgainst);
    }

    public Result chooseConscription(Conscription choice) {
        if (status != Status.PREPARING || country == null || !budgetVotePassed || choice == Conscription.NONE) return result(false, "war_not_preparing");
        if (conscription != Conscription.NONE) return result(false, "war_conscription_already_selected");
        int cost = conscriptionCost(choice);
        double budgetCost = conscriptionBudgetCost(choice);
        if (politicalPower < cost || militaryFunds < budgetCost) return result(false, "war_insufficient_resources");
        politicalPower -= cost;
        militaryFunds -= budgetCost;
        conscription = choice;
        return result(true, "war_conscription_selected");
    }

    public Result runPropagandaCampaign() {
        if (status != Status.PREPARING || country == null || !budgetVotePassed) return result(false, "war_not_preparing");
        if (politicalPower < 10 || militaryFunds < 2) return result(false, "war_insufficient_resources");
        politicalPower -= 10;
        militaryFunds -= 2;
        propagandaCampaigns++;
        return result(true, "war_propaganda_started");
    }

    public Result inviteForeignObservers() {
        if (status != Status.PREPARING || country == null) return result(false, "war_not_preparing");
        if (foreignObservers) return result(false, "war_observers_already_invited");
        if (politicalPower < 20) return result(false, "war_insufficient_resources");
        politicalPower -= 20;
        foreignObservers = true;
        return result(true, "war_observers_invited");
    }

    public Result selectTarget(Target selected) {
        if (status != Status.PREPARING || country == null) return result(false, "war_not_preparing");
        if (selected.attacker() != country) return result(false, "war_target_unavailable");
        target = selected;
        return result(true, "war_target_selected");
    }

    public Result declareWar() {
        if (status != Status.PREPARING) return result(false, "war_not_preparing");
        if (target == null) return result(false, "war_target_required");
        if (!warPowersLawPassed || !budgetVotePassed || conscription == Conscription.NONE || propagandaCampaigns < 2) {
            return result(false, "war_preparation_incomplete");
        }
        if (militaryFunds < 10) return result(false, "war_insufficient_resources");
        militaryFunds -= 10;
        militaryStrength = clamp(25 + defenseBudgetPercent + propagandaCampaigns * 4 + conscriptionStrength(conscription), 0, 100);
        status = Status.ACTIVE;
        elapsedTicks = 0;
        ticksUntilReport = TICKS_PER_FRONT_REPORT;
        objectiveIndex = 0;
        failedAssaults = 0;
        capitalCaptured = false;
        referendumHeld = false;
        referendumPassed = false;
        referendumSupport = 0;
        territoryOutcome = TerritoryOutcome.NONE;
        return result(true, "war_declared");
    }

    public Result resolveNegotiations(boolean continueWar, PoliticsSystem politics, SettlementAndEconomySystem economy) {
        if (status != Status.NEGOTIATION) return result(false, "war_no_negotiations");
        if (continueWar) {
            if (militaryFunds < 10) return result(false, "war_insufficient_resources");
            militaryFunds -= 10;
            status = Status.ACTIVE;
            elapsedTicks = 0;
            ticksUntilReport = TICKS_PER_FRONT_REPORT;
            return result(true, "war_negotiations_rejected");
        }
        status = Status.DEFEAT;
        applyWarLoss(politics, economy);
        return result(true, "war_peace_signed");
    }

    public Result holdReferendum(boolean rig, PoliticsSystem politics) {
        if (status != Status.VICTORY) return result(false, "war_not_victorious");
        if (referendumHeld) return result(false, "war_referendum_already_held");
        if (rig && (!foreignObservers || militaryStrength < 70 || politicalPower < 20)) {
            return result(false, "war_referendum_rig_unavailable");
        }
        if (rig) politicalPower -= 20;
        referendumSupport = clamp(50 + militaryStrength / 5 - politics.getPublicUnrest() / 4
                + (foreignObservers ? 3 : -5) + random.nextInt(21) - 10 + (rig ? 15 : 0), 0, 100);
        referendumPassed = referendumSupport >= 50;
        referendumHeld = true;
        return result(true, referendumPassed ? "war_referendum_passed" : "war_referendum_failed", referendumSupport);
    }

    public Result chooseTerritoryOutcome(TerritoryOutcome outcome) {
        if (status != Status.VICTORY) return result(false, "war_not_victorious");
        if (outcome == TerritoryOutcome.NONE) return result(false, "war_outcome_invalid");
        if (referendumHeld && !referendumPassed && outcome == TerritoryOutcome.ANNEXED) {
            return result(false, "war_referendum_failed");
        }
        territoryOutcome = outcome;
        return result(true, outcome == TerritoryOutcome.ANNEXED ? "war_territory_annexed" : "war_territory_puppet");
    }

    public List<Update> tick(SettlementAndEconomySystem economy, PoliticsSystem politics) {
        if (status != Status.ACTIVE || target == null) return List.of();
        elapsedTicks++;
        if (--ticksUntilReport > 0) return List.of();
        ticksUntilReport = TICKS_PER_FRONT_REPORT;
        List<Update> updates = new ArrayList<>();
        double upkeep = conscription == Conscription.TOTAL_MOBILIZATION ? 5.0 : 3.0;
        militaryFunds = Math.max(0, militaryFunds - upkeep);
        economy.adjustEconomy(-0.15, -1);
        if (militaryFunds <= 0) {
            status = Status.DEFEAT;
            applyWarLoss(politics, economy);
            updates.add(new Update("message.diplomatecraft.war.economic_collapse", target.getTranslationKey()));
            return updates;
        }

        if (objectiveIndex < target.objectives().size()) {
            int supplyBonus = militaryFunds >= 10 ? 10 : -20;
            int assaultChance = clamp(30 + militaryStrength / 2 + propagandaCampaigns * 3 - failedAssaults * 5 + supplyBonus, 5, 95);
            if (random.nextInt(100) < assaultChance) {
                if (objectiveIndex == target.capitalObjective()) capitalCaptured = true;
                String objectiveKey = target.getObjectiveTranslationKey(objectiveIndex);
                objectiveIndex++;
                failedAssaults = 0;
                updates.add(new Update("message.diplomatecraft.war.front_advanced", objectiveKey));
                if (objectiveIndex >= target.objectives().size()) {
                    status = Status.VICTORY;
                    updates.add(new Update("message.diplomatecraft.war.victory", target.getTranslationKey()));
                }
            } else {
                failedAssaults++;
                updates.add(new Update("message.diplomatecraft.war.front_stalled", target.getObjectiveTranslationKey(objectiveIndex)));
            }
        }

        if (status == Status.ACTIVE && !capitalCaptured && elapsedTicks >= NEGOTIATION_DEADLINE_TICKS) {
            status = Status.NEGOTIATION;
            updates.add(new Update("message.diplomatecraft.war.negotiations_open", target.getTranslationKey()));
        }
        if (status == Status.ACTIVE && politics.getRulingPartyName() != null) {
            politics.adjustPartyRating(politics.getRulingPartyName(), -1);
            politics.adjustPublicUnrest(1);
        }
        return updates;
    }

    private void applyWarLoss(PoliticsSystem politics, SettlementAndEconomySystem economy) {
        economy.adjustEconomy(-2.0, -10);
        politics.adjustPublicUnrest(15);
        String rulingParty = politics.getRulingPartyName();
        if (rulingParty != null && !rulingParty.isBlank()) politics.adjustPartyRating(rulingParty, -10);
    }

    private void resetCampaign() {
        target = null;
        status = Status.IDLE;
        conscription = Conscription.NONE;
        territoryOutcome = TerritoryOutcome.NONE;
        defenseBudgetPercent = 0;
        militaryFunds = 0;
        propagandaCampaigns = 0;
        militaryStrength = 0;
        elapsedTicks = 0;
        ticksUntilReport = TICKS_PER_FRONT_REPORT;
        objectiveIndex = 0;
        failedAssaults = 0;
        warPowersLawPassed = false;
        budgetVotePassed = false;
        foreignObservers = false;
        capitalCaptured = false;
        referendumHeld = false;
        referendumPassed = false;
        referendumSupport = 0;
        lastVoteFor = 0;
        lastVoteAgainst = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Status", status.name());
        tag.putString("Conscription", conscription.name());
        tag.putString("TerritoryOutcome", territoryOutcome.name());
        if (country != null) tag.putString("Country", country.name());
        if (target != null) tag.putString("Target", target.name());
        tag.putInt("DefenseBudgetPercent", defenseBudgetPercent);
        tag.putDouble("MilitaryFunds", militaryFunds);
        tag.putInt("PoliticalPower", politicalPower);
        tag.putInt("PropagandaCampaigns", propagandaCampaigns);
        tag.putInt("MilitaryStrength", militaryStrength);
        tag.putInt("ElapsedTicks", elapsedTicks);
        tag.putInt("TicksUntilReport", ticksUntilReport);
        tag.putInt("ObjectiveIndex", objectiveIndex);
        tag.putInt("FailedAssaults", failedAssaults);
        tag.putBoolean("WarPowersLawPassed", warPowersLawPassed);
        tag.putBoolean("BudgetVotePassed", budgetVotePassed);
        tag.putBoolean("ForeignObservers", foreignObservers);
        tag.putBoolean("CapitalCaptured", capitalCaptured);
        tag.putBoolean("ReferendumHeld", referendumHeld);
        tag.putBoolean("ReferendumPassed", referendumPassed);
        tag.putInt("ReferendumSupport", referendumSupport);
        tag.putInt("LastVoteFor", lastVoteFor);
        tag.putInt("LastVoteAgainst", lastVoteAgainst);
        return tag;
    }

    public void load(CompoundTag tag) {
        status = enumValue(Status.class, tag.getString("Status"), Status.IDLE);
        conscription = enumValue(Conscription.class, tag.getString("Conscription"), Conscription.NONE);
        territoryOutcome = enumValue(TerritoryOutcome.class, tag.getString("TerritoryOutcome"), TerritoryOutcome.NONE);
        country = tag.contains("Country") ? enumValue(Country.class, tag.getString("Country"), null) : null;
        target = tag.contains("Target") ? enumValue(Target.class, tag.getString("Target"), null) : null;
        defenseBudgetPercent = clamp(tag.getInt("DefenseBudgetPercent"), 0, 50);
        militaryFunds = Math.max(0, tag.getDouble("MilitaryFunds"));
        politicalPower = clamp(tag.contains("PoliticalPower") ? tag.getInt("PoliticalPower") : 100, 0, 100);
        propagandaCampaigns = clamp(tag.getInt("PropagandaCampaigns"), 0, 100);
        militaryStrength = clamp(tag.getInt("MilitaryStrength"), 0, 100);
        elapsedTicks = Math.max(0, tag.getInt("ElapsedTicks"));
        ticksUntilReport = clamp(tag.contains("TicksUntilReport") ? tag.getInt("TicksUntilReport") : TICKS_PER_FRONT_REPORT, 1, TICKS_PER_FRONT_REPORT);
        objectiveIndex = Math.max(0, tag.getInt("ObjectiveIndex"));
        failedAssaults = Math.max(0, tag.getInt("FailedAssaults"));
        warPowersLawPassed = tag.getBoolean("WarPowersLawPassed");
        budgetVotePassed = tag.getBoolean("BudgetVotePassed");
        foreignObservers = tag.getBoolean("ForeignObservers");
        capitalCaptured = tag.getBoolean("CapitalCaptured");
        referendumHeld = tag.getBoolean("ReferendumHeld");
        referendumPassed = tag.getBoolean("ReferendumPassed");
        referendumSupport = clamp(tag.getInt("ReferendumSupport"), 0, 100);
        lastVoteFor = Math.max(0, tag.getInt("LastVoteFor"));
        lastVoteAgainst = Math.max(0, tag.getInt("LastVoteAgainst"));
        if (target != null && objectiveIndex > target.objectives().size()) objectiveIndex = target.objectives().size();
    }

    public static Country parseCountry(String value) { return enumValue(Country.class, value, null); }
    public static Target parseTarget(String value) { return enumValue(Target.class, value, null); }
    public static Conscription parseConscription(String value) { return enumValue(Conscription.class, value, null); }
    public static TerritoryOutcome parseOutcome(String value) { return enumValue(TerritoryOutcome.class, value, null); }

    private static int conscriptionCost(Conscription choice) {
        return switch (choice) { case CONTRACT -> 5; case MOBILIZATION -> 15; case TOTAL_MOBILIZATION -> 30; case NONE -> 0; };
    }
    private static double conscriptionBudgetCost(Conscription choice) {
        return switch (choice) { case CONTRACT -> 5; case MOBILIZATION -> 10; case TOTAL_MOBILIZATION -> 20; case NONE -> 0; };
    }
    private static int conscriptionStrength(Conscription choice) {
        return switch (choice) { case CONTRACT -> 10; case MOBILIZATION -> 20; case TOTAL_MOBILIZATION -> 35; case NONE -> 0; };
    }
    private static Result result(boolean success, String message, Object... arguments) {
        return new Result(success, "message.diplomatecraft." + message, arguments);
    }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    private static <T extends Enum<T>> T enumValue(Class<T> type, String value, T fallback) {
        try { return Enum.valueOf(type, value); } catch (IllegalArgumentException ex) { return fallback; }
    }
}
