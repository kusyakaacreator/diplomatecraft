package com.diplomatecraft.politics;

import java.util.Locale;

public enum Ideology {
    LIBERALISM("liberalism"),
    DEMOCRACY("democracy"),
    SOCIALISM("socialism"),
    CONSERVATISM("conservatism"),
    NATIONALISM("nationalism"),
    NATIONAL_LIBERALISM("national_liberalism"),
    COMMUNISM("communism"),
    SOCIAL_LIBERALISM("social_liberalism"),
    SOCIAL_DEMOCRACY("social_democracy");

    private final String id;

    Ideology(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return "ideology.diplomatecraft." + id;
    }

    public static Ideology fromId(String value) {
        if (value == null) return DEMOCRACY;
        String norm = value.trim().toLowerCase(Locale.ROOT);
        for (Ideology ideology : values()) {
            if (ideology.id.equals(norm) || ideology.name().equalsIgnoreCase(norm)) {
                return ideology;
            }
        }
        return DEMOCRACY;
    }
}