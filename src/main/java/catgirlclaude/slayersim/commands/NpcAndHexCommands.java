package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.npc.NpcManager;
import catgirlclaude.slayersim.npc.SkyblockNpc;
import catgirlclaude.slayersim.ui.menu.CentauriGui;
import catgirlclaude.slayersim.ui.menu.HexGui;
import catgirlclaude.slayersim.ui.menu.JaxShopGui;
import catgirlclaude.slayersim.ui.menu.KatGui;
import catgirlclaude.slayersim.ui.menu.QuiverGui;
import catgirlclaude.slayersim.world.WarpManager;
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

import java.util.Locale;
import java.util.Set;

/**
 * Commands for {@code /centauri}, {@code /hex} ({@code /hex free}), and {@code /npc}.
 */
public final class NpcAndHexCommands {

    private static final SuggestionProvider<CommandSourceStack> NPC_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    NpcManager.all().stream().map(SkyblockNpc::id),
                    builder
            );

    private NpcAndHexCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("centauri")
                .executes(ctx -> {
                    CentauriGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));

        dispatcher.register(Commands.literal("jax")
                .executes(ctx -> {
                    JaxShopGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));

        dispatcher.register(Commands.literal("kat")
                .executes(ctx -> {
                    KatGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));

        dispatcher.register(Commands.literal("quiver")
                .executes(ctx -> {
                    QuiverGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));

        dispatcher.register(Commands.literal("hex")
                .executes(ctx -> {
                    HexGui.openEmpty(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("free")
                        .executes(ctx -> toggleFreeHex(ctx.getSource(), null))
                        .then(Commands.literal("on")
                                .executes(ctx -> toggleFreeHex(ctx.getSource(), Boolean.TRUE)))
                        .then(Commands.literal("off")
                                .executes(ctx -> toggleFreeHex(ctx.getSource(), Boolean.FALSE))))
        );

        dispatcher.register(Commands.literal("reforges")
                .executes(ctx -> {
                    HexGui.openStandaloneReforgeGuide(
                            ctx.getSource().getPlayerOrException(), ItemCategory.SWORD, false, 0);
                    return 1;
                }));

        dispatcher.register(Commands.literal("npc")
                .then(Commands.literal("list")
                        .executes(ctx -> listNpcs(ctx.getSource())))
                .then(Commands.literal("respawn")
                        .executes(ctx -> respawnNpcs(ctx.getSource())))
                .then(Commands.literal("tp")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(NPC_IDS)
                                .executes(ctx -> teleportToNpc(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
        );
    }

    private static int toggleFreeHex(CommandSourceStack source, Boolean forced) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean next = forced != null ? forced : !profile.isFreeHexMode();
        profile.setFreeHexMode(next);
        source.sendSuccess(() -> Component.literal("Free-Hex Mode: ")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(next ? "ON" : "OFF")
                        .withStyle(next ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED)), false);
        return 1;
    }

    private static int listNpcs(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("--- SlayerSim NPCs ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (SkyblockNpc npc : NpcManager.all()) {
            source.sendSuccess(() -> Component.literal(String.format(
                    Locale.ROOT,
                    "%s (%s) -> %s (%.1f, %.1f, %.1f)",
                    npc.id(),
                    npc.displayName(),
                    npc.island().getDisplayName(),
                    npc.x(), npc.y(), npc.z()
            )).withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }

    private static int respawnNpcs(CommandSourceStack source) {
        NpcManager.respawnAll(source.getServer());
        source.sendSuccess(() -> Component.literal("Respawned all SkyBlock NPCs in loaded islands.")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int teleportToNpc(CommandSourceStack source, String id) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockNpc npc = NpcManager.get(id);
        if (npc == null) {
            source.sendFailure(Component.literal("Unknown NPC ID: " + id));
            return 0;
        }
        ServerLevel targetLevel = source.getServer().getLevel(npc.island().getDimensionKey());
        if (targetLevel == null) {
            source.sendFailure(Component.literal("Island dimension for NPC '" + id + "' is not loaded."));
            return 0;
        }
        WarpManager.warp(player, switch (npc.island()) {
            case HUB -> "hub";
            case PRIVATE_ISLAND -> "is";
            case THE_END -> "end";
            case CRIMSON_ISLE -> "crimson";
        });
        player.teleportTo(targetLevel, npc.x(), npc.y(), npc.z(), Set.of(), npc.yaw(), 0.0f, true);
        source.sendSuccess(() -> Component.literal("Teleported to " + npc.displayName() + "!")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }
}
