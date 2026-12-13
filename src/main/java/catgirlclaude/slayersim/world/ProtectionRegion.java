package catgirlclaude.slayersim.world;

import net.minecraft.core.BlockPos;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable spatial or island-wide protection region with priority and {@link RegionFlag} overrides.
 */
public final class ProtectionRegion {

    private final String id;
    private final IslandId island;
    private final int priority;
    private final boolean global;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final Map<RegionFlag, RegionFlag.FlagState> flags;

    private ProtectionRegion(
            String id,
            IslandId island,
            int priority,
            boolean global,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            Map<RegionFlag, RegionFlag.FlagState> flags
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.island = Objects.requireNonNull(island, "island");
        this.priority = priority;
        this.global = global;
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
        EnumMap<RegionFlag, RegionFlag.FlagState> copy = new EnumMap<>(RegionFlag.class);
        if (flags != null) {
            copy.putAll(flags);
        }
        this.flags = Collections.unmodifiableMap(copy);
    }

    public static ProtectionRegion globalRegion(
            String id,
            IslandId island,
            int priority,
            Map<RegionFlag, RegionFlag.FlagState> flags
    ) {
        return new ProtectionRegion(id, island, priority, true, 0, 0, 0, 0, 0, 0, flags);
    }

    public static ProtectionRegion boxRegion(
            String id,
            IslandId island,
            int priority,
            int x1,
            int y1,
            int z1,
            int x2,
            int y2,
            int z2,
            Map<RegionFlag, RegionFlag.FlagState> flags
    ) {
        return new ProtectionRegion(id, island, priority, false, x1, y1, z1, x2, y2, z2, flags);
    }

    public String getId() {
        return id;
    }

    public IslandId getIsland() {
        return island;
    }

    public int getPriority() {
        return priority;
    }

    public boolean isGlobal() {
        return global;
    }

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public Map<RegionFlag, RegionFlag.FlagState> getFlags() {
        return flags;
    }

    public RegionFlag.FlagState getFlag(RegionFlag flag) {
        return flag == null ? null : flags.get(flag);
    }

    public boolean contains(IslandId targetIsland, BlockPos pos) {
        if (targetIsland == null || targetIsland != island) {
            return false;
        }
        if (global) {
            return true;
        }
        if (pos == null) {
            return false;
        }
        return pos.getX() >= minX && pos.getX() <= maxX
                && pos.getY() >= minY && pos.getY() <= maxY
                && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }
}
