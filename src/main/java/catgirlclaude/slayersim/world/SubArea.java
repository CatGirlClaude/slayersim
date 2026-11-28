package catgirlclaude.slayersim.world;

import net.minecraft.core.BlockPos;

/**
 * Axis-aligned bounding box representing a named SkyBlock sub-area on an island
 * (e.g., Village, Dragon's Nest, Void Sepulture, Smoldering Tomb).
 */
public record SubArea(
        String id,
        String displayName,
        IslandId island,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ,
        int priority,
        boolean placeholder
) {
    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public boolean contains(BlockPos pos) {
        return contains(pos.getX(), pos.getY(), pos.getZ());
    }
}
