package catgirlclaude.slayersim.world;

import java.util.List;

/**
 * Named warp destination on a SkyBlock island, supporting {@code /warp <id>} and
 * prefixless command aliases (e.g. {@code /end}, {@code /sepulture}).
 */
public record WarpPoint(
        String id,
        String displayName,
        IslandId island,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        List<String> aliases,
        boolean placeholder
) {
    public WarpPoint withPosition(
            IslandId newIsland,
            double newX,
            double newY,
            double newZ,
            float newYaw,
            float newPitch,
            boolean newPlaceholder
    ) {
        return new WarpPoint(id, displayName, newIsland, newX, newY, newZ, newYaw, newPitch, aliases, newPlaceholder);
    }
}
