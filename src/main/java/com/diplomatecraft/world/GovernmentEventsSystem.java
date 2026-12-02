package com.diplomatecraft.world;

import com.diplomatecraft.government.CabinetSystem;
import com.diplomatecraft.politics.PoliticsSystem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.Random;

/** Periodic public political crises. The scheduler is persisted so restarts don't reroll the clock. */
public final class GovernmentEventsSystem {
    public static final int EVENT_INTERVAL_TICKS = 12_000; // ten real-time minutes at 20 TPS
    private static final List<EventDefinition> EVENTS = List.of(
            new EventDefinition("corruption", 1, 3, 5, 1, false),
            new EventDefinition("law_strike", 1, 3, 4, 2, false),
            new EventDefinition("political_rally", 1, 3, 4, 2, false),
            new EventDefinition("government_crisis", 1, 3, 5, 3, true),
            new EventDefinition("leader_scandal", 1, 3, 5, 3, true),
            new EventDefinition("minister_misconduct", 1, 3, 5, 2, true)
    );

    private record EventDefinition(String id, int minLoss, int maxLoss, int chanceWeight,
                                   int unrestDelta, boolean severePossible) {}
    public record PoliticalEvent(String id, int ratingLoss, boolean severe, String subject) {}

    private final Random random = new Random();
    private int ticksUntilEvent = EVENT_INTERVAL_TICKS;
    private long eventsTriggered;

    /** Called once per server tick. Returns true when an event was broadcast. */
    public boolean tick(MinecraftServer server, PoliticsSystem politics, CabinetSystem cabinet) {
        if (server == null || politics == null) return false;
        if (--ticksUntilEvent > 0) return false;
        ticksUntilEvent = EVENT_INTERVAL_TICKS;

        String rulingParty = politics.getRulingPartyName();
        if (rulingParty == null || rulingParty.isBlank()) return false;

        EventDefinition event = chooseEvent();
        boolean severe = event.severePossible() && random.nextInt(100) < 18;
        int loss = severe ? 5 : event.minLoss() + random.nextInt(event.maxLoss() - event.minLoss() + 1);
        String subject = resolveSubject(event.id(), cabinet, rulingParty);
        politics.adjustPartyRating(rulingParty, -loss);
        politics.adjustPublicUnrest(event.unrestDelta() + (severe ? 2 : 0));
        eventsTriggered++;

        Component message = Component.translatable(
                "event.diplomatecraft." + event.id(),
                subject,
                rulingParty,
                loss
        );
        server.getPlayerList().broadcastSystemMessage(message, false);
        return true;
    }

    private EventDefinition chooseEvent() {
        int total = EVENTS.stream().mapToInt(EventDefinition::chanceWeight).sum();
        int roll = random.nextInt(total);
        for (EventDefinition event : EVENTS) {
            roll -= event.chanceWeight();
            if (roll < 0) return event;
        }
        return EVENTS.get(0);
    }

    private String resolveSubject(String eventId, CabinetSystem cabinet, String rulingParty) {
        if (cabinet != null) {
            CabinetSystem.Role role = switch (eventId) {
                case "corruption", "minister_misconduct" -> CabinetSystem.Role.FINANCE;
                case "leader_scandal", "government_crisis" -> CabinetSystem.Role.PRIME_MINISTER;
                default -> null;
            };
            if (role != null) {
                CabinetSystem.Candidate minister = cabinet.getMinister(role);
                if (minister != null && !minister.name.isBlank()) return minister.name;
            }
        }
        return rulingParty;
    }

    public int getTicksUntilEvent() { return ticksUntilEvent; }
    public long getEventsTriggered() { return eventsTriggered; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("TicksUntilEvent", ticksUntilEvent);
        tag.putLong("EventsTriggered", eventsTriggered);
        return tag;
    }

    public void load(CompoundTag tag) {
        ticksUntilEvent = tag.contains("TicksUntilEvent")
                ? Math.max(1, Math.min(EVENT_INTERVAL_TICKS, tag.getInt("TicksUntilEvent")))
                : EVENT_INTERVAL_TICKS;
        eventsTriggered = Math.max(0, tag.getLong("EventsTriggered"));
    }
}
