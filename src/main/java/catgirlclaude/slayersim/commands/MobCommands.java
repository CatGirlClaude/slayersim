package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.mobs.MobSpawnerManager;
import catgirlclaude.slayersim.mobs.MobSpawnerZone;
import catgirlclaude.slayersim.mobs.SkyblockMobType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * Developer & sandbox commands for spawning SkyBlock mobs and inspecting spawner zones.
 */
public final class MobCommands {

    private static final SuggestionProvider<CommandSourceStack> MOB_TYPES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(SkyblockMobType.values()).map(SkyblockMobType::getId),
                    builder
            );

    private MobCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mob")
                .then(Commands.literal("spawn")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests(MOB_TYPES)
                                .executes(ctx -> spawnMob(ctx.getSource(), StringArgumentType.getString(ctx, "type")))))
                .then(Commands.literal("zones")
                        .executes(ctx -> listZones(ctx.getSource())))
        );
    }

    private static int spawnMob(CommandSourceStack source, String typeId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockMobType type = SkyblockMobType.fromId(typeId);
        if (type == null) {
            source.sendFailure(Component.literal("Unknown SkyBlock mob type: " + typeId));
            return 0;
        }
        ServerLevel level = (ServerLevel) player.level();
        if (type.spawn(level, player.getX(), player.getY(), player.getZ()) == null) {
            source.sendFailure(Component.literal("Failed to spawn mob " + type.getDisplayName()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Spawned [Lv" + type.getLevel() + "] " + type.getDisplayName())
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int listZones(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("--- SlayerSim Mob Spawner Zones ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (MobSpawnerZone zone : MobSpawnerManager.getZones()) {
            String tbd = zone.placeholder() ? " [TBD]" : "";
            source.sendSuccess(() -> Component.literal(String.format(
                    "%s -> %s on %s (%.1f, %.1f, %.1f, max=%d)%s",
                    zone.id(),
                    zone.mobType().getDisplayName(),
                    zone.island().getDisplayName(),
                    zone.centerX(), zone.centerY(), zone.centerZ(),
                    zone.maxAlive(),
                    tbd
            )).withStyle(zone.placeholder() ? ChatFormatting.YELLOW : ChatFormatting.AQUA), false);
        }
        return 1;
    }
}
