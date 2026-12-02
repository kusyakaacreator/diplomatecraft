package com.diplomatecraft.politics;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class AlliancePathSystem {
    public enum Path {
        EUROPEAN_UNION("eu"),
        INDEPENDENT("independent"),
        EURASIAN_UNION("eaeu");

        private final String id;

        Path(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return "info.diplomatecraft.path." + id;
        }

        public static Optional<Path> fromId(String id) {
            if (id == null) {
                return Optional.empty();
            }
            String normalized = id.toLowerCase(Locale.ROOT);
            for (Path path : values()) {
                if (path.id.equals(normalized)) {
                    return Optional.of(path);
                }
            }
            return Optional.empty();
        }
    }

    public enum Decision {
        EU_ASSOCIATION_AGREEMENT(Path.EUROPEAN_UNION, 30),
        EU_REGULATORY_ALIGNMENT(Path.EUROPEAN_UNION, 30),
        EU_ACCESSION_NEGOTIATIONS(Path.EUROPEAN_UNION, 40),
        EAEU_COOPERATION_AGREEMENT(Path.EURASIAN_UNION, 30),
        EAEU_CUSTOMS_HARMONIZATION(Path.EURASIAN_UNION, 30),
        EAEU_ACCESSION_TREATY(Path.EURASIAN_UNION, 40);

        private final Path path;
        private final int progress;

        Decision(Path path, int progress) {
            this.path = path;
            this.progress = progress;
        }

        public Path getPath() {
            return path;
        }

        public int getProgress() {
            return progress;
        }

        public static Optional<Decision> fromId(String id) {
            if (id == null) {
                return Optional.empty();
            }
            try {
                return Optional.of(valueOf(id.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                return Optional.empty();
            }
        }
    }

    private Path selectedCourse = Path.INDEPENDENT;
    private Path memberOf;
    private int euProgress;
    private int eaeuProgress;
    private final Set<Decision> completedDecisions = new HashSet<>();
    private final Map<String, Path> partyCourses = new HashMap<>();

    public Path getSelectedCourse() {
        return selectedCourse;
    }

    public Optional<Path> getMembership() {
        return Optional.ofNullable(memberOf);
    }

    public int getEuProgress() {
        return euProgress;
    }

    public int getEaeuProgress() {
        return eaeuProgress;
    }

    public int getProgress(Path path) {
        return switch (path) {
            case EUROPEAN_UNION -> euProgress;
            case EURASIAN_UNION -> eaeuProgress;
            case INDEPENDENT -> 0;
        };
    }

    public boolean selectCourse(Path path) {
        if (memberOf != null || path == null) {
            return false;
        }
        selectedCourse = path;
        return true;
    }

    public boolean canTakeDecision(Decision decision) {
        return decision != null
                && memberOf == null
                && selectedCourse == decision.path
                && !completedDecisions.contains(decision);
    }

    public boolean takeDecision(Decision decision) {
        if (!canTakeDecision(decision)) {
            return false;
        }
        completedDecisions.add(decision);
        if (decision.path == Path.EUROPEAN_UNION) {
            euProgress = Math.min(100, euProgress + decision.progress);
            if (euProgress == 100) {
                memberOf = Path.EUROPEAN_UNION;
            }
        } else {
            eaeuProgress = Math.min(100, eaeuProgress + decision.progress);
            if (eaeuProgress == 100) {
                memberOf = Path.EURASIAN_UNION;
            }
        }
        return true;
    }

    public Path getPartyCourse(String partyName) {
        return partyCourses.getOrDefault(partyName, Path.INDEPENDENT);
    }

    public Map<String, Path> getPartyCourses() {
        return Collections.unmodifiableMap(partyCourses);
    }

    public boolean setPartyCourse(String partyName, Path path) {
        if (partyName == null || partyName.isBlank() || path == null) {
            return false;
        }
        partyCourses.put(partyName, path);
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("SelectedCourse", selectedCourse.name());
        tag.putInt("EuProgress", euProgress);
        tag.putInt("EaeuProgress", eaeuProgress);
        if (memberOf != null) {
            tag.putString("MemberOf", memberOf.name());
        }

        ListTag decisions = new ListTag();
        for (Decision decision : completedDecisions) {
            decisions.add(net.minecraft.nbt.StringTag.valueOf(decision.name()));
        }
        tag.put("CompletedDecisions", decisions);

        ListTag parties = new ListTag();
        for (Map.Entry<String, Path> entry : partyCourses.entrySet()) {
            CompoundTag party = new CompoundTag();
            party.putString("Name", entry.getKey());
            party.putString("Path", entry.getValue().name());
            parties.add(party);
        }
        tag.put("PartyCourses", parties);
        return tag;
    }

    public void load(CompoundTag tag) {
        selectedCourse = readPath(tag.getString("SelectedCourse"), Path.INDEPENDENT);
        memberOf = tag.contains("MemberOf")
                ? readPath(tag.getString("MemberOf"), null)
                : null;
        if (memberOf == Path.INDEPENDENT) {
            memberOf = null;
        }
        euProgress = clampProgress(tag.getInt("EuProgress"));
        eaeuProgress = clampProgress(tag.getInt("EaeuProgress"));
        if (memberOf == Path.EUROPEAN_UNION) {
            euProgress = 100;
        } else if (memberOf == Path.EURASIAN_UNION) {
            eaeuProgress = 100;
        }

        completedDecisions.clear();
        ListTag decisions = tag.getList("CompletedDecisions", Tag.TAG_STRING);
        for (int i = 0; i < decisions.size(); i++) {
            Decision.fromId(decisions.getString(i)).ifPresent(completedDecisions::add);
        }

        partyCourses.clear();
        ListTag parties = tag.getList("PartyCourses", Tag.TAG_COMPOUND);
        for (int i = 0; i < parties.size(); i++) {
            CompoundTag party = parties.getCompound(i);
            String name = party.getString("Name");
            Path path = readPath(party.getString("Path"), null);
            if (!name.isBlank() && path != null) {
                partyCourses.put(name, path);
            }
        }
    }

    private static Path readPath(String value, Path fallback) {
        try {
            return Path.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private static int clampProgress(int progress) {
        return Math.max(0, Math.min(100, progress));
    }
}
