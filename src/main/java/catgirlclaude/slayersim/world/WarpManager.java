package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.stats.StatPipeline;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Handles cross-dimension island teleportation ({@code /warp <location>} and direct aliases)
 * and fires island-change callbacks.
 */
public final class WarpManager {

    private static final List<BiConsumer<ServerPlayer, IslandId>> ISLAND_CHANGE_LISTENERS = new CopyOnWriteArrayList<>();

    private static final SuggestionProvider<CommandSourceStack> WARP_SUGGESTIONS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(IslandRegistry.getAllWarpNamesAndAliases(), builder);

    private WarpManager() {
    }

    public static void registerIslandChangeListener(BiConsumer<ServerPlayer, IslandId> listener) {
        ISLAND_CHANGE_LISTENERS.add(listener);
    }

    public static boolean warp(ServerPlayer player, String warpNameOrAlias) {
        if (player == null || player.hasDisconnected() || player.isRemoved()) {
            return false;
        }
        if (!SkyblockWorldScope.isActive()) {
            player.sendSystemMessage(Component.literal("SkyBlock warps are disabled on vanilla worlds. Use 'Play SkyBlock' from the title screen or run /slayersim enableworld and rejoin.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        WarpPoint warp = IslandRegistry.getWarp(warpNameOrAlias);
        if (warp == null) {
            player.sendSystemMessage(Component.literal("Unknown warp '" + warpNameOrAlias + "'. Use /warps to list destinations.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        MinecraftServer server = player.level().getServer();
        ServerLevel targetLevel = server.getLevel(warp.island().getDimensionKey());
        if (targetLevel == null) {
            player.sendSystemMessage(Component.literal("Island dimension '" + warp.island().getId() + "' is not loaded.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        List<String> trackedLevels = new ArrayList<>();
        for (ServerLevel lvl : server.getAllLevels()) {
            if (lvl.players().contains(player)) {
                trackedLevels.add(lvl.dimension().identifier().toString());
            }
        }
        if (trackedLevels.size() > 1) {
            Slayersim.LOGGER.error(
                    "Player {} (entityId={}) is registered in multiple ServerLevels simultaneously: {}",
                    player.getName().getString(), player.getId(), trackedLevels
            );
        }

        String sourceDim = player.level().dimension().identifier().toString();
        String targetDim = targetLevel.dimension().identifier().toString();
        SlayerSimLogger.info(SlayerSimLogger.Category.WARP, String.format(
                Locale.ROOT,
                "Warping %s (entityId=%d) from %s (%.1f, %.1f, %.1f) to '%s' -> %s (%.1f, %.1f, %.1f)",
                player.getName().getString(), player.getId(),
                sourceDim, player.getX(), player.getY(), player.getZ(),
                warp.id(), targetDim, warp.x(), warp.y(), warp.z()
        ));

        IslandId previousIsland = IslandId.fromDimension(player.level().dimension());
        boolean changedIsland = previousIsland != warp.island();

        try {
            if (warp.placeholder()) {
                WorldImportManager.ensureSafetyPlatform(
                        targetLevel,
                        BlockPos.containing(warp.x(), warp.y(), warp.z()),
                        warp.island()
                );
            }

            player.teleportTo(
                    targetLevel,
                    warp.x(),
                    warp.y(),
                    warp.z(),
                    Set.of(),
                    warp.yaw(),
                    warp.pitch(),
                    true
            );
            player.resetFallDistance();
            targetLevel.playSound(
                    null,
                    warp.x(), warp.y(), warp.z(),
                    SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS,
                    0.7f, 1.1f
            );

            if (warp.placeholder()) {
                player.sendSystemMessage(Component.literal("Warped to " + warp.displayName() + " ")
                        .withStyle(ChatFormatting.GREEN)
                        .append(Component.literal("[Placeholder - TBD]").withStyle(ChatFormatting.GRAY)));
            } else {
                player.sendSystemMessage(Component.literal("Warped to " + warp.displayName() + "!")
                        .withStyle(ChatFormatting.GREEN));
            }

            StatPipeline.invalidate(player.getUUID());
            SlayerSimLogger.info(SlayerSimLogger.Category.WARP,
                    player.getName().getString() + " warped to '" + warp.id() + "' (" + warp.island().getId() + ")");
            if (changedIsland) {
                for (BiConsumer<ServerPlayer, IslandId> listener : ISLAND_CHANGE_LISTENERS) {
                    listener.accept(player, warp.island());
                }
            }
            return true;
        } catch (Throwable t) {
            Slayersim.LOGGER.error(
                    "Warp failed for {} from {} to {} (warp='{}')",
                    player.getName().getString(), sourceDim, targetDim, warp.id(), t
            );
            player.sendSystemMessage(Component.literal("Warp failed: " + t.getClass().getSimpleName() + " (see latest.log).")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("warp")
                .then(Commands.literal("set")
                        .then(Commands.argument("location", StringArgumentType.word())
                                .suggests(WARP_SUGGESTIONS)
                                .executes(ctx -> setWarpHere(ctx.getSource(), StringArgumentType.getString(ctx, "location")))))
                .then(Commands.argument("location", StringArgumentType.word())
                        .suggests(WARP_SUGGESTIONS)
                        .executes(ctx -> executeWarp(ctx.getSource(), StringArgumentType.getString(ctx, "location"))))
        );

        dispatcher.register(Commands.literal("warps")
                .executes(ctx -> listWarps(ctx.getSource()))
        );

        // Register prefixless direct aliases (/hub, /end, /sepulture, /crimson, /smoldering, etc.)
        for (String alias : IslandRegistry.getAllWarpNamesAndAliases()) {
            dispatcher.register(Commands.literal(alias)
                    .executes(ctx -> executeWarp(ctx.getSource(), alias)));
        }
    }

    private static int executeWarp(CommandSourceStack source, String location) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return warp(player, location) ? 1 : 0;
    }

    private static int setWarpHere(CommandSourceStack source, String location) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        WarpPoint existing = IslandRegistry.getWarp(location);
        if (existing == null) {
            source.sendFailure(Component.literal("Unknown warp ID/alias: " + location));
            return 0;
        }
        IslandId currentIsland = IslandId.fromDimension(player.level().dimension());
        if (currentIsland == null) {
            source.sendFailure(Component.literal("You must be on a SlayerSim island dimension to set a warp."));
            return 0;
        }
        WarpPoint updated = existing.withPosition(
                currentIsland,
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot(),
                false
        );
        IslandRegistry.updateWarp(updated);
        try {
            IslandRegistry.saveOverrides(WorldImportManager.getWarpsConfigFile());
        } catch (IOException e) {
            Slayersim.LOGGER.error("Failed saving warps.json", e);
        }
        source.sendSuccess(() -> Component.literal("Updated warp '" + updated.id() + "' on " + currentIsland.getDisplayName())
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int listWarps(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("--- SlayerSim Warps ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (WarpPoint warp : IslandRegistry.getAllWarps()) {
            String tbd = warp.placeholder() ? " [TBD]" : "";
            source.sendSuccess(() -> Component.literal(String.format(
                    "/%s (%s) -> %s (%.1f, %.1f, %.1f)%s",
                    warp.id(),
                    String.join(", ", warp.aliases()),
                    warp.island().getDisplayName(),
                    warp.x(), warp.y(), warp.z(),
                    tbd
            )).withStyle(warp.placeholder() ? ChatFormatting.YELLOW : ChatFormatting.AQUA), false);
        }
        return 1;
    }
}
