package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.mobs.MobSpawnerZone.WeightedMob;
import catgirlclaude.slayersim.world.IslandId;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Manages configurable {@link MobSpawnerZone}s loaded from {@code data/slayersim/mob_spawners.json}
 * across SkyBlock island dimensions, including synchronized wave refills, cold-start
 * population, headroom-safe placement, and leash/void cleanup.
 */
public final class MobSpawnerManager {

    private static final String RESOURCE_PATH = "/data/slayersim/mob_spawners.json";
    private static final double PLAYER_LEASH_GRACE_SQ = 16.0 * 16.0;
    private static final double MIN_SPAWN_PLAYER_DIST_HORIZ_SQ = 2.5 * 2.5;
    private static final int PLACEMENT_ATTEMPTS = 12;

    private static final Map<String, MobSpawnerZone> ZONES = new LinkedHashMap<>();
    private static final Map<String, Set<UUID>> ALIVE_BY_ZONE = new HashMap<>();
    private static final Map<String, Long> NEXT_SPAWN_TICK = new HashMap<>();
    private static final Set<String> COLD_STARTED = new HashSet<>();

    static {
        resetDefaults();
    }

    private MobSpawnerManager() {
    }

    public static synchronized void resetDefaults() {
        ZONES.clear();
        ALIVE_BY_ZONE.clear();
        NEXT_SPAWN_TICK.clear();
        COLD_STARTED.clear();
        loadFromResource();
    }

    private static void loadFromResource() {
        try (InputStream stream = MobSpawnerManager.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream == null) {
                throw new IllegalStateException("Missing bundled spawner resource: " + RESOURCE_PATH);
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("zones");
            if (arr == null) {
                throw new IllegalStateException("Missing 'zones' array in " + RESOURCE_PATH);
            }
            for (JsonElement elem : arr) {
                if (!elem.isJsonObject()) {
                    continue;
                }
                registerZone(parseZone(elem.getAsJsonObject()));
            }
        } catch (RuntimeException e) {
            Slayersim.LOGGER.error("Failed to load mob spawners from {}", RESOURCE_PATH, e);
            throw e;
        } catch (Exception e) {
            Slayersim.LOGGER.error("Failed to read mob spawners from {}", RESOURCE_PATH, e);
            throw new IllegalStateException("Failed to read " + RESOURCE_PATH, e);
        }
    }

    private static MobSpawnerZone parseZone(JsonObject obj) {
        String id = obj.get("id").getAsString();
        String islandIdStr = obj.get("island").getAsString();
        IslandId island = IslandId.fromId(islandIdStr);
        if (island == null) {
            throw new IllegalArgumentException("Unknown island '" + islandIdStr + "' in zone " + id);
        }
        String group = obj.has("group") ? obj.get("group").getAsString() : island.getId();

        List<WeightedMob> pool = new ArrayList<>();
        JsonArray poolArr = obj.getAsJsonArray("mobPool");
        if (poolArr != null) {
            for (JsonElement pElem : poolArr) {
                JsonObject pObj = pElem.getAsJsonObject();
                String mobId = pObj.get("mob").getAsString();
                SkyblockMobType mobType = SkyblockMobType.fromId(mobId);
                if (mobType == null) {
                    throw new IllegalArgumentException("Unknown SkyblockMobType '" + mobId + "' in zone " + id);
                }
                double weight = pObj.has("weight") ? pObj.get("weight").getAsDouble() : 1.0;
                pool.add(new WeightedMob(mobType, weight));
            }
        }

        return new MobSpawnerZone(
                id,
                island,
                group,
                pool,
                obj.get("centerX").getAsDouble(),
                obj.get("centerY").getAsDouble(),
                obj.get("centerZ").getAsDouble(),
                obj.get("halfExtentX").getAsInt(),
                obj.get("halfExtentZ").getAsInt(),
                obj.get("yMin").getAsInt(),
                obj.get("yMax").getAsInt(),
                obj.get("maxAlive").getAsInt(),
                obj.has("maxPerWave") ? obj.get("maxPerWave").getAsInt() : 1,
                obj.get("intervalTicks").getAsInt(),
                obj.has("phaseOffsetTicks") ? obj.get("phaseOffsetTicks").getAsInt() : 0,
                obj.has("activationRange") ? obj.get("activationRange").getAsDouble() : 96.0,
                obj.has("leashRange") ? obj.get("leashRange").getAsDouble() : 48.0,
                obj.has("placeholder") && obj.get("placeholder").getAsBoolean()
        );
    }

