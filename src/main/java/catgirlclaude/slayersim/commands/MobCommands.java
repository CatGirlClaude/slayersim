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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Developer & sandbox commands for spawning SkyBlock mobs and inspecting spawner zones.
 */
public final class MobCommands {

    private static final SuggestionProvider<CommandSourceStack> MOB_TYPES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(SkyblockMobType.values()).map(SkyblockMobType::getId),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> SPAWNER_GROUPS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    MobSpawnerManager.getZones().stream().map(MobSpawnerZone::group).distinct(),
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
                        .executes(ctx -> listZoneSummary(ctx.getSource()))
                        .then(Commands.argument("group", StringArgumentType.word())
                                .suggests(SPAWNER_GROUPS)
                                .executes(ctx -> listZonesByGroup(
                                        ctx.getSource(), StringArgumentType.getString(ctx, "group")))))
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

    private static int listZoneSummary(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("--- SlayerSim Mob Spawner Groups ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

        Map<String, int[]> summaryByGroup = new LinkedHashMap<>();
        Map<String, String> islandByGroup = new LinkedHashMap<>();
        int totalZones = 0;
        int totalCap = 0;
        for (MobSpawnerZone zone : MobSpawnerManager.getZones()) {
            int[] counts = summaryByGroup.computeIfAbsent(zone.group(), k -> new int[2]);
            counts[0]++;
            counts[1] += zone.maxAlive();
            islandByGroup.putIfAbsent(zone.group(), zone.island().getDisplayName());
            totalZones++;
            totalCap += zone.maxAlive();
        }

        for (Map.Entry<String, int[]> entry : summaryByGroup.entrySet()) {
            String group = entry.getKey();
            int zoneCount = entry.getValue()[0];
            int cap = entry.getValue()[1];
            String islandName = islandByGroup.getOrDefault(group, "");
            source.sendSuccess(() -> Component.literal(String.format(
                    Locale.ROOT,
                    "%s / %s: %d zones, total cap %d",
                    islandName, group, zoneCount, cap
            )).withStyle(ChatFormatting.AQUA), false);
        }
        int finalTotalZones = totalZones;
        int finalTotalCap = totalCap;
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "Total: %d zones, %d mob cap. Use /mob zones <group> for details.",
                finalTotalZones, finalTotalCap
        )).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int listZonesByGroup(CommandSourceStack source, String group) {
        List<MobSpawnerZone> zones = MobSpawnerManager.getZonesByGroup(group);
        if (zones.isEmpty()) {
            source.sendFailure(Component.literal("Unknown spawner group: " + group));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("--- Spawner Group: " + group + " (" + zones.size() + ") ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (MobSpawnerZone zone : zones) {
            String mobDesc = zone.mobPool().size() == 1
                    ? zone.mobType().getDisplayName()
                    : zone.mobType().getDisplayName() + " (+" + (zone.mobPool().size() - 1) + ")";
            String tbd = zone.placeholder() ? " [TBD]" : "";
            source.sendSuccess(() -> Component.literal(String.format(
                    Locale.ROOT,
                    "%s -> %s @ (%.1f, %.1f, %.1f) ±%d/±%d Y=[%d..%d] max=%d every %dt%s",
                    zone.id(),
                    mobDesc,
                    zone.centerX(), zone.centerY(), zone.centerZ(),
                    zone.halfExtentX(), zone.halfExtentZ(),
                    zone.yMin(), zone.yMax(),
                    zone.maxAlive(),
                    zone.intervalTicks(),
                    tbd
            )).withStyle(zone.placeholder() ? ChatFormatting.YELLOW : ChatFormatting.AQUA), false);
        }
        return 1;
    }
}
