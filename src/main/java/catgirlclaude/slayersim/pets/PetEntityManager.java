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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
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
 * Manages floating server-side pet skull + nametag {@link Display} entities and a clickable
 * {@link Interaction} hitbox following players smoothly without orbiting while idle.
 */
public final class PetEntityManager {

    public static final String PET_TAG = "slayersim_pet";
    private static final float HEAD_SCALE = 0.65f;
    private static final float NAMETAG_SCALE = 0.85f;
    private static final float HITBOX_SIZE = 0.75f;
    private static final double HITBOX_Y_OFFSET = -0.35;
    private static final double NAMETAG_Y_OFFSET = 0.52;
    private static final double IDLE_FOLLOW_RADIUS = 2.15;
    private static final double STOP_DISTANCE = 1.85;
    private static final double TELEPORT_HORIZ_DIST = 14.0;
    private static final double TELEPORT_VERT_DIST = 10.0;
    private static final int DISPLAY_INTERPOLATION_TICKS = 3;

    private static final class LivePetState {
        final UUID headEntityId;
        final UUID labelEntityId;
        final UUID hitboxEntityId;
        final ServerLevel worldLevel;
        final String petId;
        final String petTypeId;
        final String rarity;
        final int petLevel;
        final boolean showNametag;
        double curX;
        double curY;
        double curZ;
        float petYaw;

        private LivePetState(
                UUID headEntityId,
                UUID labelEntityId,
                UUID hitboxEntityId,
                ServerLevel worldLevel,
                String petId,
                String petTypeId,
                String rarity,
                int petLevel,
                boolean showNametag,
                double curX,
                double curY,
                double curZ,
                float petYaw
        ) {
            this.headEntityId = headEntityId;
            this.labelEntityId = labelEntityId;
            this.hitboxEntityId = hitboxEntityId;
            this.worldLevel = worldLevel;
            this.petId = petId;
            this.petTypeId = petTypeId;
            this.rarity = rarity;
            this.petLevel = petLevel;
            this.showNametag = showNametag;
            this.curX = curX;
            this.curY = curY;
            this.curZ = curZ;
            this.petYaw = petYaw;
        }
    }

    private static final Map<UUID, LivePetState> LIVE_DISPLAYS = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> INTERACTION_TO_OWNER = new ConcurrentHashMap<>();
    private static final Set<UUID> OWNED_DISPLAY_UUIDS = ConcurrentHashMap.newKeySet();

    private PetEntityManager() {
    }

    public static boolean isPetDisplay(Entity entity) {
        return entity != null && entity.entityTags().contains(PET_TAG);
    }

    public static UUID getPetOwner(Entity entity) {
        return entity == null ? null : INTERACTION_TO_OWNER.get(entity.getUUID());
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

        LivePetState existing = LIVE_DISPLAYS.get(player.getUUID());
        boolean needsRespawn = existing == null
                || existing.worldLevel != levelWorld
                || !existing.petId.equals(active.id())
                || !existing.petTypeId.equals(type.id())
                || !existing.rarity.equals(effectiveRarity.name())
                || existing.petLevel != level
                || existing.showNametag != showNametag;

        if (!needsRespawn) {
            Entity headEntity = levelWorld.getEntity(existing.headEntityId);
            Entity hitboxEntity = existing.hitboxEntityId == null ? null : levelWorld.getEntity(existing.hitboxEntityId);
            if (!(headEntity instanceof Display.ItemDisplay) || !headEntity.isAlive() || headEntity.isRemoved()
                    || !(hitboxEntity instanceof Interaction) || !hitboxEntity.isAlive() || hitboxEntity.isRemoved()) {
                needsRespawn = true;
            } else if (showNametag) {
                Entity labelEntity = existing.labelEntityId == null ? null : levelWorld.getEntity(existing.labelEntityId);
                if (!(labelEntity instanceof Display.TextDisplay) || !labelEntity.isAlive() || labelEntity.isRemoved()) {
                    needsRespawn = true;
                }
            }
        }

        if (needsRespawn) {
            double[] preserved = existing != null && existing.worldLevel == levelWorld
                    ? new double[]{existing.curX, existing.curY, existing.curZ, existing.petYaw}
                    : null;
            clearPlayer(player);
            existing = spawnFor(player, levelWorld, active, type, effectiveRarity, level, showNametag, preserved);
            if (existing == null) {
                return;
            }
        }

        updatePosition(player, existing, tick);
    }

    private static LivePetState spawnFor(
            ServerPlayer player,
            ServerLevel world,
            PetStorage.PetRecord active,
            PetType type,
            Rarity effectiveRarity,
            int level,
            boolean showNametag,
            double[] preservedPose
    ) {
        double x;
        double y;
        double z;
        float petYaw;
        if (preservedPose != null) {
            x = preservedPose[0];
            y = preservedPose[1];
            z = preservedPose[2];
            petYaw = (float) preservedPose[3];
        } else {
            double yawRad = Math.toRadians(player.getYRot());
            x = player.getX() + Math.sin(yawRad) * 1.6;
            y = player.getY() + 1.55;
            z = player.getZ() - Math.cos(yawRad) * 1.6;
            petYaw = player.getYRot();
        }

        Display.ItemDisplay head = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, world);
        head.setPos(x, y, z);
        head.setYRot(petYaw);
        head.setPosRotInterpolationDuration(DISPLAY_INTERPOLATION_TICKS);
        head.setBrightnessOverride(Brightness.FULL_BRIGHT);
        ItemStack headStack = MenuIcons.texturedHead(type.textureHashForLevel(level), "", ChatFormatting.WHITE, List.of());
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
            label.setPos(x, y + NAMETAG_Y_OFFSET, z);
            label.setPosRotInterpolationDuration(DISPLAY_INTERPOLATION_TICKS);
            label.setBillboardConstraints(Display.BillboardConstraints.CENTER);
            // Transparent background + shadow prevents occluding translucent blocks like stained glass behind the tag
            label.setBackgroundColor(0);
            label.setFlags(Display.TextDisplay.FLAG_SHADOW);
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

