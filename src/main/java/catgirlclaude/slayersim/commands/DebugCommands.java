package catgirlclaude.slayersim.commands;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionManager;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.combat.CombatXpManager;
import com.mojang.brigadier.arguments.LongArgumentType;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.SkyblockLevelNotifier;
import catgirlclaude.slayersim.stats.SkyblockLevelRewards;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.world.SkyblockWorldScope;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Developer and sandbox commands for inspecting stats, toggling combat verbosity,
 * configuring console logging, opting worlds into SkyBlock mode, and setting Combat levels.
 */
public final class DebugCommands {

    private static final SuggestionProvider<CommandSourceStack> LOG_VERBOSITY = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(SlayerSimLogger.Verbosity.values()).map(v -> v.name().toLowerCase(Locale.ROOT)),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> LOG_CATEGORIES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(SlayerSimLogger.Category.values()).map(c -> c.name().toLowerCase(Locale.ROOT)),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> SKILL_IDS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    Arrays.stream(SkillType.values()).map(SkillType::getId),
                    builder
            );

    private static final SuggestionProvider<CommandSourceStack> SLAYER_IDS = (ctx, builder) -> {
        java.util.List<String> ids = new java.util.ArrayList<>();
        ids.add("all");
        for (SlayerType type : SlayerType.values()) {
            ids.add(type.getId());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> DUNGEON_FLOOR_CODES = (ctx, builder) -> {
        java.util.List<String> codes = new java.util.ArrayList<>();
        codes.add("max");
        codes.add("reset");
        for (DungeonFloor floor : DungeonFloor.values()) {
            codes.add(floor.getCode().toLowerCase(Locale.ROOT));
        }
        return SharedSuggestionProvider.suggest(codes, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> COLLECTION_IDS = (ctx, builder) -> {
        CollectionRegistry.loadDefaults();
        java.util.List<String> ids = new java.util.ArrayList<>();
        ids.add("all");
        for (CollectionDef def : CollectionRegistry.all()) {
            ids.add(def.id().toLowerCase(Locale.ROOT));
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private DebugCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("slayersim")
                .then(Commands.literal("stats")
                        .executes(ctx -> showStats(ctx.getSource())))
                .then(Commands.literal("verbose")
                        .executes(ctx -> toggleVerbose(ctx.getSource())))
                .then(Commands.literal("combat")
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, CombatXpManager.MAX_LEVEL))
                                .executes(ctx -> setCombatLevel(
                                        ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "level")
                                ))))
                .then(Commands.literal("skill")
                        .then(Commands.literal("maxall")
                                .executes(ctx -> maxAllSkills(ctx.getSource())))
                        .then(Commands.argument("skill", StringArgumentType.word())
                                .suggests(SKILL_IDS)
                                .then(Commands.literal("setlevel")
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 60))
                                                .executes(ctx -> setSkillLevel(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "skill"),
                                                        IntegerArgumentType.getInteger(ctx, "level")
                                                ))))
                                .then(Commands.literal("setxp")
                                        .then(Commands.argument("xp", DoubleArgumentType.doubleArg(0.0))
                                                .executes(ctx -> setSkillXp(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "skill"),
                                                        DoubleArgumentType.getDouble(ctx, "xp")
                                                ))))
                                .then(Commands.literal("addxp")
                                        .then(Commands.argument("xp", DoubleArgumentType.doubleArg(0.0))
                                                .executes(ctx -> addSkillXp(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "skill"),
                                                        DoubleArgumentType.getDouble(ctx, "xp")
                                                ))))
                                .then(Commands.literal("max")
                                        .executes(ctx -> maxSkill(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "skill")
                                        )))))
                .then(Commands.literal("collection")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(COLLECTION_IDS)
                                .then(Commands.literal("set")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(0L))
                                                .executes(ctx -> setCollection(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        LongArgumentType.getLong(ctx, "amount")
                                                ))))
                                .then(Commands.literal("add")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1L))
                                                .executes(ctx -> addCollection(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        LongArgumentType.getLong(ctx, "amount")
                                                ))))
                                .then(Commands.literal("max")
                                        .executes(ctx -> maxCollection(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")
                                        )))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> resetCollection(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")
                                        )))))
                .then(Commands.literal("slayer")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests(SLAYER_IDS)
                                .then(Commands.literal("setlevel")
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 9))
                                                .executes(ctx -> setSlayerLevel(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "type"),
                                                        IntegerArgumentType.getInteger(ctx, "level")
                                                ))))
                                .then(Commands.literal("max")
                                        .executes(ctx -> setSlayerLevel(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                9
                                        )))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> setSlayerLevel(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                0
                                        )))))
                .then(Commands.literal("dungeon")
                        .then(Commands.argument("floor", StringArgumentType.word())
                                .suggests(DUNGEON_FLOOR_CODES)
                                .executes(ctx -> setDungeonFloor(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "floor")
                                ))))
                .then(Commands.literal("skyblockxp")
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> addSkyblockXp(
                                                ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "amount"),
                                                null
                                        ))
                                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                                .executes(ctx -> addSkyblockXp(
                                                        ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "amount"),
                                                        StringArgumentType.getString(ctx, "reason")
                                                )))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> setBonusSkyblockXp(
                                                ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "amount")
                                        ))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> setBonusSkyblockXp(ctx.getSource(), 0))))
                .then(Commands.literal("gui")
                        .executes(ctx -> openTestGui(ctx.getSource())))
                .then(Commands.literal("enableworld")
                        .executes(ctx -> enableSkyblockWorld(ctx.getSource())))
                .then(Commands.literal("log")
                        .then(Commands.literal("status")
                                .executes(ctx -> showLogStatus(ctx.getSource())))
                        .then(Commands.literal("verbosity")
                                .then(Commands.argument("level", StringArgumentType.word())
                                        .suggests(LOG_VERBOSITY)
                                        .executes(ctx -> setLogVerbosity(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "level")
                                        ))))
                        .then(Commands.literal("toggle")
                                .then(Commands.argument("category", StringArgumentType.word())
                                        .suggests(LOG_CATEGORIES)
                                        .executes(ctx -> toggleLogCategory(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "category")
                                        )))))
        );
    }

    private static int showStats(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());
        int sbXp = SkyblockLevelRewards.computeSkyblockXp(profile);
        int sbLevel = sbXp / SkyblockLevelRewards.XP_PER_LEVEL;

        player.sendSystemMessage(Component.literal("--- SlayerSim Stats (SB Lv " + sbLevel + " | Combat " + combatLevel + ") ---")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "SkyBlock Level: %d (%d/%d XP, Total: %,d XP)",
                sbLevel, SkyblockLevelRewards.getXpIntoCurrentLevel(sbXp), SkyblockLevelRewards.XP_PER_LEVEL, sbXp
        )).withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "%s HP: %.0f/%.0f   %s Def: %.0f   %s Mana: %.0f/%.0f   %s Soulflow: %d",
                SkyblockIcons.HEALTH, vitals.getCurrentHealth(), stats.get(Stat.HEALTH),
                SkyblockIcons.DEFENSE, stats.get(Stat.DEFENSE),
                SkyblockIcons.INTELLIGENCE, vitals.getCurrentMana(), PlayerVitals.computeMaxMana(stats.get(Stat.INTELLIGENCE)),
                SkyblockIcons.SOULFLOW, profile.getSoulflow()
        )).withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal(String.format(
                Locale.ROOT,
                "%s Str: %.0f   %s CC: %.0f%%   %s CD: %.0f%%   %s AtkSpd: %.0f%%   %s Fero: %.0f   %s Vit: %.0f",
                SkyblockIcons.STRENGTH, stats.get(Stat.STRENGTH),
                SkyblockIcons.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE),
                SkyblockIcons.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE),
                SkyblockIcons.ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED),
                SkyblockIcons.FEROCITY, stats.get(Stat.FEROCITY),
                SkyblockIcons.VITALITY, stats.get(Stat.VITALITY)
        )).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int toggleVerbose(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean next = !profile.isVerboseCombat();
        profile.setVerboseCombat(next);
        player.sendSystemMessage(
                Component.literal("Verbose combat breakdown: ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(next ? "ENABLED" : "DISABLED")
                                .withStyle(next ? ChatFormatting.GREEN : ChatFormatting.RED))
        );
        return 1;
    }

    private static int setCombatLevel(CommandSourceStack source, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.setCombatXp(CombatXpManager.getXpForLevel(level));
        StatPipeline.invalidate(player.getUUID());
        player.sendSystemMessage(Component.literal("Set Combat level to " + level)
                .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int setSkillLevel(CommandSourceStack source, String skillRaw, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkillType skill = SkillType.fromId(skillRaw);
        if (skill == null) {
            source.sendFailure(Component.literal("Unknown skill: " + skillRaw));
            return 0;
        }
        int clamped = Math.clamp(level, 0, skill.getMaxLevel());
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.setSkillXp(skill, skill.getXpForLevel(clamped));
        StatPipeline.invalidate(player.getUUID());
        source.sendSuccess(() -> Component.literal("Set " + skill.getDisplayName() + " to level " + clamped)
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int setSkillXp(CommandSourceStack source, String skillRaw, double xp) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkillType skill = SkillType.fromId(skillRaw);
        if (skill == null) {
            source.sendFailure(Component.literal("Unknown skill: " + skillRaw));
            return 0;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.setSkillXp(skill, xp);
        StatPipeline.invalidate(player.getUUID());
        int newLevel = profile.getSkillLevel(skill);
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "Set %s XP to %,.0f (Level %d/%d)",
                skill.getDisplayName(), profile.getSkillXp(skill), newLevel, skill.getMaxLevel()
        )).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int addSkillXp(CommandSourceStack source, String skillRaw, double xp) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkillType skill = SkillType.fromId(skillRaw);
        if (skill == null) {
            source.sendFailure(Component.literal("Unknown skill: " + skillRaw));
            return 0;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int oldLevel = profile.getSkillLevel(skill);
        profile.addSkillXp(skill, xp);
        int newLevel = profile.getSkillLevel(skill);
        ActionBarManager.showSkillXpNotice(player, skill, xp, profile.getSkillXp(skill));
        if (newLevel > oldLevel) {
            SkillLevelUpNotifier.onSkillLevelUp(player, profile, skill, oldLevel, newLevel);
        } else {
            StatPipeline.invalidate(player.getUUID());
        }
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "Added %,.0f %s XP (Level %d/%d)",
                xp, skill.getDisplayName(), newLevel, skill.getMaxLevel()
        )).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int maxSkill(CommandSourceStack source, String skillRaw) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        SkillType skill = SkillType.fromId(skillRaw);
        if (skill == null) {
            source.sendFailure(Component.literal("Unknown skill: " + skillRaw));
            return 0;
        }
        return setSkillLevel(source, skillRaw, skill.getMaxLevel());
    }

    private static int maxAllSkills(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        for (SkillType skill : SkillType.values()) {
            profile.setSkillXp(skill, skill.getXpForLevel(skill.getMaxLevel()));
        }
        StatPipeline.invalidate(player.getUUID());
        source.sendSuccess(() -> Component.literal("Maxed all Skills!")
                .withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int openTestGui(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerGui gui = new ServerGui(3, Component.literal("SlayerSim Sandbox Check"));

        ItemStack statsBtn = new ItemStack(Items.NETHER_STAR);
        statsBtn.set(DataComponents.CUSTOM_NAME, Component.literal("View Stats").withStyle(ChatFormatting.GREEN));
        gui.setSlot(1, 4, statsBtn, (p, slot, action) -> {
            p.closeContainer();
            p.sendSystemMessage(Component.literal("ServerGui click registered: " + action).withStyle(ChatFormatting.AQUA));
        });
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
        return 1;
    }

    private static int enableSkyblockWorld(CommandSourceStack source) {
        SkyblockWorldScope.enableForServer(source.getServer());
        source.sendSuccess(() -> Component.literal("Enabled SlayerSim SkyBlock marker on this world. Rejoin or restart to apply full island imports.")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int showLogStatus(CommandSourceStack source) {
        String cats = SlayerSimLogger.getEnabledCategories().stream()
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(", "));
        source.sendSuccess(() -> Component.literal("Console Log Verbosity: " + SlayerSimLogger.getVerbosity()
                + " | Categories: " + (cats.isEmpty() ? "NONE" : cats)).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int setLogVerbosity(CommandSourceStack source, String raw) {
        SlayerSimLogger.Verbosity next = SlayerSimLogger.Verbosity.fromString(raw);
        if (next == null) {
            source.sendFailure(Component.literal("Unknown verbosity '" + raw + "'. Use off, normal, or verbose."));
            return 0;
        }
        SlayerSimLogger.setVerbosity(next);
        source.sendSuccess(() -> Component.literal("SlayerSim console logging verbosity: " + next)
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int toggleLogCategory(CommandSourceStack source, String raw) {
        SlayerSimLogger.Category cat = SlayerSimLogger.categoryFromString(raw);
        if (cat == null) {
            source.sendFailure(Component.literal("Unknown log category: " + raw));
            return 0;
        }
        boolean enabled = SlayerSimLogger.toggleCategory(cat);
        source.sendSuccess(() -> Component.literal("Log category " + cat.name() + ": " + (enabled ? "ON" : "OFF"))
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return 1;
    }

    private static int setCollection(CommandSourceStack source, String id, long amount) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            CollectionRegistry.loadDefaults();
            if ("all".equalsIgnoreCase(id)) {
                for (CollectionDef def : CollectionRegistry.all()) {
                    CollectionManager.setCollection(player, def.id(), amount);
                }
                source.sendSuccess(() -> Component.literal("Set all collections to " + amount)
                        .withStyle(ChatFormatting.GREEN), false);
                return 1;
            }
            CollectionDef def = CollectionRegistry.get(id);
            if (def == null) {
                source.sendFailure(Component.literal("Unknown collection ID: " + id));
                return 0;
            }
            CollectionManager.setCollection(player, def.id(), amount);
            source.sendSuccess(() -> Component.literal("Set " + def.displayName() + " collection to " + amount)
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            source.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
    }

    private static int addCollection(CommandSourceStack source, String id, long delta) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            CollectionRegistry.loadDefaults();
            if ("all".equalsIgnoreCase(id)) {
                for (CollectionDef def : CollectionRegistry.all()) {
                    CollectionManager.addCollection(player, def.id(), delta);
                }
                source.sendSuccess(() -> Component.literal("Added " + delta + " to all collections")
                        .withStyle(ChatFormatting.GREEN), false);
                return 1;
            }
            CollectionDef def = CollectionRegistry.get(id);
            if (def == null) {
                source.sendFailure(Component.literal("Unknown collection ID: " + id));
                return 0;
            }
            CollectionManager.addCollection(player, def.id(), delta);
            source.sendSuccess(() -> Component.literal("Added " + delta + " to " + def.displayName() + " collection")
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            source.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
    }

    private static int maxCollection(CommandSourceStack source, String id) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            CollectionRegistry.loadDefaults();
            if ("all".equalsIgnoreCase(id)) {
                for (CollectionDef def : CollectionRegistry.all()) {
                    CollectionManager.setCollection(player, def.id(), Math.max(1L, def.getMaxAmountRequired()));
                }
                source.sendSuccess(() -> Component.literal("Maxed all " + CollectionRegistry.all().size() + " collections!")
                        .withStyle(ChatFormatting.GREEN), false);
                return 1;
            }
            CollectionDef def = CollectionRegistry.get(id);
            if (def == null) {
                source.sendFailure(Component.literal("Unknown collection ID: " + id));
                return 0;
            }
            long target = Math.max(1L, def.getMaxAmountRequired());
            CollectionManager.setCollection(player, def.id(), target);
            source.sendSuccess(() -> Component.literal("Maxed " + def.displayName() + " collection (" + target + ")")
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            source.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
    }

    private static int resetCollection(CommandSourceStack source, String id) {
        return setCollection(source, id, 0L);
    }

    private static int setSlayerLevel(CommandSourceStack source, String typeRaw, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int clamped = Math.clamp(level, 0, 9);
        if ("all".equalsIgnoreCase(typeRaw)) {
            for (SlayerType type : SlayerType.values()) {
                profile.setSlayerXp(type, type.getXpForLevel(clamped));
            }
            StatPipeline.invalidate(player.getUUID());
            source.sendSuccess(() -> Component.literal("Set all Slayers to level " + clamped)
                    .withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        SlayerType type = SlayerType.fromId(typeRaw);
        if (type == null) {
            source.sendFailure(Component.literal("Unknown slayer type: " + typeRaw));
            return 0;
        }
        profile.setSlayerXp(type, type.getXpForLevel(clamped));
        StatPipeline.invalidate(player.getUUID());
        source.sendSuccess(() -> Component.literal("Set " + type.getDisplayName() + " to level " + clamped)
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int setDungeonFloor(CommandSourceStack source, String floorRaw) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if ("max".equalsIgnoreCase(floorRaw)) {
            profile.setHighestCompletedDungeonFloor(DungeonFloor.M7);
            StatPipeline.invalidate(player.getUUID());
            source.sendSuccess(() -> Component.literal("Completed all Catacombs & Master Mode floors!")
                    .withStyle(ChatFormatting.GOLD), false);
            return 1;
        }
        if ("reset".equalsIgnoreCase(floorRaw)) {
            profile.setHighestCompletedDungeonFloor(null);
            StatPipeline.invalidate(player.getUUID());
            source.sendSuccess(() -> Component.literal("Reset all Catacombs floor completions.")
                    .withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }
        DungeonFloor floor = DungeonFloor.fromCode(floorRaw);
        if (floor == null) {
            source.sendFailure(Component.literal("Unknown Catacombs floor: " + floorRaw));
            return 0;
        }
        profile.setHighestCompletedDungeonFloor(floor);
        StatPipeline.invalidate(player.getUUID());
        source.sendSuccess(() -> Component.literal("Completed Catacombs up to " + floor.getDisplayName() + " (" + floor.getCode() + ").")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int addSkyblockXp(CommandSourceStack source, int amount, String reason) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int oldTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
        profile.addBonusSkyblockXp(amount);
        int newTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
        SkyblockLevelNotifier.onSkyblockXpGained(player, profile, oldTotal, newTotal, reason);
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "Added +%d SkyBlock XP (Level %d, Total: %,d XP)",
                amount, newTotal / SkyblockLevelRewards.XP_PER_LEVEL, newTotal
        )).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int setBonusSkyblockXp(CommandSourceStack source, int amount) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.setBonusSkyblockXp(amount);
        StatPipeline.invalidate(player.getUUID());
        int newTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "Set Bonus SkyBlock XP to %,d (Level %d, Total: %,d XP)",
                profile.getBonusSkyblockXp(), newTotal / SkyblockLevelRewards.XP_PER_LEVEL, newTotal
        )).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }
}
