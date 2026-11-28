package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Manages configurable {@link MobSpawnerZone}s across SkyBlock island dimensions.
 *
 * <p>Default zones are placeholders marked {@code placeholder = true} until final
 * Bobby {@code .mca} island maps are provided.</p>
 */
public final class MobSpawnerManager {

    private static final double ACTIVATION_RANGE_SQ = 64.0 * 64.0;
    private static final Map<String, MobSpawnerZone> ZONES = new LinkedHashMap<>();
    private static final Map<String, Set<UUID>> ALIVE_BY_ZONE = new HashMap<>();
    private static final Map<String, Long> NEXT_SPAWN_TICK = new HashMap<>();

    static {
        resetDefaults();
    }

    private MobSpawnerManager() {
    }

    public static synchronized void resetDefaults() {
        ZONES.clear();
        ALIVE_BY_ZONE.clear();
        NEXT_SPAWN_TICK.clear();

        // Real island coordinates matching the Stillmap The End & Crimson Isle worlds
        registerZone(new MobSpawnerZone("end_endermen", IslandId.THE_END, SkyblockMobType.ENDERMAN,
                -520.5, 100.0, -275.5, 14.0, 5, 100, false));
        registerZone(new MobSpawnerZone("end_zealots", IslandId.THE_END, SkyblockMobType.ZEALOT,
                -671.5, 9.0, -275.5, 18.0, 6, 100, false));
        registerZone(new MobSpawnerZone("sepulture_fanatics", IslandId.THE_END, SkyblockMobType.VOIDLING_FANATIC,
                -571.5, 7.0, -317.5, 16.0, 5, 120, false));
        registerZone(new MobSpawnerZone("sepulture_extremists", IslandId.THE_END, SkyblockMobType.VOIDLING_EXTREMIST,
                -585.5, 7.0, -305.5, 12.0, 2, 200, false));
        registerZone(new MobSpawnerZone("crimson_blazes", IslandId.CRIMSON_ISLE, SkyblockMobType.BLAZE,
                -360.5, 80.0, -520.5, 16.0, 5, 120, false));
        registerZone(new MobSpawnerZone("tomb_smoldering", IslandId.CRIMSON_ISLE, SkyblockMobType.SMOLDERING_BLAZE,
                -355.5, 59.0, -1013.5, 16.0, 5, 120, false));
        registerZone(new MobSpawnerZone("tomb_millenia", IslandId.CRIMSON_ISLE, SkyblockMobType.MILLENIA_AGED_BLAZE,
                -340.5, 59.0, -1030.5, 12.0, 2, 200, false));
    }

    public static synchronized void registerZone(MobSpawnerZone zone) {
        ZONES.put(zone.id().toLowerCase(Locale.ROOT), zone);
    }

    public static synchronized Collection<MobSpawnerZone> getZones() {
        return Collections.unmodifiableCollection(ZONES.values());
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % 20L != 0L) {
            return;
        }

        for (MobSpawnerZone zone : ZONES.values()) {
            ServerLevel level = server.getLevel(zone.island().getDimensionKey());
            if (level == null || !hasNearbyPlayer(level, zone)) {
                continue;
            }

            Set<UUID> alive = ALIVE_BY_ZONE.computeIfAbsent(zone.id(), k -> new HashSet<>());
            alive.removeIf(uuid -> {
                Entity e = level.getEntity(uuid);
                return e == null || !e.isAlive();
            });

            if (alive.size() >= zone.maxAlive()) {
                continue;
            }
            long readyAt = NEXT_SPAWN_TICK.getOrDefault(zone.id(), 0L);
            if (now < readyAt) {
                continue;
            }

            BlockPos spawnPos = findSafeGroundPosition(level, zone);
            if (spawnPos != null) {
                LivingEntity spawned = zone.mobType().spawn(
                        level,
                        spawnPos.getX() + 0.5,
                        spawnPos.getY(),
                        spawnPos.getZ() + 0.5
                );
                if (spawned != null) {
                    alive.add(spawned.getUUID());
                }
            }
            NEXT_SPAWN_TICK.put(zone.id(), now + zone.intervalTicks());
        }
    }

    private static boolean hasNearbyPlayer(ServerLevel level, MobSpawnerZone zone) {
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - zone.centerX();
            double dy = player.getY() - zone.centerY();
            double dz = player.getZ() - zone.centerZ();
            if (dx * dx + dy * dy + dz * dz <= ACTIVATION_RANGE_SQ) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos findSafeGroundPosition(ServerLevel level, MobSpawnerZone zone) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double dist = rng.nextDouble() * zone.radius();
            int x = (int) Math.floor(zone.centerX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(zone.centerZ() + Math.sin(angle) * dist);
            int baseY = (int) Math.floor(zone.centerY());

            for (int dy = 3; dy >= -4; dy--) {
                BlockPos feet = new BlockPos(x, baseY + dy, z);
                BlockPos below = feet.below();
                if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                        && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                    return feet;
                }
            }
        }
        return null;
    }

    public static synchronized void clearRuntime() {
        ALIVE_BY_ZONE.clear();
        NEXT_SPAWN_TICK.clear();
    }
}
