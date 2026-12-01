package com.diplomatecraft.client;

import com.diplomatecraft.world.DiplomateWorldData;
import net.minecraft.nbt.CompoundTag;

import java.util.Collections;
import java.util.List;

public class ClientWorldV11Cache {

    private static DiplomateWorldData cachedData = new DiplomateWorldData();
    private static List<String> customFlags = Collections.emptyList();

    public static void update(CompoundTag tag, List<String> flags) {
        DiplomateWorldData loaded = DiplomateWorldData.load(tag);
        cachedData = loaded;
        customFlags = flags != null ? List.copyOf(flags) : Collections.emptyList();
    }

    public static DiplomateWorldData getData() {
        return cachedData;
    }

    public static List<String> getCustomFlags() {
        return customFlags;
    }
}