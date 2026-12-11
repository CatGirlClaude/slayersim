package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.world.IslandId;

import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;

/**
 * Configurable mob spawner zone for SkyBlock island areas, supporting both
 * discrete point nodes (e.g., 9x9 Dragon's Nest / Outer End nodes) and
 * multi-mob shelf region spawners (e.g., Void Sepulture) with synchronized wave timings.
 */
public record MobSpawnerZone(
        String id,
        IslandId island,
        String group,
        List<WeightedMob> mobPool,
        double centerX,
        double centerY,
        double centerZ,
        int halfExtentX,
        int halfExtentZ,
        int yMin,
        int yMax,
        int maxAlive,
        int maxPerWave,
        int intervalTicks,
        int phaseOffsetTicks,
        double activationRange,
        double leashRange,
        boolean placeholder
) {

    public record WeightedMob(SkyblockMobType mobType, double weight) {
        public WeightedMob {
            Objects.requireNonNull(mobType, "mobType must not be null");
            if (!Double.isFinite(weight) || weight <= 0.0) {
                throw new IllegalArgumentException("weight must be positive, got " + weight);
            }
        }
    }

    public MobSpawnerZone {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(island, "island must not be null");
        group = (group == null || group.isBlank()) ? island.getId() : group;
        if (mobPool == null || mobPool.isEmpty()) {
            throw new IllegalArgumentException("mobPool must not be empty for zone " + id);
        }
        mobPool = List.copyOf(mobPool);
        halfExtentX = Math.max(0, halfExtentX);
        halfExtentZ = Math.max(0, halfExtentZ);
        if (yMax < yMin) {
            int tmp = yMin;
            yMin = yMax;
            yMax = tmp;
        }
        maxAlive = Math.max(1, maxAlive);
        maxPerWave = Math.max(1, maxPerWave);
        intervalTicks = Math.max(0, intervalTicks);
        activationRange = Math.max(16.0, activationRange);
        leashRange = Math.max(16.0, leashRange);
    }

    /**
     * Returns the highest-weight mob type in this zone's pool.
     */
    public SkyblockMobType mobType() {
        WeightedMob best = mobPool.getFirst();
        for (int i = 1; i < mobPool.size(); i++) {
            WeightedMob candidate = mobPool.get(i);
            if (candidate.weight() > best.weight()) {
                best = candidate;
            }
        }
        return best.mobType();
    }

    /**
     * Picks a mob type from {@link #mobPool} using weighted random selection.
     */
    public SkyblockMobType pickMobType(DoubleSupplier rng01) {
        if (mobPool.size() == 1) {
            return mobPool.getFirst().mobType();
        }
        double totalWeight = 0.0;
        for (WeightedMob entry : mobPool) {
            totalWeight += entry.weight();
        }
        double roll = Math.clamp(rng01.getAsDouble(), 0.0, 1.0 - 1e-12) * totalWeight;
        double cumulative = 0.0;
        for (WeightedMob entry : mobPool) {
            cumulative += entry.weight();
            if (roll < cumulative) {
                return entry.mobType();
            }
        }
        return mobPool.getLast().mobType();
    }

    /**
     * Returns the home restriction radius (in blocks) used to keep idle mobs near their spawner.
     */
    public int homeRadius() {
        return Math.max(10, Math.max(halfExtentX, halfExtentZ) + 6);
    }

    /**
     * Computes the smallest server tick strictly greater than {@code now} that satisfies
     * {@code (t - phaseOffsetTicks) % intervalTicks == 0}.
     */
    public long nextAlignedWaveTick(long now) {
        if (intervalTicks <= 0) {
            return now + 20L;
        }
        long period = intervalTicks;
        long offset = Math.floorMod(phaseOffsetTicks, period);
        long mod = Math.floorMod(now - offset, period);
        return now + (period - mod);
    }
}
