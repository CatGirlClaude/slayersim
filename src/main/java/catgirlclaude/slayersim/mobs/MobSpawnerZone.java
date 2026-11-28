package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.world.IslandId;

/**
 * Configurable mob spawner zone for SkyBlock island areas.
 */
public record MobSpawnerZone(
        String id,
        IslandId island,
        SkyblockMobType mobType,
        double centerX,
        double centerY,
        double centerZ,
        double radius,
        int maxAlive,
        int intervalTicks,
        boolean placeholder
) {
}
