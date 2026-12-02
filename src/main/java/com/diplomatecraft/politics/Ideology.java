package com.diplomatecraft.politics;

import java.util.Locale;

/** Ideological identity also supplies the minimal party emblem used in political screens. */
public enum Ideology {
    LIBERALISM("liberalism", 0xFF4A90E2, "L"),
    DEMOCRACY("democracy", 0xFF4FC3F7, "D"),
    SOCIALISM("socialism", 0xFFE35D6A, "S"),
    CONSERVATISM("conservatism", 0xFF405A91, "C"),
    NATIONALISM("nationalism", 0xFF8A5A44, "N"),
    NATIONAL_LIBERALISM("national_liberalism", 0xFF5B9BD5, "NL"),
    COMMUNISM("communism", 0xFFC62828, "CC"),
    SOCIAL_LIBERALISM("social_liberalism", 0xFF45A9A1, "SL"),
    SOCIAL_DEMOCRACY("social_democracy", 0xFFE87575, "SD"),
    GREEN_POLITICS("green_politics", 0xFF35A853, "G"),
    CHRISTIAN_DEMOCRACY("christian_democracy", 0xFF8B6BB1, "+"),
    RIGHT_POPULISM("right_populism", 0xFFCB7A28, "RP"),
    LEFT_POPULISM("left_populism", 0xFFCF4F86, "LP"),
    CENTRISM("centrism", 0xFF6D8B74, "CT");

    private final String id;
    private final int emblemColor;
    private final String emblemMark;

    Ideology(String id, int emblemColor, String emblemMark) {
        this.id = id;
        this.emblemColor = emblemColor;
        this.emblemMark = emblemMark;
    }

    public String getId() { return id; }
    public String getTranslationKey() { return "ideology.diplomatecraft." + id; }
    public int getEmblemColor() { return emblemColor; }
    public String getEmblemMark() { return emblemMark; }

    public static Ideology fromId(String value) {
        if (value == null) return DEMOCRACY;
        String norm = value.trim().toLowerCase(Locale.ROOT);
        for (Ideology ideology : values()) {
            if (ideology.id.equals(norm) || ideology.name().equalsIgnoreCase(norm)) return ideology;
        }
        return DEMOCRACY;
    }
}
