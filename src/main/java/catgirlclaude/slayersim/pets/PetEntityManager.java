package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import com.mojang.math.Transformation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages floating server-side pet skull + nametag {@link Display} entities following players.
 */
public final class PetEntityManager {

    public static final String PET_TAG = "slayersim_pet";
    private static final float HEAD_SCALE = 0.65f;
    private static final float NAMETAG_SCALE = 0.85f;

    private record LivePetDisplay(
            UUID headEntityId,
            UUID labelEntityId,
            ServerLevel worldLevel,
            String petId,
            String petTypeId,
            String rarity,
            int petLevel,
            boolean showNametag
    ) {
    }

    private static final Map<UUID, LivePetDisplay> LIVE_DISPLAYS = new ConcurrentHashMap<>();
    private static final Set<UUID> OWNED_DISPLAY_UUIDS = ConcurrentHashMap.newKeySet();

    private PetEntityManager() {
    }

    public static boolean isPetDisplay(Entity entity) {
        return entity != null && entity.entityTags().contains(PET_TAG);
    }

    public static void onEntityLoad(Entity entity) {
        if (isPetDisplay(entity) && !OWNED_DISPLAY_UUIDS.contains(entity.getUUID())) {
            entity.discard();
        }
    }

    public static void syncPlayer(ServerPlayer player) {
        if (player == null || player.level().getServer() == null) {
            return;
        }
        tickPlayer(player, player.level().getServer().getTickCount());
    }

