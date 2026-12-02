package com.diplomatecraft.politics;

import java.util.UUID;

public final class Portraits {
    private static final String[] MALE = {"man", "man_2", "man_3", "man_4"};
    private static final String[] FEMALE = {"female", "female_1"};

    public static String select(UUID id, boolean female) {
        String[] pool = female ? FEMALE : MALE;
        return pool[Math.floorMod(id.hashCode(), pool.length)];
    }

    public static String restore(String portrait, UUID id, boolean female) {
        String[] pool = female ? FEMALE : MALE;
        for (String available : pool) {
            if (available.equals(portrait)) return portrait;
        }
        return select(id, female);
    }

    private Portraits() {}
}
