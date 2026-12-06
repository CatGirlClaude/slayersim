package catgirlclaude.slayersim.items;

import java.util.List;
import java.util.Locale;

/**
 * Catacombs &amp; Master Mode floors of origin for Dungeon Mob Armor drops.
 *
 * <p>Master Floors I–IV are omitted because they are statistically identical to
 * Catacombs Floors IV–VII; legacy codes {@code M1}–{@code M4} resolve to {@code F4}–{@code F7}.</p>
 */
public enum DungeonFloor {
    ENTRANCE("E", "Entrance", 0, false),
    F1("F1", "Floor I", 1, false),
    F2("F2", "Floor II", 2, false),
    F3("F3", "Floor III", 3, false),
    F4("F4", "Floor IV", 4, false),
    F5("F5", "Floor V", 5, false),
    F6("F6", "Floor VI", 6, false),
    F7("F7", "Floor VII", 7, false),
    M5("M5", "Master Floor V", 8, true),
    M6("M6", "Master Floor VI", 9, true),
    M7("M7", "Master Floor VII", 10, true);

    private final String code;
    private final String displayName;
    private final int tier;
    private final boolean masterMode;

    DungeonFloor(String code, String displayName, int tier, boolean masterMode) {
        this.code = code;
        this.displayName = displayName;
        this.tier = tier;
        this.masterMode = masterMode;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getTier() {
        return tier;
    }

    public boolean isMasterMode() {
        return masterMode;
    }

    public DungeonFloor next() {
        DungeonFloor[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public DungeonFloor previous() {
        DungeonFloor[] all = values();
        return all[Math.floorMod(ordinal() - 1, all.length)];
    }

    public DungeonFloor nextIn(List<DungeonFloor> allowed) {
        if (allowed == null || allowed.isEmpty()) {
            return next();
        }
        int idx = allowed.indexOf(this);
        if (idx < 0) {
            return allowed.getFirst();
        }
        return allowed.get((idx + 1) % allowed.size());
    }

    public DungeonFloor previousIn(List<DungeonFloor> allowed) {
        if (allowed == null || allowed.isEmpty()) {
            return previous();
        }
        int idx = allowed.indexOf(this);
        if (idx < 0) {
            return allowed.getLast();
        }
        return allowed.get(Math.floorMod(idx - 1, allowed.size()));
    }

    public static DungeonFloor fromCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        switch (normalized) {
            case "M1":
                return F4;
            case "M2":
                return F5;
            case "M3":
                return F6;
            case "M4":
                return F7;
            default:
                break;
        }
        for (DungeonFloor floor : values()) {
            if (floor.code.equalsIgnoreCase(normalized) || floor.name().equalsIgnoreCase(normalized)) {
                return floor;
            }
        }
        return null;
    }
}
