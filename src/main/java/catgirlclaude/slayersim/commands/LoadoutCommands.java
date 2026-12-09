package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.LoadoutPreset;
import catgirlclaude.slayersim.data.LoadoutStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.menu.AccessoryBagGui;
import catgirlclaude.slayersim.ui.menu.BagsGui;
import catgirlclaude.slayersim.ui.menu.BoosterCookieGui;
import catgirlclaude.slayersim.ui.menu.EquipmentGui;
import catgirlclaude.slayersim.ui.menu.LoadoutGui;
import catgirlclaude.slayersim.ui.menu.MaddoxGui;
import catgirlclaude.slayersim.ui.menu.PetsGui;
import catgirlclaude.slayersim.ui.menu.SandboxCatalogGui;
import catgirlclaude.slayersim.ui.menu.SettingsGui;
import catgirlclaude.slayersim.ui.menu.SkillsGui;
import catgirlclaude.slayersim.ui.menu.SkyblockLevelingGui;
import catgirlclaude.slayersim.ui.menu.StatsTuningGui;
import catgirlclaude.slayersim.ui.menu.WardrobeGui;
import catgirlclaude.slayersim.ui.menu.WarpGui;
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

import java.util.List;

/**
 * SkyBlock menu shortcut commands ({@code /wardrobe}, {@code /eq}, {@code /maxwell},
 * {@code /tuning}) and {@code /loadout} preset management commands.
 */
public final class LoadoutCommands {