    public static void tick(MinecraftServer server) {
        long tick = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tickPlayer(player, tick);
        }
    }

    private static void tickPlayer(ServerPlayer player, long tick) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();

        if (storage.getVisibilityMode() == PetStorage.PetVisibilityMode.HIDE_ALL) {
            clearPlayer(player);
            return;
        }

        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
            clearPlayer(player);
            return;
        }

        PetStorage.PetRecord active = activeOpt.get();
        PetType type = PetRegistry.get(active.petTypeId());
        if (type == null) {
            clearPlayer(player);
            return;
        }

        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(active.rarity())).orElse(type.lowestRarity());
        Rarity effectiveRarity = PetStatCalculator.computeEffectiveRarity(active);
        int level = PetLeveling.getLevelForXp(type, baseRarity, active.xp());
        boolean showNametag = storage.isShowNametags();
        ServerLevel levelWorld = player.level();

        LivePetDisplay existing = LIVE_DISPLAYS.get(player.getUUID());
        boolean needsRespawn = existing == null
                || existing.worldLevel() != levelWorld
                || !existing.petId().equals(active.id())
                || !existing.petTypeId().equals(type.id())
                || !existing.rarity().equals(effectiveRarity.name())
                || existing.petLevel() != level
                || existing.showNametag() != showNametag;

        if (!needsRespawn) {
            Entity headEntity = levelWorld.getEntity(existing.headEntityId());
            if (!(headEntity instanceof Display.ItemDisplay) || !headEntity.isAlive() || headEntity.isRemoved()) {
                needsRespawn = true;
            } else if (showNametag) {
                Entity labelEntity = existing.labelEntityId() == null ? null : levelWorld.getEntity(existing.labelEntityId());
                if (!(labelEntity instanceof Display.TextDisplay) || !labelEntity.isAlive() || labelEntity.isRemoved()) {
                    needsRespawn = true;
                }
            }
        }

        if (needsRespawn) {
            clearPlayer(player);
            existing = spawnFor(player, levelWorld, active, type, effectiveRarity, level, showNametag);
            if (existing == null) {
                return;
            }
        }

        updatePosition(player, existing, tick);
    }

    private static LivePetDisplay spawnFor(
            ServerPlayer player,
            ServerLevel world,
            PetStorage.PetRecord active,
            PetType type,
            Rarity effectiveRarity,
            int level,
            boolean showNametag
    ) {
        double[] pos = computeTargetPosition(player, world.getServer().getTickCount());

        Display.ItemDisplay head = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, world);
        head.setPos(pos[0], pos[1], pos[2]);
        head.setBrightnessOverride(Brightness.FULL_BRIGHT);
        ItemStack headStack = MenuIcons.texturedHead(type.textureHash(), "", ChatFormatting.WHITE, List.of());
        head.setItemStack(headStack);
        head.setItemTransform(ItemDisplayContext.HEAD);
        head.setTransformation(new Transformation(null, null, new Vector3f(HEAD_SCALE, HEAD_SCALE, HEAD_SCALE), null));
        head.setViewRange(0.75f);
        head.addTag(PET_TAG);

        UUID headId = head.getUUID();
        OWNED_DISPLAY_UUIDS.add(headId);
        if (!world.addFreshEntity(head)) {
            OWNED_DISPLAY_UUIDS.remove(headId);
            return null;
        }

        UUID labelId = null;
        if (showNametag) {
            Display.TextDisplay label = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, world);
            label.setPos(pos[0], pos[1] + 0.52, pos[2]);
            label.setBillboardConstraints(Display.BillboardConstraints.CENTER);
            label.setFlags(Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND);
            label.setBrightnessOverride(Brightness.FULL_BRIGHT);
            label.setTextOpacity((byte) -1);
            label.setTransformation(new Transformation(null, null, new Vector3f(NAMETAG_SCALE, NAMETAG_SCALE, NAMETAG_SCALE), null));
            label.setViewRange(0.5f);
            Component text = MenuIcons.line(
                    MenuIcons.text("[Lvl " + level + "] ", ChatFormatting.GRAY),
                    MenuIcons.text(player.getName().getString() + "'s ", ChatFormatting.GRAY),
                    MenuIcons.text(type.displayName(), effectiveRarity.getColor())
            );
            label.setText(text);
            label.addTag(PET_TAG);
            labelId = label.getUUID();
            OWNED_DISPLAY_UUIDS.add(labelId);
            if (!world.addFreshEntity(label)) {
                OWNED_DISPLAY_UUIDS.remove(labelId);
                labelId = null;
            }
        }

        LivePetDisplay live = new LivePetDisplay(
                headId, labelId, world, active.id(), type.id(), effectiveRarity.name(), level, showNametag
        );
        LIVE_DISPLAYS.put(player.getUUID(), live);
        return live;
    }

    private static void updatePosition(ServerPlayer player, LivePetDisplay live, long tick) {
        double[] target = computeTargetPosition(player, tick);
        Entity head = live.worldLevel().getEntity(live.headEntityId());
        if (head != null && !head.isRemoved()) {
            double nx = head.getX() + (target[0] - head.getX()) * 0.35;
            double ny = head.getY() + (target[1] - head.getY()) * 0.35;
            double nz = head.getZ() + (target[2] - head.getZ()) * 0.35;
            head.setPos(nx, ny, nz);
            head.setYRot(player.getYRot());
            if (live.labelEntityId() != null) {
                Entity label = live.worldLevel().getEntity(live.labelEntityId());
                if (label != null && !label.isRemoved()) {
                    label.setPos(nx, ny + 0.52, nz);
                }
            }
        }
    }

    private static double[] computeTargetPosition(ServerPlayer player, long tick) {
        double yawRad = Math.toRadians(player.getYRot());
        // Slightly behind and to the right of the player's shoulder
        double rightX = -Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);
        double backX = Math.sin(yawRad);
        double backZ = -Math.cos(yawRad);
        double bob = Math.sin(tick * 0.12) * 0.10;
        double x = player.getX() + rightX * 0.95 + backX * 0.65;
        double y = player.getY() + 1.55 + bob;
        double z = player.getZ() + rightZ * 0.95 + backZ * 0.65;
        return new double[]{x, y, z};
    }

    public static void clearPlayer(ServerPlayer player) {
        if (player != null) {
            clearPlayer(player.getUUID());
        }
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId == null) {
            return;
        }
        LivePetDisplay live = LIVE_DISPLAYS.remove(playerId);
        if (live != null) {
            discardEntity(live.worldLevel(), live.headEntityId());
            if (live.labelEntityId() != null) {
                discardEntity(live.worldLevel(), live.labelEntityId());
            }
        }
    }

    public static void clearAll(MinecraftServer server) {
        for (LivePetDisplay live : LIVE_DISPLAYS.values()) {
            discardEntity(live.worldLevel(), live.headEntityId());
            if (live.labelEntityId() != null) {
                discardEntity(live.worldLevel(), live.labelEntityId());
            }
        }
        LIVE_DISPLAYS.clear();
        OWNED_DISPLAY_UUIDS.clear();
    }

    private static void discardEntity(ServerLevel level, UUID entityId) {
        if (entityId == null) {
            return;
        }
        OWNED_DISPLAY_UUIDS.remove(entityId);
        if (level != null) {
            Entity entity = level.getEntity(entityId);
            if (entity != null && !entity.isRemoved()) {
                entity.discard();
            }
        }
    }
}
