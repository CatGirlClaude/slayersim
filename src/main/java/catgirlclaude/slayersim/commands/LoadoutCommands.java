package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.data.LoadoutPreset;
import catgirlclaude.slayersim.data.LoadoutStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SackStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.pets.PetEntityManager;
import catgirlclaude.slayersim.pets.PetItemRegistry;
import catgirlclaude.slayersim.pets.PetItemStackHelper;
import catgirlclaude.slayersim.pets.PetItemType;
import catgirlclaude.slayersim.pets.PetLeveling;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.menu.AccessoryBagGui;
import catgirlclaude.slayersim.ui.menu.ActiveEffectsGui;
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
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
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
import java.util.Optional;
import java.util.UUID;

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

    private static final SuggestionProvider<CommandSourceStack> PET_TYPE_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(PetRegistry.all().stream().map(PetType::id), builder);

    private static final SuggestionProvider<CommandSourceStack> PET_RARITIES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "SPECIAL", "VERY_SPECIAL"), builder);

    private static final SuggestionProvider<CommandSourceStack> PET_ITEM_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(PetItemRegistry.all().stream().map(PetItemType::id), builder);

    private static final SuggestionProvider<CommandSourceStack> ALL_ITEM_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(ItemRegistry.allIds(), builder);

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

        dispatcher.register(Commands.literal("pet")
                .executes(ctx -> openPets(ctx.getSource()))
                .then(Commands.literal("give")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests(PET_TYPE_IDS)
                                .executes(ctx -> givePet(ctx.getSource(), StringArgumentType.getString(ctx, "type"), null, -1))
                                .then(Commands.argument("rarity", StringArgumentType.word())
                                        .suggests(PET_RARITIES)
                                        .executes(ctx -> givePet(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                StringArgumentType.getString(ctx, "rarity"), -1))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 200))
                                                .executes(ctx -> givePet(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "type"),
                                                        StringArgumentType.getString(ctx, "rarity"),
                                                        IntegerArgumentType.getInteger(ctx, "level")))))))
                .then(Commands.literal("xp")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                .executes(ctx -> addActivePetXp(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("level")
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 200))
                                .executes(ctx -> setActivePetLevel(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "level")))))
                .then(Commands.literal("item")
                        .then(Commands.argument("petItemId", StringArgumentType.word())
                                .suggests(PET_ITEM_IDS)
                                .executes(ctx -> equipPetItem(ctx.getSource(), StringArgumentType.getString(ctx, "petItemId")))))
                .then(Commands.literal("clear")
                        .executes(ctx -> clearPets(ctx.getSource())))
        );

        dispatcher.register(Commands.literal("sack")
                .then(Commands.literal("add")
                        .then(Commands.argument("itemId", StringArgumentType.word())
                                .suggests(ALL_ITEM_IDS)
                                .then(Commands.argument("count", LongArgumentType.longArg(1L))
                                        .executes(ctx -> sackAdd(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "itemId"),
                                                LongArgumentType.getLong(ctx, "count"))))))
                .then(Commands.literal("list")
                        .executes(ctx -> sackList(ctx.getSource())))
                .then(Commands.literal("clear")
                        .executes(ctx -> sackClear(ctx.getSource())))
        );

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

        for (String effectsAlias : List.of("effects", "potions")) {
            dispatcher.register(Commands.literal(effectsAlias)
                    .executes(ctx -> {
                        ActiveEffectsGui.open(ctx.getSource().getPlayerOrException(), 0, false);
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

    private static int givePet(CommandSourceStack source, String typeRaw, String rarityRaw, int requestedLevel) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PetType type = PetRegistry.get(typeRaw);
        if (type == null) {
            source.sendFailure(Component.literal("Unknown pet type '" + typeRaw + "'."));
            return 0;
        }
        Rarity rarity = rarityRaw == null ? type.highestRarity() : Rarity.fromName(rarityRaw);
        if (rarity == null || !type.supportsRarity(rarity)) {
            source.sendFailure(Component.literal("Invalid rarity '" + rarityRaw + "' for " + type.displayName() + "."));
            return 0;
        }
        int level = requestedLevel < 1 ? 1 : Math.clamp(requestedLevel, 1, type.maxLevel());
        double xp = PetLeveling.getTotalXpForLevel(type, rarity, level);
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        PetStorage.PetRecord rec = new PetStorage.PetRecord(
                UUID.randomUUID().toString(), type.id(), rarity.name(), xp, Optional.empty()
        );
        if (!storage.addPet(rec)) {
            if (!InventoryHelper.tryGive(player, PetItemStackHelper.toItemStack(rec, profile))) {
                return 0;
            }
            source.sendSuccess(() -> Component.literal("Pets menu full; gave [Lvl " + level + "] "
                    + type.displayName() + " as an item!").withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }
        profile.markDirty();
        source.sendSuccess(() -> Component.literal("Added [Lvl " + level + "] " + type.displayName()
                + " (" + rarity.getDisplayName() + ") to your Pets menu!").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int addActivePetXp(CommandSourceStack source, double amount) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
            source.sendFailure(Component.literal("No active pet summoned!"));
            return 0;
        }
        PetStorage.PetRecord active = activeOpt.get();
        PetType type = PetRegistry.getOrDefault(active.petTypeId());
        Rarity rarity = Optional.ofNullable(Rarity.fromName(active.rarity())).orElse(type.lowestRarity());
        PetStorage.PetRecord updated = active.withXp(active.xp() + amount);
        storage.addOrReplacePet(updated);
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());
        PetEntityManager.syncPlayer(player);
        int newLvl = PetLeveling.getLevelForXp(type, rarity, updated.xp());
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "Added %,.0f XP to %s (now [Lvl %d])!", amount, type.displayName(), newLvl))
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int setActivePetLevel(CommandSourceStack source, int requestedLevel) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
            source.sendFailure(Component.literal("No active pet summoned!"));
            return 0;
        }
        PetStorage.PetRecord active = activeOpt.get();
        PetType type = PetRegistry.getOrDefault(active.petTypeId());
        Rarity rarity = Optional.ofNullable(Rarity.fromName(active.rarity())).orElse(type.lowestRarity());
        int level = Math.clamp(requestedLevel, 1, type.maxLevel());
        double xp = PetLeveling.getTotalXpForLevel(type, rarity, level);
        storage.addOrReplacePet(active.withXp(xp));
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());
        PetEntityManager.syncPlayer(player);
        source.sendSuccess(() -> Component.literal("Set " + type.displayName() + " to [Lvl " + level + "]!")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int equipPetItem(CommandSourceStack source, String petItemId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PetItemType petItem = PetItemRegistry.get(petItemId);
        if (petItem == null) {
            source.sendFailure(Component.literal("Unknown Pet Item '" + petItemId + "'."));
            return 0;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
            source.sendFailure(Component.literal("No active pet summoned!"));
            return 0;
        }
        PetStorage.PetRecord active = activeOpt.get();
        storage.addOrReplacePet(active.withHeldItem(Optional.of(petItem.id())));
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());
        PetEntityManager.syncPlayer(player);
        source.sendSuccess(() -> Component.literal("Equipped " + petItem.displayName() + " on "
                + PetRegistry.getOrDefault(active.petTypeId()).displayName() + "!").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int clearPets(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        PetStorage storage = profile.getPetStorage();
        storage.setActivePetId(null);
        for (PetStorage.PetRecord rec : List.copyOf(storage.getOwnedPets())) {
            storage.removePet(rec.id());
        }
        storage.clearKatUpgrade();
        profile.markDirty();
        StatPipeline.invalidate(player.getUUID());
        PetEntityManager.clearPlayer(player);
        source.sendSuccess(() -> Component.literal("Cleared all pets and Kat upgrades.").withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int sackAdd(CommandSourceStack source, String itemId, long count) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String norm = SackStorage.normalizeId(itemId);
        if (norm == null || ItemRegistry.get(norm) == null) {
            source.sendFailure(Component.literal("Unknown SkyBlock item '" + itemId + "'."));
            return 0;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        long total = profile.getSackStorage().add(norm, count);
        profile.markDirty();
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "Added %,d x %s to Sacks (now %,d).", count, norm, total)).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int sackList(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SackStorage sacks = ProfileManager.getProfile(player).getSackStorage();
        if (sacks.isEmpty()) {
            source.sendSuccess(() -> Component.literal("Your Sacks are empty.").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("Stored Sack Materials:").withStyle(ChatFormatting.GOLD), false);
        sacks.getAllCounts().forEach((id, qty) ->
                source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, " - %s: %,d", id, qty))
                        .withStyle(ChatFormatting.YELLOW), false));
        return 1;
    }

    private static int sackClear(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.getSackStorage().clear();
        profile.markDirty();
        source.sendSuccess(() -> Component.literal("Cleared all stored Sack materials.").withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }
}