    public static synchronized void registerZone(MobSpawnerZone zone) {
        ZONES.put(zone.id().toLowerCase(Locale.ROOT), zone);
    }

    public static synchronized Collection<MobSpawnerZone> getZones() {
        return Collections.unmodifiableCollection(new ArrayList<>(ZONES.values()));
    }

    public static synchronized List<MobSpawnerZone> getZonesByGroup(String group) {
        if (group == null) {
            return List.of();
        }
        String normalized = group.toLowerCase(Locale.ROOT);
        List<MobSpawnerZone> result = new ArrayList<>();
        for (MobSpawnerZone zone : ZONES.values()) {
            if (zone.group().equalsIgnoreCase(normalized)) {
                result.add(zone);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % 20L != 0L) {
            return;
        }

        for (MobSpawnerZone zone : ZONES.values()) {
            ServerLevel level = server.getLevel(zone.island().getDimensionKey());
            if (level == null) {
                continue;
            }
            if (level.players().isEmpty()) {
                COLD_STARTED.remove(zone.id());
                continue;
            }
            if (!hasNearbyPlayer(level, zone)) {
                continue;
            }

            Set<UUID> alive = ALIVE_BY_ZONE.computeIfAbsent(zone.id(), k -> new HashSet<>());
            pruneAndLeashAlive(level, zone, alive);

            if (alive.size() >= zone.maxAlive()) {
                continue;
            }

            int budget;
            if (COLD_STARTED.add(zone.id())) {
                budget = zone.maxAlive() - alive.size();
                NEXT_SPAWN_TICK.put(zone.id(), zone.nextAlignedWaveTick(now));
            } else {
                long readyAt = NEXT_SPAWN_TICK.getOrDefault(zone.id(), 0L);
                if (now < readyAt) {
                    continue;
                }
                budget = Math.min(zone.maxPerWave(), zone.maxAlive() - alive.size());
                NEXT_SPAWN_TICK.put(zone.id(), zone.nextAlignedWaveTick(now));
            }

            ThreadLocalRandom rng = ThreadLocalRandom.current();
            for (int i = 0; i < budget; i++) {
                SkyblockMobType chosen = zone.pickMobType(rng::nextDouble);
                BlockPos spawnPos = findSafeGroundPosition(level, zone, chosen.getRequiredHeadroomBlocks());
                if (spawnPos == null) {
                    continue;
                }
                LivingEntity spawned = chosen.spawn(
                        level,
                        spawnPos.getX() + 0.5,
                        spawnPos.getY(),
                        spawnPos.getZ() + 0.5
                );
                if (spawned != null) {
                    if (spawned instanceof Mob mob) {
                        mob.setHomeTo(
                                BlockPos.containing(zone.centerX(), zone.centerY(), zone.centerZ()),
                                zone.homeRadius()
                        );
                    }
                    alive.add(spawned.getUUID());
                }
            }
        }
    }

    private static void pruneAndLeashAlive(ServerLevel level, MobSpawnerZone zone, Set<UUID> alive) {
        double leashSq = zone.leashRange() * zone.leashRange();
        Iterator<UUID> it = alive.iterator();
        while (it.hasNext()) {
            UUID uuid = it.next();
            Entity e = level.getEntity(uuid);
            if (e == null || !e.isAlive()) {
                it.remove();
                continue;
            }
            if (e.getY() < -10.0) {
                MobHealthManager.remove(e.getUUID());
                e.discard();
                it.remove();
                continue;
            }
            if (e.getY() < zone.yMin() - 12.0 && !hasPlayerNearEntity(level, e)) {
                MobHealthManager.remove(e.getUUID());
                e.discard();
                it.remove();
                continue;
            }
            double dx = e.getX() - zone.centerX();
            double dy = e.getY() - zone.centerY();
            double dz = e.getZ() - zone.centerZ();
            if (dx * dx + dy * dy + dz * dz > leashSq && !hasPlayerNearEntity(level, e)) {
                MobHealthManager.remove(e.getUUID());
                e.discard();
                it.remove();
                continue;
            }
            if (e instanceof Mob mob && mob.getTarget() == null && !mob.isWithinHome()) {
                mob.getNavigation().moveTo(zone.centerX(), zone.centerY(), zone.centerZ(), 1.0);
            }
        }
    }

    private static boolean hasPlayerNearEntity(ServerLevel level, Entity entity) {
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - entity.getX();
            double dy = player.getY() - entity.getY();
            double dz = player.getZ() - entity.getZ();
            if (dx * dx + dy * dy + dz * dz <= PLAYER_LEASH_GRACE_SQ) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasNearbyPlayer(ServerLevel level, MobSpawnerZone zone) {
        double rangeSq = zone.activationRange() * zone.activationRange();
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - zone.centerX();
            double dy = player.getY() - zone.centerY();
            double dz = player.getZ() - zone.centerZ();
            if (dx * dx + dy * dy + dz * dz <= rangeSq) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos findSafeGroundPosition(ServerLevel level, MobSpawnerZone zone, int requiredHeadroom) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int cx = (int) Math.floor(zone.centerX());
        int cz = (int) Math.floor(zone.centerZ());
        int spanX = zone.halfExtentX() * 2 + 1;
        int spanZ = zone.halfExtentZ() * 2 + 1;

        BlockPos fallback = null;
        for (int attempt = 0; attempt < PLACEMENT_ATTEMPTS; attempt++) {
            int x = cx - zone.halfExtentX() + rng.nextInt(spanX);
            int z = cz - zone.halfExtentZ() + rng.nextInt(spanZ);

            for (int y = zone.yMax(); y >= zone.yMin(); y--) {
                BlockPos feet = new BlockPos(x, y, z);
                if (!level.isLoaded(feet)) {
                    break;
                }
                if (!isStandablePosition(level, feet, requiredHeadroom)) {
                    continue;
                }
                if (isClearOfPlayers(level, feet)) {
                    return feet;
                }
                if (fallback == null) {
                    fallback = feet;
                }
                break;
            }
        }
        return fallback;
    }

    private static boolean isStandablePosition(ServerLevel level, BlockPos feet, int requiredHeadroom) {
        BlockPos below = feet.below();
        if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                || !level.getFluidState(below).isEmpty()) {
            return false;
        }
        for (int h = 0; h < requiredHeadroom; h++) {
            BlockPos check = feet.above(h);
            if (!level.getBlockState(check).getCollisionShape(level, check).isEmpty()
                    || !level.getFluidState(check).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isClearOfPlayers(ServerLevel level, BlockPos feet) {
        double sx = feet.getX() + 0.5;
        double sz = feet.getZ() + 0.5;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - sx;
            double dz = player.getZ() - sz;
            if (dx * dx + dz * dz < MIN_SPAWN_PLAYER_DIST_HORIZ_SQ) {
                return false;
            }
        }
        return true;
    }

    public static synchronized void clearRuntime() {
        ALIVE_BY_ZONE.clear();
        NEXT_SPAWN_TICK.clear();
        COLD_STARTED.clear();
    }
}
