package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.mixin.MannequinAccessor;
import catgirlclaude.slayersim.mixin.ResolvableProfileAccessor;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Either;
import com.mojang.math.Transformation;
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
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Lightweight server-side NPC manager backed by native MC 26.1 {@link Mannequin} entities.
 *
 * <p>NPCs are spawned dynamically in loaded island chunks with bundled local skin textures,
 * protected from damage, cleaned up if stale entities load from disk, rotated periodically
 * toward nearby players, and invoke registered callbacks on right-click or left-click.</p>
 */
public final class NpcManager {

    public static final String NPC_TAG = "slayersim_npc";
    public static final String NPC_NAMETAG_TAG = "slayersim_npc_nametag";
    public static final String NPC_ID_PREFIX = "slayersim_npc:";

    public static final double NAMETAG_VIEW_RANGE_BLOCKS = 32.0;
    public static final float NAMETAG_VIEW_RANGE = (float) (NAMETAG_VIEW_RANGE_BLOCKS / 64.0);
    public static final double NAMETAG_BASE_Y_OFFSET = 2.02;
    public static final float NAMETAG_LINE_STEP = 0.27f;
    public static final byte NAMETAG_FLAGS = Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND;
    public static final int NAMETAG_LINE_WIDTH = 400;

    public static final int LOOK_UPDATE_INTERVAL_TICKS = 5;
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
    private static final Map<String, List<UUID>> LIVE_NAMETAG_IDS = new ConcurrentHashMap<>();
    private static final Set<UUID> NAMETAG_ENTITY_UUIDS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_NPC_INTERACT_TICK = new ConcurrentHashMap<>();

    public record NpcRotation(float yaw, float pitch) {
    }

    public record LookTarget(double x, double y, double z, double eyeY) {
    }

    private NpcManager() {
    }

    public static synchronized void registerDefaults() {
        DEFINITIONS.clear();
        HubNpcCatalog.registerAll(NpcManager::register);
    }

    public static Consumer<ServerPlayer> placeholderInteraction(String displayName) {
        return player -> player.sendSystemMessage(
                Component.literal("[NPC] " + displayName).withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(": ").withStyle(ChatFormatting.WHITE))
                        .append(Component.literal("Coming soon!").withStyle(ChatFormatting.GRAY))
        );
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

    public static boolean isNpcNametag(Entity entity) {
        return entity != null && entity.entityTags().contains(NPC_NAMETAG_TAG);
    }

    public static float computeNametagLineOffset(int lineIndex) {
        return lineIndex * NAMETAG_LINE_STEP;
    }

