package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.PlayerProfiles;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.ProfileMode;
import catgirlclaude.slayersim.data.ProfileSwitchService;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.ProfileManagementGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Commands for viewing, creating, switching, and deleting SkyBlock profiles:
 * {@code /profiles} and {@code /profile [list|switch|create|delete]}.
 */
public final class ProfileCommands {

    private static final SuggestionProvider<CommandSourceStack> ALL_PROFILE_NAMES = (ctx, builder) -> {
        if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
            PlayerProfiles accounts = ProfileManager.getAccounts(player);
            return SharedSuggestionProvider.suggest(accounts.getUsedProfileNames(), builder);
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> INACTIVE_PROFILE_NAMES = (ctx, builder) -> {
        if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
            PlayerProfiles accounts = ProfileManager.getAccounts(player);
            int active = accounts.getActiveSlot();
            List<String> names = new ArrayList<>();
            for (int slot : accounts.getOccupiedSlots()) {
                if (slot != active) {
                    names.add(accounts.getProfileAt(slot).getProfileName());
                }
            }
            return SharedSuggestionProvider.suggest(names, builder);
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> MODE_SUGGESTIONS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(List.of("classic", "ironman"), builder);

    private ProfileCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("profiles")
                .executes(ctx -> {
                    ProfileManagementGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));

        dispatcher.register(Commands.literal("profile")
                .executes(ctx -> {
                    ProfileManagementGui.open(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("list")
                        .executes(ctx -> listProfiles(ctx.getSource())))
                .then(Commands.literal("switch")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests(ALL_PROFILE_NAMES)
                                .executes(ctx -> switchByName(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "name")
                                ))))
                .then(Commands.literal("create")
                        .executes(ctx -> createProfile(ctx.getSource(), "classic"))
                        .then(Commands.argument("mode", StringArgumentType.word())
                                .suggests(MODE_SUGGESTIONS)
                                .executes(ctx -> createProfile(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "mode")
                                ))))
                .then(Commands.literal("delete")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests(INACTIVE_PROFILE_NAMES)
                                .executes(ctx -> deleteByName(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "name")
                                ))))
        );
    }

    private static int listProfiles(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        int activeSlot = accounts.getActiveSlot();

        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "=== Your Profiles (%d/%d) ===",
                accounts.getProfileCount(),
                accounts.getMaxSlots()
        )).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        for (int slot : accounts.getOccupiedSlots()) {
            SkyblockProfile p = accounts.getProfileAt(slot);
            boolean active = slot == activeSlot;
            int sbLevel = SkyblockMenuGui.computeSkyblockLevel(p);
            String marker = active ? "* " : "  ";
            String status = active ? " [ACTIVE]" : "";
            player.sendSystemMessage(Component.literal(String.format(
                    Locale.ROOT,
                    "%s#%d %s (%s) — SkyBlock Lv %d — Purse: %s%s",
                    marker,
                    slot + 1,
                    p.getFormattedDisplayName(),
                    p.getProfileMode().getDisplayName(),
                    sbLevel,
                    ProfileManagementGui.formatPurse(p.getPurse()),
                    status
            )).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        return 1;
    }

    private static int switchByName(CommandSourceStack source, String rawName) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        int slot = accounts.findSlotByName(rawName);
        if (slot < 0) {
            player.sendSystemMessage(MenuIcons.plain("No profile found named '" + rawName + "'.", ChatFormatting.RED));
            return 0;
        }
        if (slot == accounts.getActiveSlot()) {
            player.sendSystemMessage(MenuIcons.plain("You are already playing on profile '"
                    + accounts.getProfileAt(slot).getProfileName() + "'!", ChatFormatting.RED));
            return 0;
        }
        return ProfileSwitchService.switchProfile(player, slot) ? 1 : 0;
    }

    private static int createProfile(CommandSourceStack source, String rawMode) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        int emptySlot = accounts.findFirstEmptySlot();
        if (emptySlot < 0) {
            player.sendSystemMessage(MenuIcons.plain(
                    "All " + accounts.getMaxSlots() + " profile slots are already in use!",
                    ChatFormatting.RED
            ));
            return 0;
        }
        String normalized = rawMode == null ? "classic" : rawMode.trim().toLowerCase(Locale.ROOT);
        if (!"classic".equals(normalized) && !"ironman".equals(normalized)) {
            player.sendSystemMessage(MenuIcons.plain(
                    "Unknown profile mode '" + rawMode + "'. Use 'classic' or 'ironman'.",
                    ChatFormatting.RED
            ));
            return 0;
        }
        ProfileMode mode = ProfileMode.fromId(normalized);
        ProfileSwitchService.createAndSwitchProfile(player, emptySlot, mode);
        return 1;
    }

    private static int deleteByName(CommandSourceStack source, String rawName) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProfiles accounts = ProfileManager.getAccounts(player);
        int slot = accounts.findSlotByName(rawName);
        if (slot < 0) {
            player.sendSystemMessage(MenuIcons.plain("No profile found named '" + rawName + "'.", ChatFormatting.RED));
            return 0;
        }
        if (slot == accounts.getActiveSlot()) {
            player.sendSystemMessage(MenuIcons.plain(
                    "You cannot delete your currently active profile! Switch to another profile first.",
                    ChatFormatting.RED
            ));
            return 0;
        }
        if (accounts.getProfileCount() <= 1) {
            player.sendSystemMessage(MenuIcons.plain("You cannot delete your only remaining profile!", ChatFormatting.RED));
            return 0;
        }
        ProfileManagementGui.openDeleteConfirmation(player, slot);
        return 1;
    }
}
