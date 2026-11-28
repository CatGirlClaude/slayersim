package catgirlclaude.slayersim.combat;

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
import net.minecraft.world.level.storage.LevelData;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Handles SkyBlock-style player deaths: preserves inventory, restores vitals,
 * teleports the player back to the current world's spawn point, and notifies
 * listeners (such as active Slayer quests).
 */
public final class PlayerDeathHandler {

    private static final List<Consumer<ServerPlayer>> LISTENERS = new CopyOnWriteArrayList<>();

    private PlayerDeathHandler() {
    }

    public static void registerListener(Consumer<ServerPlayer> listener) {
        LISTENERS.add(listener);
    }

    public static void handleDeath(ServerPlayer player, Entity killer) {
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        vitals.resetToFull(stats);

        player.clearFire();
        player.removeAllEffects();
        player.resetFallDistance();

        ServerLevel level = (ServerLevel) player.level();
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

        Component msg = killer != null
                ? Component.literal(" " + SkyblockIcons.SKULL + " ")
                        .withStyle(ChatFormatting.RED)
                        .append(Component.literal("You were killed by ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(killer.getName().getString()).withStyle(ChatFormatting.RED))
                        .append(Component.literal(".").withStyle(ChatFormatting.GRAY))
                : Component.literal(" " + SkyblockIcons.SKULL + " You died.")
                        .withStyle(ChatFormatting.RED);

        player.sendSystemMessage(msg);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 0.8f);

        for (Consumer<ServerPlayer> listener : LISTENERS) {
            listener.accept(player);
        }
    }
}
