package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.SlayerStorage;
import catgirlclaude.slayersim.slayer.SlayerQuestManager;
import catgirlclaude.slayersim.slayer.SlayerRewards;
import catgirlclaude.slayersim.slayer.SlayerTierDef;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.ui.menu.MaddoxGui;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * Player &amp; sandbox commands for managing Slayer quests, spawning bosses directly,
 * claiming/cancelling quests, and toggling Auto-Slayer.
 */
public final class SlayerCommands {

    private static final SuggestionProvider<CommandSourceStack> ACTIVE_SLAYER_TYPES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(List.of("enderman", "blaze"), builder);

    private SlayerCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("slayer")
                .executes(ctx -> openMenu(ctx.getSource()))
                .then(Commands.literal("start")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests(ACTIVE_SLAYER_TYPES)
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                        .executes(ctx -> startQuest(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                IntegerArgumentType.getInteger(ctx, "tier")
                                        )))))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests(ACTIVE_SLAYER_TYPES)
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                        .executes(ctx -> spawnBoss(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                IntegerArgumentType.getInteger(ctx, "tier")
                                        )))))
                .then(Commands.literal("claim")
                        .executes(ctx -> claimQuest(ctx.getSource())))
                .then(Commands.literal("cancel")
                        .executes(ctx -> cancelQuest(ctx.getSource())))
                .then(Commands.literal("status")
                        .executes(ctx -> showStatus(ctx.getSource())))
                .then(Commands.literal("autoslayer")
                        .executes(ctx -> toggleAutoSlayer(ctx.getSource())))
        );
    }

    private static int openMenu(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MaddoxGui.open(player);
        return 1;
    }

    private static int startQuest(CommandSourceStack source, String typeRaw, int tier) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SlayerType type = parseSupportedType(source, typeRaw);
        if (type == null) {
            return 0;
        }
        return SlayerQuestManager.startQuest(player, type, tier) ? 1 : 0;
    }

    private static int spawnBoss(CommandSourceStack source, String typeRaw, int tier) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SlayerType type = parseSupportedType(source, typeRaw);
        if (type == null) {
            return 0;
        }
        return SlayerQuestManager.spawnBossDirect(player, type, tier) ? 1 : 0;
    }

    private static int claimQuest(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return SlayerQuestManager.claimQuest(player) ? 1 : 0;
    }

    private static int cancelQuest(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return SlayerQuestManager.cancelQuest(player) ? 1 : 0;
    }

    private static int showStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();

        player.sendSystemMessage(Component.literal("--- Slayer Status ---")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        for (SlayerType type : List.of(SlayerType.ENDERMAN, SlayerType.BLAZE)) {
            int lvl = profile.getSlayerLevel(type);
            long xp = profile.getSlayerXp(type);
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT,
                    "%s: LVL %d (%,d XP) | Highest Tier: %d",
                    type.getDisplayName(), lvl, xp, storage.getHighestSlainTier(type)
            )).withStyle(ChatFormatting.GRAY));
        }

        SlayerStorage.ActiveQuest quest = storage.getActiveQuest();
        if (quest == null) {
            player.sendSystemMessage(MenuIcons.plain("Active Quest: None", ChatFormatting.YELLOW));
        } else {
            SlayerTierDef tierDef = SlayerTierDef.get(quest.type(), quest.tier());
            String title = tierDef != null ? tierDef.bossTitle() : quest.type().getBossName();
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT,
                    "Active Quest: %s [%s] (%,.0f/%,.0f Combat XP)",
                    title, quest.phase().name(), quest.combatXpProgress(),
                    tierDef != null ? tierDef.combatXpRequired() : 0.0
            )).withStyle(ChatFormatting.AQUA));
        }
        player.sendSystemMessage(MenuIcons.kv(
                "Auto-Slayer",
                storage.isAutoSlayerEnabled() ? "Enabled" : "Disabled",
                storage.isAutoSlayerEnabled() ? ChatFormatting.GREEN : ChatFormatting.RED
        ));
        return 1;
    }

    private static int toggleAutoSlayer(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (!SlayerRewards.isAutoSlayerUnlocked(profile)) {
            player.sendSystemMessage(MenuIcons.plain(
                    "Auto-Slayer requires Zombie, Spider, and Wolf Slayer LVL 6 (or Sandbox Mode).",
                    ChatFormatting.RED));
            return 0;
        }
        SlayerStorage storage = profile.getSlayerStorage();
        boolean next = !storage.isAutoSlayerEnabled();
        storage.setAutoSlayerEnabled(next);
        profile.markDirty();
        player.sendSystemMessage(MenuIcons.line(
                MenuIcons.text("Auto-Slayer: ", ChatFormatting.GRAY),
                MenuIcons.text(next ? "ENABLED" : "DISABLED", next ? ChatFormatting.GREEN : ChatFormatting.RED)
        ));
        return 1;
    }

    private static SlayerType parseSupportedType(CommandSourceStack source, String raw) {
        SlayerType type = SlayerType.fromId(raw);
        if (type != SlayerType.ENDERMAN && type != SlayerType.BLAZE) {
            source.sendFailure(Component.literal("Supported Slayer types: enderman, blaze"));
            return null;
        }
        return type;
    }
}
