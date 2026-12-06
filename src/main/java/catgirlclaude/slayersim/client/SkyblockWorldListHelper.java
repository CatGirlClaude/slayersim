package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.world.SkyblockWorldScope;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelSummary;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Pure formatting, detection, filtering, and pinning helpers for SkyBlock worlds
 * displayed in the Singleplayer {@code WorldSelectionList}.
 */
public final class SkyblockWorldListHelper {

    public static final Identifier SKYBLOCK_WORLD_ICON =
            Identifier.fromNamespaceAndPath("slayersim", "textures/gui/skyblock_world_icon.png");

    public static final int DIVIDER_HEIGHT = 16;

    private static final String LEGACY_DEDICATED_NAME = "SlayerSim SkyBlock";

    private SkyblockWorldListHelper() {
    }

    public record PartitionedWorlds<T>(List<T> pinned, List<T> normal) {
        public boolean hasDivider() {
            return !this.pinned.isEmpty() && !this.normal.isEmpty();
        }
    }

    public static boolean isDedicatedSkyblockWorldId(String levelId) {
        return levelId != null && SkyblockWorldScope.DEDICATED_WORLD_FOLDER.equalsIgnoreCase(levelId);
    }

    public static boolean isDedicatedSkyblockWorld(LevelSummary summary) {
        return summary != null && isDedicatedSkyblockWorldId(summary.getLevelId());
    }

    public static boolean isSkyblockWorld(LevelSummary summary) {
        if (summary == null) {
            return false;
        }
        if (isDedicatedSkyblockWorld(summary)) {
            return true;
        }
        Path iconPath = summary.getIcon();
        return iconPath != null && SkyblockWorldScope.isSkyblockSaveDir(iconPath.getParent());
    }

    public static String resolveDisplayName(String levelId, String rawLevelName) {
        if (isDedicatedSkyblockWorldId(levelId)) {
            if (rawLevelName == null || rawLevelName.isBlank()
                    || rawLevelName.equalsIgnoreCase(LEGACY_DEDICATED_NAME)
                    || rawLevelName.equalsIgnoreCase(SkyblockWorldScope.DEDICATED_WORLD_FOLDER)
                    || rawLevelName.equalsIgnoreCase(SkyblockWorldScope.DEDICATED_WORLD_NAME)) {
                return SkyblockWorldScope.DEDICATED_WORLD_NAME;
            }
            return rawLevelName;
        }
        if (rawLevelName == null || rawLevelName.isBlank()) {
            return levelId == null ? "" : levelId;
        }
        return rawLevelName;
    }

    public static Component formatDisplayNameComponent(LevelSummary summary) {
        String resolved = resolveDisplayName(summary.getLevelId(), summary.getLevelName());
        MutableComponent base = Component.literal(resolved);
        if (isDedicatedSkyblockWorld(summary)) {
            return base.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        }
        return base.withStyle(ChatFormatting.GOLD);
    }

    public static String formatSubtitleText(String levelId, String formattedLastPlayed) {
        String baseLabel = isDedicatedSkyblockWorldId(levelId)
                ? "SlayerSim"
                : (levelId == null ? "" : levelId);
        if (formattedLastPlayed != null && !formattedLastPlayed.isEmpty()) {
            return baseLabel + " (" + formattedLastPlayed + ")";
        }
        return baseLabel;
    }

    /**
     * Builds the third info line for compatible, playable SkyBlock worlds, or returns
     * {@code null} when vanilla should retain warning/error status text.
     */
    public static Component formatInfoComponent(LevelSummary summary) {
        if (summary == null
                || !summary.isCompatible()
                || summary.isLocked()
                || summary.requiresManualConversion()
                || summary.isDisabled()) {
            return null;
        }
        return Component.literal("SkyBlock Sandbox")
                .withColor(0xFFE0C068)
                .append(Component.literal(", Version: ").withColor(0xFF808080))
                .append(summary.getWorldVersionName().copy().withColor(0xFF808080));
    }

    public static boolean matchesExtraFilter(
            String lowerFilter,
            String levelId,
            String rawLevelName,
            boolean isSkyblock
    ) {
        if (!isSkyblock || lowerFilter == null || lowerFilter.isEmpty()) {
            return false;
        }
        if ("skyblock".contains(lowerFilter) || "slayersim".contains(lowerFilter)) {
            return true;
        }
        String resolved = resolveDisplayName(levelId, rawLevelName).toLowerCase(Locale.ROOT);
        return resolved.contains(lowerFilter);
    }

    /**
     * Partitions worlds into pinned SkyBlock worlds (dedicated world first, then opted-in
     * SkyBlock worlds) and normal worlds while preserving relative order within each group.
     */
    public static <T> PartitionedWorlds<T> partitionWorlds(
            List<T> items,
            Predicate<T> isSkyblock,
            Predicate<T> isDedicated
    ) {
        List<T> dedicated = new ArrayList<>();
        List<T> optedIn = new ArrayList<>();
        List<T> normal = new ArrayList<>();
        for (T item : items) {
            if (isDedicated.test(item)) {
                dedicated.add(item);
            } else if (isSkyblock.test(item)) {
                optedIn.add(item);
            } else {
                normal.add(item);
            }
        }
        List<T> pinned = new ArrayList<>(dedicated.size() + optedIn.size());
        pinned.addAll(dedicated);
        pinned.addAll(optedIn);
        return new PartitionedWorlds<>(List.copyOf(pinned), List.copyOf(normal));
    }
}