        Interaction hitbox = new Interaction(EntityTypes.INTERACTION, world);
        hitbox.setPos(x, y + HITBOX_Y_OFFSET, z);
        hitbox.setWidth(HITBOX_SIZE);
        hitbox.setHeight(HITBOX_SIZE);
        hitbox.setResponse(true);
        hitbox.addTag(PET_TAG);
        UUID hitboxId = hitbox.getUUID();
        OWNED_DISPLAY_UUIDS.add(hitboxId);
        INTERACTION_TO_OWNER.put(hitboxId, player.getUUID());
        if (!world.addFreshEntity(hitbox)) {
            OWNED_DISPLAY_UUIDS.remove(hitboxId);
            INTERACTION_TO_OWNER.remove(hitboxId);
            hitboxId = null;
        }

        LivePetState live = new LivePetState(
                headId, labelId, hitboxId, world, active.id(), type.id(), effectiveRarity.name(), level, showNametag,
                x, y, z, petYaw
        );
        LIVE_DISPLAYS.put(player.getUUID(), live);
        return live;
    }

    private static void updatePosition(ServerPlayer player, LivePetState live, long tick) {
        double dx = player.getX() - live.curX;
        double dz = player.getZ() - live.curZ;
        double horizDist = Math.hypot(dx, dz);
        double targetBaseY = player.getY() + 1.55;
        double vertDist = Math.abs(targetBaseY - live.curY);
        double bob = Math.sin(tick * 0.10) * 0.08;
        double targetY = targetBaseY + bob;

        if (horizDist > TELEPORT_HORIZ_DIST || vertDist > TELEPORT_VERT_DIST) {
            double yawRad = Math.toRadians(player.getYRot());
            live.curX = player.getX() + Math.sin(yawRad) * STOP_DISTANCE;
            live.curY = targetY;
            live.curZ = player.getZ() - Math.cos(yawRad) * STOP_DISTANCE;
            live.petYaw = player.getYRot();
        } else if (horizDist > IDLE_FOLLOW_RADIUS) {
            double targetX = player.getX() - (dx / horizDist) * STOP_DISTANCE;
            double targetZ = player.getZ() - (dz / horizDist) * STOP_DISTANCE;
            double factor = Math.clamp(0.14 + (horizDist - IDLE_FOLLOW_RADIUS) * 0.03, 0.14, 0.42);
            double stepX = (targetX - live.curX) * factor;
            double stepZ = (targetZ - live.curZ) * factor;
            live.curX += stepX;
            live.curZ += stepZ;
            live.curY += (targetY - live.curY) * 0.20;
            if (Math.hypot(stepX, stepZ) > 0.015) {
                float moveYaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(stepZ, stepX)) - 90.0f);
                live.petYaw = Mth.rotLerp(0.20f, live.petYaw, moveYaw);
            }
        } else {
            // Player is standing still / within deadzone: only hover gently, never orbit or rotate with player camera
            live.curY += (targetY - live.curY) * 0.18;
        }

        Entity head = live.worldLevel.getEntity(live.headEntityId);
        if (head != null && !head.isRemoved()) {
            head.setPos(live.curX, live.curY, live.curZ);
            head.setYRot(live.petYaw);
        }
        if (live.labelEntityId != null) {
            Entity label = live.worldLevel.getEntity(live.labelEntityId);
            if (label != null && !label.isRemoved()) {
                label.setPos(live.curX, live.curY + NAMETAG_Y_OFFSET, live.curZ);
            }
        }
        if (live.hitboxEntityId != null) {
            Entity hitbox = live.worldLevel.getEntity(live.hitboxEntityId);
            if (hitbox != null && !hitbox.isRemoved()) {
                hitbox.setPos(live.curX, live.curY + HITBOX_Y_OFFSET, live.curZ);
            }
        }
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
        LivePetState live = LIVE_DISPLAYS.remove(playerId);
        if (live != null) {
            discardEntity(live.worldLevel, live.headEntityId);
            if (live.labelEntityId != null) {
                discardEntity(live.worldLevel, live.labelEntityId);
            }
            if (live.hitboxEntityId != null) {
                INTERACTION_TO_OWNER.remove(live.hitboxEntityId);
                discardEntity(live.worldLevel, live.hitboxEntityId);
            }
        }
    }

    public static void clearAll(MinecraftServer server) {
        for (LivePetState live : LIVE_DISPLAYS.values()) {
            discardEntity(live.worldLevel, live.headEntityId);
            if (live.labelEntityId != null) {
                discardEntity(live.worldLevel, live.labelEntityId);
            }
            if (live.hitboxEntityId != null) {
                discardEntity(live.worldLevel, live.hitboxEntityId);
            }
        }
        LIVE_DISPLAYS.clear();
        INTERACTION_TO_OWNER.clear();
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
