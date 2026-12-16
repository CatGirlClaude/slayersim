package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.IslandRegistry;
import catgirlclaude.slayersim.world.WarpPoint;
import catgirlclaude.slayersim.world.WorldImportManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.storage.LevelData;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Handles SkyBlock-style player deaths: preserves inventory, restores vitals,
 * grants brief post-death invulnerability, clears mob aggro, teleports the player
 * back to the current world's spawn point, and notifies listeners.
 */
public final class PlayerDeathHandler {

    public static final long DEATH_INVULNERABILITY_TICKS = 60L;

    private static final Pattern FORMATTING_CODES = Pattern.compile("§.");
    private static final Pattern LEVEL_PREFIX = Pattern.compile("^\\[Lv(?:l)?\\d+]\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern HEALTH_SUFFIX = Pattern.compile("\\s+[\\d,.]+[kKmMbB]?/[\\d,.]+[kKmMbB]?[^\\s]*$");

    private static final List<Consumer<ServerPlayer>> LISTENERS = new CopyOnWriteArrayList<>();

    private PlayerDeathHandler() {
    }

    public static void registerListener(Consumer<ServerPlayer> listener) {
        LISTENERS.add(listener);
    }

    public static void handleDeath(ServerPlayer player, Entity killer) {
        ServerLevel level = (ServerLevel) player.level();
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        vitals.resetToFull(stats);
        vitals.grantInvulnerability(level.getServer().getTickCount(), DEATH_INVULNERABILITY_TICKS);

        player.clearFire();
        player.removeAllEffects();
        player.resetFallDistance();

        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean lostGodPotion = false;
        if (profile.hasGodPotionActive()) {
            if (profile.isSandboxMode()) {
                PlayerBuffManager.syncVanillaEffects(player, profile);
            } else {
                profile.setGodPotionRemainingTicks(0L);
                StatPipeline.invalidate(player.getUUID());
                lostGodPotion = true;
            }
        }

        IslandId island = IslandId.fromDimension(level.dimension());
        if (island != null) {
            WarpPoint spawn = IslandRegistry.getDefaultWarp(island);
            if (spawn.placeholder()) {
                WorldImportManager.ensureSafetyPlatform(
                        level,
                        BlockPos.containing(spawn.x(), spawn.y(), spawn.z()),
                        island
                );
            }
            player.teleportTo(level, spawn.x(), spawn.y(), spawn.z(), Set.of(), spawn.yaw(), spawn.pitch(), true);
        } else {
            LevelData.RespawnData respawn = level.getRespawnData();
            BlockPos pos = respawn.pos();
            player.teleportTo(
                    level,
                    pos.getX() + 0.5,
                    pos.getY() + 0.1,
                    pos.getZ() + 0.5,
                    Set.of(),
                    respawn.yaw(),
                    respawn.pitch(),
                    true
            );
        }

        clearMobAggro(level, player);
        if (killer instanceof Mob killerMob && killerMob.level() instanceof ServerLevel killerLevel && killerLevel != level) {
            clearMobAggroForMob(killerMob, killerLevel, player);
        }

        String killerName = resolveKillerName(killer);
        Component msg = killerName != null
                ? Component.literal(" " + SkyblockIcons.SKULL + " ")
                        .withStyle(ChatFormatting.RED)
                        .append(Component.literal("You were killed by ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(killerName).withStyle(ChatFormatting.RED))
                        .append(Component.literal(".").withStyle(ChatFormatting.GRAY))
                : Component.literal(" " + SkyblockIcons.SKULL + " ")
                        .withStyle(ChatFormatting.RED)
                        .append(Component.literal("You died.").withStyle(ChatFormatting.GRAY));

        player.sendSystemMessage(msg);
        if (lostGodPotion) {
            player.sendSystemMessage(Component.literal("Your God Potion effects were lost upon death!")
                    .withStyle(ChatFormatting.RED));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.8f);

        for (Consumer<ServerPlayer> listener : LISTENERS) {
            listener.accept(player);
        }
    }

    public static void clearMobAggro(ServerLevel level, ServerPlayer player) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob mob) {
                clearMobAggroForMob(mob, level, player);
            }
        }
    }

    private static void clearMobAggroForMob(Mob mob, ServerLevel level, ServerPlayer player) {
        UUID playerId = player.getUUID();
        boolean targetingPlayer = isSameEntity(mob.getTarget(), playerId);
        boolean hurtByMob = isSameEntity(mob.getLastHurtByMob(), playerId);
        boolean hurtByPlayer = isSameEntity(mob.getLastHurtByPlayer(), playerId);

        boolean neutralAngry = false;
        if (mob instanceof NeutralMob neutralMob) {
            EntityReference<LivingEntity> angerTarget = neutralMob.getPersistentAngerTarget();
            neutralAngry = (angerTarget != null && angerTarget.matches(player))
                    || neutralMob.isAngryAt(player, level);
        }

        Brain<?> brain = mob.getBrain();
        boolean brainAngry = hasMatchingMemory(brain, MemoryModuleType.ANGRY_AT, playerId::equals);
        boolean brainAttackTarget = hasMatchingMemory(brain, MemoryModuleType.ATTACK_TARGET, e -> isSameEntity(e, playerId));
        boolean brainHurtBy = hasMatchingMemory(brain, MemoryModuleType.HURT_BY_ENTITY, e -> isSameEntity(e, playerId));

        if (mob instanceof NeutralMob neutralMob && (neutralAngry || targetingPlayer || hurtByMob || hurtByPlayer)) {
            neutralMob.stopBeingAngry();
        }
        if (targetingPlayer || neutralAngry || brainAttackTarget) {
            mob.setTarget(null);
            mob.setAggressive(false);
            mob.getNavigation().stop();
        }
        if (hurtByMob) {
            mob.setLastHurtByMob(null);
        }
        if (hurtByPlayer) {
            mob.setLastHurtByPlayer((Player) null, 0);
        }
        if (brainAngry) {
            brain.eraseMemory(MemoryModuleType.ANGRY_AT);
        }
        if (brainAttackTarget) {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        if (brainHurtBy) {
            brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
            brain.eraseMemory(MemoryModuleType.HURT_BY);
        }
    }

    static <T> boolean hasMatchingMemory(Brain<?> brain, MemoryModuleType<T> module, Predicate<T> matcher) {
        if (brain == null || module == null || !brain.hasMemoryValue(module)) {
            return false;
        }
        return brain.getMemory(module).map(matcher::test).orElse(false);
    }

    private static boolean isSameEntity(Entity entity, UUID playerId) {
        return entity != null && playerId.equals(entity.getUUID());
    }

    public static String resolveKillerName(Entity killer) {
        if (killer == null) {
            return null;
        }
        Entity effective = (killer instanceof Projectile projectile && projectile.getOwner() != null)
                ? projectile.getOwner()
                : killer;

        MobHealthManager.SkyblockMobState state = MobHealthManager.getState(effective.getUUID());
        if (state != null && !state.getDisplayName().isBlank()) {
            return state.getDisplayName();
        }

        String cleaned = stripMobNameplate(effective.getName().getString());
        if (!cleaned.isBlank()) {
            return cleaned;
        }

        return effective.getType().getDescription().getString();
    }

    public static String stripMobNameplate(String rawName) {
        if (rawName == null) {
            return "";
        }
        String result = FORMATTING_CODES.matcher(rawName).replaceAll("").trim();
        result = LEVEL_PREFIX.matcher(result).replaceFirst("").trim();
        result = HEALTH_SUFFIX.matcher(result).replaceFirst("").trim();
        return result;
    }
}
