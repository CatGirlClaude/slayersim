package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Structured SkyBlock item usage or application requirement evaluated against {@link SkyblockProfile}.
 */
public record ItemRequirement(
        Type type,
        SkillType skill,
        SlayerType slayer,
        String collectionTarget,
        DungeonFloor dungeonFloor,
        int level
) {

    public enum Type {
        SKILL,
        SLAYER,
        COLLECTION,
        DUNGEON_FLOOR
    }

    private static final long WARNING_COOLDOWN_TICKS = 40L;
    private static final Map<UUID, Long> LAST_WARNING_TICK = new ConcurrentHashMap<>();

    private static final Pattern SKILL_PATTERN = Pattern.compile(
            "^(?:[❣☠]\\s*)?Requires\\s+([A-Za-z]+)\\s+Skill\\s+(\\d+)\\.?$"
    );
    private static final Pattern SLAYER_PATTERN = Pattern.compile(
            "^(?:[❣☠]\\s*)?Requires\\s+([A-Za-z]+)\\s+Slayer\\s+(\\d+)\\.?$"
    );
    private static final Pattern COLLECTION_PATTERN = Pattern.compile(
            "^(?:[❣☠]\\s*)?Requires\\s+(.+?)\\s+Collection\\s+([IVXLCDM]+|\\d+)\\.?$"
    );
    private static final Pattern DUNGEON_FLOOR_PATTERN = Pattern.compile(
            "^(?:[❣☠]\\s*)?Requires\\s+The\\s+Catacombs\\s+(Entrance|(?:Master\\s+)?Floor\\s+[IVX]+)\\s+Completion\\.?$"
    );

    public static ItemRequirement skill(SkillType skill, int level) {
        return new ItemRequirement(Type.SKILL, skill, null, null, null, Math.max(1, level));
    }

    public static ItemRequirement slayer(SlayerType slayer, int level) {
        return new ItemRequirement(Type.SLAYER, null, slayer, null, null, Math.max(1, level));
    }

    public static ItemRequirement collection(String collectionTarget, int tier) {
        return new ItemRequirement(Type.COLLECTION, null, null, collectionTarget, null, Math.max(1, tier));
    }

    public static ItemRequirement dungeonFloor(DungeonFloor floor) {
        return new ItemRequirement(Type.DUNGEON_FLOOR, null, null, null, floor, 1);
    }

    public boolean isMet(SkyblockProfile profile) {
        if (profile == null) {
            return false;
        }
        return switch (type) {
            case SKILL -> skill == null || profile.getSkillLevel(skill) >= level;
            case SLAYER -> slayer == null || profile.getSlayerLevel(slayer) >= level;
            case COLLECTION -> {
                CollectionRegistry.loadDefaults();
                CollectionDef def = CollectionRegistry.findByDisplayNameOrId(collectionTarget);
                if (def == null) {
                    yield true;
                }
                yield def.getTierForAmount(profile.getCollectionAmount(def.id())) >= level;
            }
            case DUNGEON_FLOOR -> profile.hasCompletedDungeonFloor(dungeonFloor);
        };
    }

    public static boolean areMet(List<ItemRequirement> requirements, SkyblockProfile profile) {
        if (requirements == null || requirements.isEmpty()) {
            return true;
        }
        for (ItemRequirement req : requirements) {
            if (req != null && !req.isMet(profile)) {
                return false;
            }
        }
        return true;
    }

    public static ItemRequirement firstUnmet(List<ItemRequirement> requirements, SkyblockProfile profile) {
        if (requirements == null || requirements.isEmpty()) {
            return null;
        }
        for (ItemRequirement req : requirements) {
            if (req != null && !req.isMet(profile)) {
                return req;
            }
        }
        return null;
    }

    public String formatDisplay() {
        return switch (type) {
            case SKILL -> {
                String name = skill == null
                        ? "Skill"
                        : (skill == SkillType.DUNGEONEERING ? "Catacombs" : skill.getDisplayName());
                yield name + " Skill " + level;
            }
            case SLAYER -> (slayer != null ? slayer.getDisplayName() : "Slayer") + " " + level;
            case COLLECTION -> {
                CollectionRegistry.loadDefaults();
                CollectionDef def = CollectionRegistry.findByDisplayNameOrId(collectionTarget);
                String name = def != null ? def.displayName() : (collectionTarget != null ? collectionTarget : "Collection");
                yield name + " Collection " + Enchant.toRoman(level);
            }
            case DUNGEON_FLOOR -> "The Catacombs "
                    + (dungeonFloor != null ? dungeonFloor.getDisplayName() : "Floor")
                    + " Completion";
        };
    }

    public static ItemRequirement parseLoreLine(String rawLine) {
        if (rawLine == null || rawLine.isBlank()) {
            return null;
        }
        String plain = CollectionItems.stripLegacyCodes(rawLine).trim();
        if (plain.isEmpty()) {
            return null;
        }

        Matcher skillMatcher = SKILL_PATTERN.matcher(plain);
        if (skillMatcher.matches()) {
            String rawSkill = skillMatcher.group(1);
            int reqLevel = Integer.parseInt(skillMatcher.group(2));
            SkillType skill = "Catacombs".equalsIgnoreCase(rawSkill)
                    ? SkillType.DUNGEONEERING
                    : SkillType.fromId(rawSkill);
            return skill != null ? skill(skill, reqLevel) : null;
        }

        Matcher slayerMatcher = SLAYER_PATTERN.matcher(plain);
        if (slayerMatcher.matches()) {
            SlayerType slayer = SlayerType.fromId(slayerMatcher.group(1));
            int reqLevel = Integer.parseInt(slayerMatcher.group(2));
            return slayer != null ? slayer(slayer, reqLevel) : null;
        }

        Matcher collectionMatcher = COLLECTION_PATTERN.matcher(plain);
        if (collectionMatcher.matches()) {
            String target = collectionMatcher.group(1).trim();
            int tier = parseRomanOrInt(collectionMatcher.group(2));
            return tier > 0 ? collection(target, tier) : null;
        }

        Matcher floorMatcher = DUNGEON_FLOOR_PATTERN.matcher(plain);
        if (floorMatcher.matches()) {
            DungeonFloor floor = parseDungeonFloorName(floorMatcher.group(1));
            return floor != null ? dungeonFloor(floor) : null;
        }

        return null;
    }

    public static List<ItemRequirement> parseLoreLines(List<String> rawLines) {
        if (rawLines == null || rawLines.isEmpty()) {
            return List.of();
        }
        List<ItemRequirement> parsed = new ArrayList<>();
        for (String line : rawLines) {
            ItemRequirement req = parseLoreLine(line);
            if (req != null) {
                parsed.add(req);
            }
        }
        return parsed.isEmpty() ? List.of() : List.copyOf(parsed);
    }

    public static void notifyCannotUse(ServerPlayer player, ItemRequirement unmet) {
        if (player == null || unmet == null || player.level().getServer() == null) {
            return;
        }
        long now = player.level().getServer().getTickCount();
        Long last = LAST_WARNING_TICK.get(player.getUUID());
        if (last != null && now - last < WARNING_COOLDOWN_TICKS) {
            return;
        }
        LAST_WARNING_TICK.put(player.getUUID(), now);
        MenuIcons.playErrorSound(player);
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("You cannot use this item! Requires ", ChatFormatting.RED),
                MenuIcons.text(unmet.formatDisplay(), ChatFormatting.DARK_RED),
                MenuIcons.text(".", ChatFormatting.RED)
        ));
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) {
            LAST_WARNING_TICK.remove(playerId);
        }
    }

    public static void clearAll() {
        LAST_WARNING_TICK.clear();
    }

    private static DungeonFloor parseDungeonFloorName(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if ("Entrance".equalsIgnoreCase(trimmed)) {
            return DungeonFloor.ENTRANCE;
        }
        boolean master = trimmed.regionMatches(true, 0, "Master ", 0, 7);
        String floorPart = master ? trimmed.substring(7).trim() : trimmed;
        if (!floorPart.regionMatches(true, 0, "Floor ", 0, 6)) {
            return null;
        }
        int num = parseRomanOrInt(floorPart.substring(6).trim());
        if (num <= 0) {
            return null;
        }
        return DungeonFloor.fromCode((master ? "M" : "F") + num);
    }

    private static int parseRomanOrInt(String token) {
        if (token == null || token.isBlank()) {
            return 0;
        }
        String trimmed = token.trim().toUpperCase(Locale.ROOT);
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException ignored) {
            int total = 0;
            int prev = 0;
            for (int i = trimmed.length() - 1; i >= 0; i--) {
                int val = switch (trimmed.charAt(i)) {
                    case 'I' -> 1;
                    case 'V' -> 5;
                    case 'X' -> 10;
                    case 'L' -> 50;
                    case 'C' -> 100;
                    case 'D' -> 500;
                    case 'M' -> 1000;
                    default -> 0;
                };
                if (val == 0) {
                    return 0;
                }
                if (val < prev) {
                    total -= val;
                } else {
                    total += val;
                    prev = val;
                }
            }
            return total;
        }
    }
}
