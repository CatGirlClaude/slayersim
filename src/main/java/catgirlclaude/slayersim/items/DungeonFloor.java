package catgirlclaude.slayersim.items;

/**
 * Catacombs &amp; Master Mode floors of origin for Dungeon Mob Armor drops.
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
    M1("M1", "Master Floor I", 8, true),
    M2("M2", "Master Floor II", 9, true),
    M3("M3", "Master Floor III", 10, true),
    M4("M4", "Master Floor IV", 11, true),
    M5("M5", "Master Floor V", 12, true),
    M6("M6", "Master Floor VI", 13, true),
    M7("M7", "Master Floor VII", 14, true);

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

    public static DungeonFloor fromCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        for (DungeonFloor floor : values()) {
            if (floor.code.equalsIgnoreCase(code) || floor.name().equalsIgnoreCase(code)) {
                return floor;
            }
        }
        return null;
    }
}