    private static final SuggestionProvider<CommandSourceStack> LOADOUT_NAMES = (ctx, builder) -> {
        if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
            return SharedSuggestionProvider.suggest(
                    ProfileManager.getProfile(player).getLoadoutStorage().names(),
                    builder
            );
        }
        return builder.buildFuture();
    };

    private LoadoutCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("wardrobe")
                .executes(ctx -> openWardrobe(ctx.getSource())));
        dispatcher.register(Commands.literal("wd")
                .executes(ctx -> openWardrobe(ctx.getSource())));

        dispatcher.register(Commands.literal("equipment")
                .executes(ctx -> openEquipment(ctx.getSource())));
        dispatcher.register(Commands.literal("eq")
                .executes(ctx -> openEquipment(ctx.getSource())));
        dispatcher.register(Commands.literal("stats")
                .executes(ctx -> openEquipment(ctx.getSource())));

        dispatcher.register(Commands.literal("maxwell")
                .executes(ctx -> openMaxwell(ctx.getSource())));
        dispatcher.register(Commands.literal("thaumaturgy")
                .executes(ctx -> openMaxwell(ctx.getSource())));
        dispatcher.register(Commands.literal("mp")
                .executes(ctx -> openMaxwell(ctx.getSource())));
        dispatcher.register(Commands.literal("accessorybag")
                .executes(ctx -> openAccessoryBag(ctx.getSource())));

        dispatcher.register(Commands.literal("tuning")
                .executes(ctx -> openTuning(ctx.getSource())));

        dispatcher.register(Commands.literal("pets")
                .executes(ctx -> openPets(ctx.getSource())));

        dispatcher.register(Commands.literal("skills")
                .executes(ctx -> openSkills(ctx.getSource())));

        for (String levelAlias : List.of("levels", "sblevel", "sblevels")) {
            dispatcher.register(Commands.literal(levelAlias)
                    .executes(ctx -> openSkyblockLeveling(ctx.getSource())));
        }
        for (String xpAlias : List.of("skyblockxp", "sbxp")) {
            dispatcher.register(Commands.literal(xpAlias)
                    .executes(ctx -> openSkyblockXpGuide(ctx.getSource())));
        }

        dispatcher.register(Commands.literal("bags")
                .executes(ctx -> openBags(ctx.getSource())));

        for (String cookieAlias : List.of("boostercookie", "cookie")) {
            dispatcher.register(Commands.literal(cookieAlias)
                    .executes(ctx -> {
                        BoosterCookieGui.open(ctx.getSource().getPlayerOrException(), false);
                        return 1;
                    }));
        }

        dispatcher.register(Commands.literal("fasttravel")
                .executes(ctx -> openFastTravel(ctx.getSource())));
        dispatcher.register(Commands.literal("ft")
                .executes(ctx -> openFastTravel(ctx.getSource())));

        dispatcher.register(Commands.literal("settings")
                .executes(ctx -> openSettings(ctx.getSource())));
        dispatcher.register(Commands.literal("viewsettings")
                .executes(ctx -> openSettings(ctx.getSource())));

        dispatcher.register(Commands.literal("maddox")
                .executes(ctx -> openMaddox(ctx.getSource())));
        dispatcher.register(Commands.literal("slayer")
                .executes(ctx -> openMaddox(ctx.getSource())));

        dispatcher.register(Commands.literal("catalog")
                .executes(ctx -> openCatalog(ctx.getSource())));
        dispatcher.register(Commands.literal("sandbox")
                .executes(ctx -> openCatalog(ctx.getSource())));

        dispatcher.register(Commands.literal("loadouts")
                .executes(ctx -> openLoadouts(ctx.getSource())));

        dispatcher.register(Commands.literal("loadout")
                .executes(ctx -> openLoadouts(ctx.getSource()))
                .then(Commands.literal("list")
                        .executes(ctx -> listLoadouts(ctx.getSource())))
                .then(Commands.literal("save")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> saveLoadout(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("load")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests(LOADOUT_NAMES)
                                .executes(ctx -> loadLoadout(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("delete")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests(LOADOUT_NAMES)
                                .executes(ctx -> deleteLoadout(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
        );
    }

    private static int openWardrobe(CommandSourceStack source) throws CommandSyntaxException {
        WardrobeGui.open(source.getPlayerOrException(), 0);
        return 1;
    }

    private static int openEquipment(CommandSourceStack source) throws CommandSyntaxException {
        EquipmentGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openMaxwell(CommandSourceStack source) throws CommandSyntaxException {
        AccessoryBagGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openAccessoryBag(CommandSourceStack source) throws CommandSyntaxException {
        AccessoryBagGui.openBag(source.getPlayerOrException(), 0);
        return 1;
    }

    private static int openTuning(CommandSourceStack source) throws CommandSyntaxException {
        StatsTuningGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openPets(CommandSourceStack source) throws CommandSyntaxException {
        PetsGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openSkills(CommandSourceStack source) throws CommandSyntaxException {
        SkillsGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openSkyblockLeveling(CommandSourceStack source) throws CommandSyntaxException {
        SkyblockLevelingGui.open(source.getPlayerOrException(), false);
        return 1;
    }

    private static int openSkyblockXpGuide(CommandSourceStack source) throws CommandSyntaxException {
        SkyblockLevelingGui.openWaysToLevelUp(source.getPlayerOrException());
        return 1;
    }

    private static int openBags(CommandSourceStack source) throws CommandSyntaxException {
        BagsGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openFastTravel(CommandSourceStack source) throws CommandSyntaxException {
        WarpGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openSettings(CommandSourceStack source) throws CommandSyntaxException {
        SettingsGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openMaddox(CommandSourceStack source) throws CommandSyntaxException {
        MaddoxGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openCatalog(CommandSourceStack source) throws CommandSyntaxException {
        SandboxCatalogGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int openLoadouts(CommandSourceStack source) throws CommandSyntaxException {
        LoadoutGui.open(source.getPlayerOrException());
        return 1;
    }

    private static int listLoadouts(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        LoadoutStorage storage = ProfileManager.getProfile(player).getLoadoutStorage();
        if (storage.size() == 0) {
            source.sendSuccess(() -> Component.literal("No loadouts saved yet. Use /loadout save <name>.").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("Saved loadouts: " + String.join(", ", storage.names())).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int saveLoadout(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        LoadoutPreset preset = LoadoutPreset.capture(name, player, profile);
        if (!profile.getLoadoutStorage().save(preset)) {
            source.sendFailure(Component.literal("Loadout storage is full (" + LoadoutStorage.MAX_LOADOUTS + " max)."));
            return 0;
        }
        profile.markDirty();
        source.sendSuccess(() -> Component.literal("Saved loadout '" + name + "'!").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int loadLoadout(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        LoadoutPreset preset = profile.getLoadoutStorage().get(name);
        if (preset == null) {
            source.sendFailure(Component.literal("Unknown loadout '" + name + "'."));
            return 0;
        }
        preset.apply(player, profile);
        source.sendSuccess(() -> Component.literal("Applied loadout '" + preset.name() + "'!").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int deleteLoadout(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (!profile.getLoadoutStorage().delete(name)) {
            source.sendFailure(Component.literal("Unknown loadout '" + name + "'."));
            return 0;
        }
        profile.markDirty();
        source.sendSuccess(() -> Component.literal("Deleted loadout '" + name + "'.").withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }
}