    public static void onEntityLoad(Entity entity) {
        if (isNpc(entity) && !ENTITY_TO_NPC_ID.containsKey(entity.getUUID())) {
            entity.discard();
        } else if (isNpcNametag(entity) && !NAMETAG_ENTITY_UUIDS.contains(entity.getUUID())) {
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
                for (UUID uuid : NAMETAG_ENTITY_UUIDS) {
                    Entity entity = level.getEntity(uuid);
                    if (entity != null && !entity.isRemoved()) {
                        entity.discard();
                    }
                }
            }
        }
        LIVE_ENTITY_IDS.clear();
        ENTITY_TO_NPC_ID.clear();
        LIVE_NAMETAG_IDS.clear();
        NAMETAG_ENTITY_UUIDS.clear();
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
                ensureNametagsSpawned(level, npc);
                return;
            }
            ENTITY_TO_NPC_ID.remove(existingUuid);
            LIVE_ENTITY_IDS.remove(npc.id());
        }
        discardNametags(level, npc.id());

        Mannequin mannequin = new Mannequin(EntityTypes.MANNEQUIN, level);
        mannequin.snapTo(npc.x(), npc.y(), npc.z(), npc.yaw(), 0.0f);
        mannequin.setYHeadRot(npc.yaw());
        mannequin.setYBodyRot(npc.yaw());
        mannequin.setCustomName(null);
        mannequin.setCustomNameVisible(false);
        mannequin.setInvulnerable(true);
        mannequin.setSilent(true);
        mannequin.setNoGravity(true);

        MannequinAccessor accessor = (MannequinAccessor) mannequin;
        accessor.slayersim$setProfile(buildBundledProfile(npc));
        accessor.slayersim$setImmovable(true);
        accessor.slayersim$setHideDescription(true);

        mannequin.addTag(NPC_TAG);
        mannequin.addTag(NPC_ID_PREFIX + npc.id());

        // Register before addFreshEntity because ServerEntityEvents.ENTITY_LOAD can fire synchronously.
        UUID mannequinUuid = mannequin.getUUID();
        LIVE_ENTITY_IDS.put(npc.id(), mannequinUuid);
        ENTITY_TO_NPC_ID.put(mannequinUuid, npc.id());

        if (level.addFreshEntity(mannequin)) {
            spawnNametags(level, npc);
            SlayerSimLogger.verbose(SlayerSimLogger.Category.NPC,
                    "Spawned NPC '" + npc.id() + "' on " + npc.island().getId());
        } else {
            LIVE_ENTITY_IDS.remove(npc.id(), mannequinUuid);
            ENTITY_TO_NPC_ID.remove(mannequinUuid);
        }
    }

    private static void ensureNametagsSpawned(ServerLevel level, SkyblockNpc npc) {
        List<Component> lines = npc.nametagLinesBottomUp();
        List<UUID> existingIds = LIVE_NAMETAG_IDS.get(npc.id());
        if (existingIds != null && existingIds.size() == lines.size()) {
            boolean allAlive = true;
            for (UUID uuid : existingIds) {
                Entity entity = level.getEntity(uuid);
                if (!(entity instanceof Display.TextDisplay) || !entity.isAlive() || entity.isRemoved()) {
                    allAlive = false;
                    break;
                }
            }
            if (allAlive) {
                return;
            }
        }
        spawnNametags(level, npc);
    }

    private static void discardNametags(ServerLevel level, String npcId) {
        List<UUID> oldIds = LIVE_NAMETAG_IDS.remove(npcId);
        if (oldIds == null) {
            return;
        }
        for (UUID uuid : oldIds) {
            NAMETAG_ENTITY_UUIDS.remove(uuid);
            Entity entity = level.getEntity(uuid);
            if (entity != null && !entity.isRemoved()) {
                entity.discard();
            }
        }
    }

    private static void spawnNametags(ServerLevel level, SkyblockNpc npc) {
        discardNametags(level, npc.id());
        List<Component> lines = npc.nametagLinesBottomUp();
        List<UUID> spawnedIds = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            Display.TextDisplay display = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
            // Share identical world coordinates and viewRange across all lines so CLICK and Name
            // have identical distance and frustum culling behavior.
            display.setPos(npc.x(), npc.y() + NAMETAG_BASE_Y_OFFSET, npc.z());
            display.setText(lines.get(i));
            display.setBillboardConstraints(Display.BillboardConstraints.CENTER);
            display.setFlags(NAMETAG_FLAGS);
            display.setBrightnessOverride(Brightness.FULL_BRIGHT);
            display.setTextOpacity((byte) -1);
            display.setLineWidth(NAMETAG_LINE_WIDTH);
            display.setViewRange(NAMETAG_VIEW_RANGE);
            display.setTransformation(new Transformation(
                    new Vector3f(0.0f, computeNametagLineOffset(i), 0.0f),
                    null,
                    new Vector3f(1.0f, 1.0f, 1.0f),
                    null
            ));
            display.setInvulnerable(true);
            display.setSilent(true);
            display.setNoGravity(true);
            display.addTag(NPC_NAMETAG_TAG);
            display.addTag(NPC_ID_PREFIX + npc.id());

            UUID displayUuid = display.getUUID();
            NAMETAG_ENTITY_UUIDS.add(displayUuid);
            if (level.addFreshEntity(display)) {
                spawnedIds.add(displayUuid);
            } else {
                NAMETAG_ENTITY_UUIDS.remove(displayUuid);
            }
        }
        if (!spawnedIds.isEmpty()) {
            LIVE_NAMETAG_IDS.put(npc.id(), List.copyOf(spawnedIds));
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
