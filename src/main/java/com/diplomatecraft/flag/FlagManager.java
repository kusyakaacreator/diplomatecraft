package com.diplomatecraft.flag;

import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class FlagManager {

    public static final List<String> BUILT_IN_FLAGS = List.of(
            "usa",
            "united_kingdom",
            "france",
            "italy",
            "spain",
            "germany",
            "poland",
            "ukraine",
            "russia",
            "serbia",
            "canada"
    );

    private static final List<String> CUSTOM_FLAG_NAMES = new ArrayList<>();

    public static Path getCustomFlagsDirectory() {
        Path dir = FMLPaths.CONFIGDIR.get().resolve("diplomatecraft").resolve("custom_flags");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    public static synchronized void reloadCustomFlags() {
        CUSTOM_FLAG_NAMES.clear();
        Path dir = getCustomFlagsDirectory();
        if (!Files.isDirectory(dir)) return;

        try (var stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .forEach(CUSTOM_FLAG_NAMES::add);
        } catch (IOException ignored) {
        }
    }

    public static synchronized List<String> getCustomFlagFiles() {
        if (CUSTOM_FLAG_NAMES.isEmpty()) {
            reloadCustomFlags();
        }
        return Collections.unmodifiableList(CUSTOM_FLAG_NAMES);
    }

    public static List<String> getAllFlags() {
        List<String> all = new ArrayList<>();
        for (String b : BUILT_IN_FLAGS) {
            all.add("builtin:" + b);
        }
        for (String c : getCustomFlagFiles()) {
            all.add("custom:" + c);
        }
        return all;
    }
}