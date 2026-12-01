package com.diplomatecraft.party;

import java.util.List;

/** Result of a party action together with the arguments for its translated message. */
public record PartyOutcome(PartyResult result, List<String> args) {
    public static PartyOutcome of(PartyResult result, String... args) {
        return new PartyOutcome(result, List.of(args));
    }
}
