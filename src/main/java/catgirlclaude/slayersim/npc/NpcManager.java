package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.mixin.MannequinAccessor;
import catgirlclaude.slayersim.mixin.ResolvableProfileAccessor;
import catgirlclaude.slayersim.ui.menu.AccessoryBagGui;
import catgirlclaude.slayersim.ui.menu.CentauriGui;
import catgirlclaude.slayersim.ui.menu.HexGui;
import catgirlclaude.slayersim.ui.menu.JaxShopGui;
import catgirlclaude.slayersim.ui.menu.MaddoxGui;
import catgirlclaude.slayersim.world.IslandId;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Either;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight server-side NPC manager backed by native MC 26.1 {@link Mannequin} entities.
 *
 * <p>NPCs are spawned dynamically in loaded island chunks with bundled local skin textures,
 * protected from damage, cleaned up if stale entities load from disk, rotated periodically
 * toward nearby players, and invoke registered callbacks on right-click or left-click.</p>
 */
public final class NpcManager {

    public static final String NPC_TAG = "slayersim_npc";
    public static final String NPC_ID_PREFIX = "slayersim_npc:";

    public static final int LOOK_UPDATE_INTERVAL_TICKS = 10;
    public static final double LOOK_RANGE_BLOCKS = 5.0;
    private static final double LOOK_RANGE_SQ = LOOK_RANGE_BLOCKS * LOOK_RANGE_BLOCKS;

    public static final Identifier SKIN_CENTAURI = Slayersim.id("entity/npc/centauri");
    public static final Identifier SKIN_HEX = Slayersim.id("entity/npc/hex");
    public static final Identifier SKIN_MAXWELL = Slayersim.id("entity/npc/maxwell");
    public static final Identifier SKIN_MADDOX = Slayersim.id("entity/npc/maddox");
    public static final Identifier SKIN_JAX = Slayersim.id("entity/npc/jax");

    private static final Map<String, SkyblockNpc> DEFINITIONS = new LinkedHashMap<>();
    private static final Map<String, UUID> LIVE_ENTITY_IDS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> ENTITY_TO_NPC_ID = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_NPC_INTERACT_TICK = new ConcurrentHashMap<>();

    public record NpcRotation(float yaw, float pitch) {
    }

    public record LookTarget(double x, double y, double z, double eyeY) {
    }

    private NpcManager() {
    }

    public static synchronized void registerDefaults() {
        DEFINITIONS.clear();
        register(new SkyblockNpc(
                "centauri",
                "Centauri",
                ChatFormatting.LIGHT_PURPLE,
                "CLICK (Sandbox)",
                SKIN_CENTAURI,
                PlayerModelType.WIDE,
                IslandId.HUB,
                -3.5, 77.0, -4.5,
                -35.0f,
                CentauriGui::open
        ));
        register(new SkyblockNpc(
                "hex",
                "The Hex",
                ChatFormatting.DARK_PURPLE,
                "CLICK (Upgrades)",
                SKIN_HEX,
                PlayerModelType.WIDE,
                IslandId.HUB,
                3.5, 77.0, -4.5,
                35.0f,
                HexGui::openEmpty
        ));
        register(new SkyblockNpc(
                "maxwell",
                "Maxwell",
                ChatFormatting.YELLOW,
                "CLICK (Thaumaturgy)",
                SKIN_MAXWELL,
                PlayerModelType.SLIM,
                IslandId.HUB,
                -5.5, 77.0, -2.5,
                -75.0f,
                AccessoryBagGui::open
        ));
        register(new SkyblockNpc(
                "maddox",
                "Maddox the Slayer",
                ChatFormatting.DARK_PURPLE,
                "CLICK (Slayers)",
                SKIN_MADDOX,
                PlayerModelType.WIDE,
                IslandId.HUB,
                5.5, 77.0, -2.5,
                75.0f,
                MaddoxGui::open
        ));
        register(new SkyblockNpc(
                "jax",
                "Jax",
                ChatFormatting.WHITE,
                "CLICK",
                SKIN_JAX,
                PlayerModelType.WIDE,
                IslandId.HUB,
                -40.5, 69.0, -92.5,
                40.0f,
                JaxShopGui::open
        ));
    }

    public static synchronized void register(SkyblockNpc npc) {
        DEFINITIONS.put(npc.id().toLowerCase(Locale.ROOT), npc);
    }

    public static synchronized SkyblockNpc get(String id) {
        if (id == null) {
            return null;
        }
        return DEFINITIONS.get(id.toLowerCase(Locale.ROOT));
    }

    public static synchronized Collection<SkyblockNpc> all() {
        return Collections.unmodifiableCollection(DEFINITIONS.values());
    }

