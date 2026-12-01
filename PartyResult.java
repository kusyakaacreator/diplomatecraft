package com.diplomatecraft.party;

/** Outcome of a party action. Every result has a translation key shown to the player. */
public enum PartyResult {
    CREATED("message.diplomatecraft.party_created", true),
    JOINED("message.diplomatecraft.party_joined", true),
    LEFT("message.diplomatecraft.party_left", true),
    DISBANDED("message.diplomatecraft.party_disbanded", true),
    LEADERSHIP_TRANSFERRED("message.diplomatecraft.party_leadership", true),

    NAME_EMPTY("error.diplomatecraft.name_empty", false),
    NAME_LENGTH("error.diplomatecraft.name_length", false),
    NAME_CHARS("error.diplomatecraft.name_chars", false),
    NAME_TAKEN("error.diplomatecraft.name_taken", false),
    ALREADY_IN_PARTY("error.diplomatecraft.already_in_party", false),
    NOT_IN_PARTY("error.diplomatecraft.not_in_party", false),
    PARTY_NOT_FOUND("error.diplomatecraft.party_not_found", false);

    private final String messageKey;
    private final boolean success;

    PartyResult(String messageKey, boolean success) {
        this.messageKey = messageKey;
        this.success = success;
    }

    public String messageKey() {
        return messageKey;
    }

    public boolean isSuccess() {
        return success;
    }
}
