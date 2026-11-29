package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.mixin.MannequinAccessor;
import catgirlclaude.slayersim.ui.menu.AccessoryBagGui;
import catgirlclaude.slayersim.ui.menu.CentauriGui;
import catgirlclaude.slayersim.ui.menu.HexGui;
import catgirlclaude.slayersim.ui.menu.JaxShopGui;
import catgirlclaude.slayersim.ui.menu.MaddoxGui;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.world.IslandId;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Mannequin;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight server-side NPC manager backed by native MC 26.1 {@link Mannequin} entities.
 *
 * <p>NPCs are spawned dynamically in loaded island chunks, protected from damage,
 * cleaned up if stale entities load from disk, and invoke registered callbacks on
 * right-click or left-click.</p>
 */
public final class NpcManager {

    public static final String NPC_TAG = "slayersim_npc";
    public static final String NPC_ID_PREFIX = "slayersim_npc:";

    public static final String SKIN_CENTAURI = "2f69ab2f4e7341ac262597083ca38ad01bfbbf8730fbfbdd10ca90aee337a2dd";
    public static final String SKIN_HEX = "ad265b004b410052ff15bc09ac8c48e8ef0ca9aa66f37b44644175667f14f606";
    public static final String SKIN_MAXWELL = "44cdf4a842c1dce3ad2cfae40366e539e9f4f057a39bdb777e3c19f2ea686e82";
    public static final String SKIN_MADDOX = "738c687dd8887c509d55865ebb62ab6087ef743e9425cd5dc6b4c7b93b747ff2";
    public static final String SKIN_JAX = "1db85032146106b19f0bed06caa03ab999f08079676804e6e0df2ff1d28e2cb1";

    private static final Map<String, SkyblockNpc> DEFINITIONS = new LinkedHashMap<>();
    private static final Map<String, UUID> LIVE_ENTITY_IDS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> ENTITY_TO_NPC_ID = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_NPC_INTERACT_TICK = new ConcurrentHashMap<>();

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
                IslandId.HUB,
                5.5, 77.0, -2.5,
                75.0f,
                MaddoxGui::open
        ));
        register(new SkyblockNpc(
                "jax",
                "Jax",
                ChatFormatting.GREEN,
                "CLICK (Arrow Shop)",
                SKIN_JAX,
                IslandId.HUB,
                3.5, 77.0, -7.0,
                55.0f,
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
        if (server.getTickCount() % 20L != 0L) {
            return;
        }
        for (SkyblockNpc npc : all()) {
            ensureSpawned(server, npc);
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
        accessor.slayersim$setProfile(MenuIcons.buildTexturedProfile(npc.skinTextureHash()));
        accessor.slayersim$setImmovable(true);
        accessor.slayersim$setDescription(Component.literal(npc.subtitle()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        accessor.slayersim$setHideDescription(false);

        mannequin.addTag(NPC_TAG);
        mannequin.addTag(NPC_ID_PREFIX + npc.id());

        if (level.addFreshEntity(mannequin)) {
            LIVE_ENTITY_IDS.put(npc.id(), mannequin.getUUID());
            ENTITY_TO_NPC_ID.put(mannequin.getUUID(), npc.id());
            SlayerSimLogger.verbose(SlayerSimLogger.Category.NPC,
                    "Spawned NPC '" + npc.id() + "' on " + npc.island().getId());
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