    public static void registerEvents() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            return handleInteraction(sp, entity);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) {
                return InteractionResult.PASS;
            }
            return handleInteraction(sp, entity);
        });
    }

    private static InteractionResult handleInteraction(ServerPlayer player, Entity entity) {
        SkyblockNpc npc = resolveNpc(entity);
        if (npc == null) {
            return InteractionResult.PASS;
        }
        LAST_NPC_INTERACT_TICK.put(player.getUUID(), (long) player.level().getServer().getTickCount());
        player.level().playSound(
                null,
                entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.NEUTRAL,
                0.5f, 1.25f
        );
        SlayerSimLogger.verbose(SlayerSimLogger.Category.NPC,
                player.getName().getString() + " interacted with NPC '" + npc.id() + "'");
        npc.onInteract().accept(player);
        return InteractionResult.CONSUME;
    }

    public static boolean wasInteractedThisTick(ServerPlayer player) {
        if (player == null || player.level().getServer() == null) {
            return false;
        }
        Long tick = LAST_NPC_INTERACT_TICK.get(player.getUUID());
        return tick != null && tick == (long) player.level().getServer().getTickCount();
    }

    public static void clearPlayer(UUID playerId) {
        LAST_NPC_INTERACT_TICK.remove(playerId);
    }

    public static boolean isNpc(Entity entity) {
        return entity != null && entity.entityTags().contains(NPC_TAG);
    }

    public static void onEntityLoad(Entity entity) {
        if (isNpc(entity) && !ENTITY_TO_NPC_ID.containsKey(entity.getUUID())) {
            entity.discard();
        }
    }

    public static void tick(MinecraftServer server) {
        long tickCount = server.getTickCount();
        if (tickCount % 20L == 0L) {
            for (SkyblockNpc npc : all()) {
                ensureSpawned(server, npc);
            }
        }
        if (tickCount % LOOK_UPDATE_INTERVAL_TICKS == 0L) {
            updateRotations(server);
        }
    }

    public static void respawnAll(MinecraftServer server) {
        clearRuntime(server);
        for (SkyblockNpc npc : all()) {
            ensureSpawned(server, npc);
        }
    }

    public static void clearRuntime(MinecraftServer server) {
        if (server != null) {
            for (ServerLevel level : server.getAllLevels()) {
                for (UUID uuid : LIVE_ENTITY_IDS.values()) {
                    Entity entity = level.getEntity(uuid);
                    if (entity != null && !entity.isRemoved()) {
                        entity.discard();
                    }
                }
            }
        }
        LIVE_ENTITY_IDS.clear();
        ENTITY_TO_NPC_ID.clear();
        LAST_NPC_INTERACT_TICK.clear();
    }

    public static NpcRotation computeLookRotation(
            double fromX,
            double fromEyeY,
            double fromZ,
            double toX,
            double toEyeY,
            double toZ,
            float fallbackYaw
    ) {
        double dx = toX - fromX;
        double dy = toEyeY - fromEyeY;
        double dz = toZ - fromZ;
        double horizontalSq = dx * dx + dz * dz;
        if (horizontalSq < 1e-8) {
            float pitch = dy > 1e-4 ? -90.0f : (dy < -1e-4 ? 90.0f : 0.0f);
            return new NpcRotation(Mth.wrapDegrees(fallbackYaw), pitch);
        }
        float yaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = Mth.clamp((float) Math.toDegrees(-Math.atan2(dy, Math.sqrt(horizontalSq))), -90.0f, 90.0f);
        return new NpcRotation(yaw, pitch);
    }

    public static NpcRotation computeTargetRotation(
            double npcX,
            double npcY,
            double npcZ,
            double npcEyeY,
            float defaultYaw,
            Iterable<LookTarget> targets
    ) {
        LookTarget nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (LookTarget target : targets) {
            double dx = target.x() - npcX;
            double dy = target.y() - npcY;
            double dz = target.z() - npcZ;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq <= LOOK_RANGE_SQ && distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = target;
            }
        }
        if (nearest == null) {
            return new NpcRotation(defaultYaw, 0.0f);
        }
        return computeLookRotation(npcX, npcEyeY, npcZ, nearest.x(), nearest.eyeY(), nearest.z(), defaultYaw);
    }

    private static void updateRotations(MinecraftServer server) {
        for (SkyblockNpc npc : all()) {
            UUID entityUuid = LIVE_ENTITY_IDS.get(npc.id());
            if (entityUuid == null) {
                continue;
            }
            ServerLevel level = server.getLevel(npc.island().getDimensionKey());
            if (level == null) {
                continue;
            }
            Entity entity = level.getEntity(entityUuid);
            if (!(entity instanceof Mannequin mannequin) || !mannequin.isAlive() || mannequin.isRemoved()) {
                continue;
            }

            ServerPlayer nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || !player.isAlive()) {
                    continue;
                }
                double distSq = mannequin.distanceToSqr(player);
                if (distSq <= LOOK_RANGE_SQ && distSq < bestDistSq) {
                    bestDistSq = distSq;
                    nearest = player;
                }
            }

            NpcRotation target = nearest != null
                    ? computeLookRotation(
                    mannequin.getX(), mannequin.getEyeY(), mannequin.getZ(),
                    nearest.getX(), nearest.getEyeY(), nearest.getZ(),
                    npc.yaw())
                    : new NpcRotation(npc.yaw(), 0.0f);

            mannequin.setYRot(target.yaw());
            mannequin.setXRot(target.pitch());
            mannequin.setYHeadRot(target.yaw());
            mannequin.setYBodyRot(target.yaw());
        }
    }

    private static ResolvableProfile buildBundledProfile(SkyblockNpc npc) {
        UUID uuid = UUID.nameUUIDFromBytes(("slayersim:npc:" + npc.id()).getBytes(StandardCharsets.UTF_8));
        GameProfile profile = new GameProfile(uuid, "", PropertyMap.EMPTY);
        PlayerSkin.Patch skinPatch = PlayerSkin.Patch.create(
                Optional.of(new ClientAsset.ResourceTexture(npc.skinTextureAsset())),
                Optional.empty(),
                Optional.empty(),
                Optional.of(npc.modelType())
        );
        return ResolvableProfileAccessor.slayersim$create(Either.left(profile), skinPatch);
    }

    private static void ensureSpawned(MinecraftServer server, SkyblockNpc npc) {
        ServerLevel level = server.getLevel(npc.island().getDimensionKey());
        if (level == null || level.players().isEmpty()) {
            return;
        }
        BlockPos pos = BlockPos.containing(npc.x(), npc.y(), npc.z());
        if (!level.isLoaded(pos)) {
            return;
        }

        UUID existingUuid = LIVE_ENTITY_IDS.get(npc.id());
        if (existingUuid != null) {
            Entity existing = level.getEntity(existingUuid);
            if (existing != null && existing.isAlive() && !existing.isRemoved()) {
                return;
            }
            ENTITY_TO_NPC_ID.remove(existingUuid);
            LIVE_ENTITY_IDS.remove(npc.id());
        }

        Mannequin mannequin = new Mannequin(EntityType.MANNEQUIN, level);
        mannequin.snapTo(npc.x(), npc.y(), npc.z(), npc.yaw(), 0.0f);
        mannequin.setYHeadRot(npc.yaw());
        mannequin.setYBodyRot(npc.yaw());
        mannequin.setCustomName(Component.literal(npc.displayName()).withStyle(npc.nameColor(), ChatFormatting.BOLD));
        mannequin.setCustomNameVisible(true);
        mannequin.setInvulnerable(true);
        mannequin.setSilent(true);
        mannequin.setNoGravity(true);

        MannequinAccessor accessor = (MannequinAccessor) mannequin;
        accessor.slayersim$setProfile(buildBundledProfile(npc));
        accessor.slayersim$setImmovable(true);
        accessor.slayersim$setDescription(Component.literal(npc.subtitle()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        accessor.slayersim$setHideDescription(false);

        mannequin.addTag(NPC_TAG);
        mannequin.addTag(NPC_ID_PREFIX + npc.id());

        // Register before addFreshEntity because ServerEntityEvents.ENTITY_LOAD can fire synchronously.
        UUID mannequinUuid = mannequin.getUUID();
        LIVE_ENTITY_IDS.put(npc.id(), mannequinUuid);
        ENTITY_TO_NPC_ID.put(mannequinUuid, npc.id());

        if (level.addFreshEntity(mannequin)) {
            SlayerSimLogger.verbose(SlayerSimLogger.Category.NPC,
                    "Spawned NPC '" + npc.id() + "' on " + npc.island().getId());
        } else {
            LIVE_ENTITY_IDS.remove(npc.id(), mannequinUuid);
            ENTITY_TO_NPC_ID.remove(mannequinUuid);
        }
    }

    private static SkyblockNpc resolveNpc(Entity entity) {
        if (entity == null) {
            return null;
        }
        String mappedId = ENTITY_TO_NPC_ID.get(entity.getUUID());
        if (mappedId != null) {
            return get(mappedId);
        }
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(NPC_ID_PREFIX)) {
                return get(tag.substring(NPC_ID_PREFIX.length()));
            }
        }
        return null;
    }
}
