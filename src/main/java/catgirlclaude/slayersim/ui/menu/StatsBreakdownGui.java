package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.pets.PetItemRegistry;
import catgirlclaude.slayersim.pets.PetItemType;
import catgirlclaude.slayersim.pets.PetRegistry;
import catgirlclaude.slayersim.pets.PetType;
import catgirlclaude.slayersim.stats.SkyblockPotionEffect;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatModifierCategory;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 4-tier Hypixel SkyBlock "Your Stats Breakdown" GUI matching
 * {@code reference/guis/all stats breakdown/} across all 75 stats and 8 categories.
 */
public final class StatsBreakdownGui {

    private static final int[] INTERIOR_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final class ViewPrefs {
        boolean showAllStats = true;
        boolean groupByCategory = false;
        boolean flattenStatsMenu = false;
    }

    private static final Map<UUID, ViewPrefs> VIEW_PREFS = new ConcurrentHashMap<>();

    private StatsBreakdownGui() {
    }

    private static ViewPrefs prefsFor(ServerPlayer player) {
        return VIEW_PREFS.computeIfAbsent(player.getUUID(), k -> new ViewPrefs());
    }

    public static List<Component> buildCategoryLore(
            EquipmentGui.StatsCategory category,
            StatBlock stats,
            boolean includeClickPrompt
    ) {
        List<Component> lore = new ArrayList<>();
        switch (category) {
            case COMBAT -> {
                lore.add(MenuIcons.plain("Stats that influence how much", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("damage you take and deal when in", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("combat.", ChatFormatting.GRAY));
            }
            case MINING -> {
                lore.add(MenuIcons.plain("Stats that influence what you can", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("break, how quickly you can break it,", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("and how many drops you receive", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("when mining.", ChatFormatting.GRAY));
            }
            case FARMING -> {
                lore.add(MenuIcons.plain("Stats that influence how many drops", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("you receive and how many pests", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("spawn when farming.", ChatFormatting.GRAY));
            }
            case FORAGING -> {
                lore.add(MenuIcons.plain("Stat that includes how many drops", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("you receive when foraging.", ChatFormatting.GRAY));
            }
            case FISHING -> {
                lore.add(MenuIcons.plain("Stats that influence what you catch", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("and how quickly you catch it while", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("fishing.", ChatFormatting.GRAY));
            }
            case MISC -> {
                lore.add(MenuIcons.plain("Stats that augment various aspects", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("of your gameplay.", ChatFormatting.GRAY));
            }
            case HUNTING -> {
                lore.add(MenuIcons.plain("Stats that influence how quickly you", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("hunt mobs and how many shards you", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("get for doing so.", ChatFormatting.GRAY));
            }
            case WISDOM -> {
                lore.add(MenuIcons.line(
                        MenuIcons.text("Stats that influence how much ", ChatFormatting.GRAY),
                        MenuIcons.text("Skill", ChatFormatting.DARK_AQUA)
                ));
                lore.add(MenuIcons.line(
                        MenuIcons.text("XP ", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("you gain.", ChatFormatting.GRAY)
                ));
            }
        }
        lore.add(Component.empty());
        for (Stat stat : StatsBreakdownModel.statsForCategory(category)) {
            lore.add(MenuIcons.statLine(stat, stats.get(stat)));
        }
        if (includeClickPrompt) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click for details!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    // -------------------------------------------------------------------------
    // Tier 1: Your Stats Breakdown (category grid of stats)
    // -------------------------------------------------------------------------

    public static void openCategoryBreakdown(ServerPlayer player, EquipmentGui.StatsCategory category) {
        ViewPrefs prefs = prefsFor(player);
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(player);
        StatBlock stats = detailed.stats();
        ServerGui gui = new ServerGui(6, Component.literal("Your Stats Breakdown"));

        gui.setSlot(4, MenuIcons.button(
                category.icon,
                category.title,
                category.color,
                buildCategoryLore(category, stats, false)
        ));

        List<Stat> visibleStats = StatsBreakdownModel.filterVisibleStats(category, detailed, prefs.showAllStats);
        for (int i = 0; i < visibleStats.size() && i < INTERIOR_SLOTS.length; i++) {
            Stat stat = visibleStats.get(i);
            StatPipeline.StatEntry entry = detailed.entry(stat);
            ItemStack cardIcon = buildStatCardIcon(stat, entry, detailed, true);
            gui.setSlot(INTERIOR_SLOTS[i], cardIcon, (p, s, a) -> {
                MenuIcons.playClickSound(p);
                if (StatsBreakdownModel.hasPipelineOverview(entry)) {
                    openStatPipeline(p, category, stat);
                } else {
                    openStageBonuses(p, category, stat, StatsBreakdownModel.BreakdownStage.FLAT, false, 0);
                }
            });
        }

        gui.fillBorder(ServerGui.glassPaneFiller());
        MenuIcons.addNavigationRow(gui, 5, "Stats & Equipment", EquipmentGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.PUFFERFISH,
                "Toggle Show All Stats",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Toggle whether you want to see", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("ALL ", ChatFormatting.GREEN),
                                MenuIcons.text("SkyBlock statistics, or just", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("the ones you have.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Show all stats", prefs.showAllStats ? "Yes" : "Nope",
                                prefs.showAllStats ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            prefs.showAllStats = !prefs.showAllStats;
            openCategoryBreakdown(p, category);
        });
        gui.open(player);
    }

    // -------------------------------------------------------------------------
    // Tier 2: Stats -> <Stat> (Pipeline overview: Flat -> Additive -> Mult -> Cap)
    // -------------------------------------------------------------------------

    public static void openStatPipeline(
            ServerPlayer player,
            EquipmentGui.StatsCategory category,
            Stat stat
    ) {
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(player);
        StatPipeline.StatEntry entry = detailed.entry(stat);
        ServerGui gui = new ServerGui(6, Component.literal("Stats " + SkyblockIcons.ARROW_RIGHT + " " + stat.getDisplayName()));

        gui.setSlot(4, buildStatCardIcon(stat, entry, detailed, false));

        List<StatsBreakdownModel.BreakdownStage> stages = StatsBreakdownModel.resolveStages(entry);
        StatsBreakdownModel.PipelinePlacement placement = StatsBreakdownModel.computePipelineSlots(stages.size());

        for (int i = 0; i < stages.size(); i++) {
            StatsBreakdownModel.BreakdownStage stage = stages.get(i);
            int slot = placement.stageSlots()[i];
            if (stage == StatsBreakdownModel.BreakdownStage.CAP) {
                gui.setSlot(slot, buildCapStageIcon(stat, detailed));
            } else {
                gui.setSlot(slot, buildStageOverviewIcon(stat, entry, stage), (p, s, a) -> {
                    MenuIcons.playClickSound(p);
                    openStageBonuses(p, category, stat, stage, true, 0);
                });
            }
        }

        String arrowTex = StatsBreakdownModel.arrowTextureForColor(stat.getColor());
        for (int arrowSlot : placement.arrowSlots()) {
            gui.setSlot(arrowSlot, MenuIcons.texturedHead(
                    arrowTex,
                    MenuIcons.text(SkyblockIcons.ARROW_STAT_FLOW, stat.getColor()),
                    List.of(),
                    false
            ));
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        MenuIcons.addNavigationRow(gui, 5, "Your Stats Breakdown", p -> openCategoryBreakdown(p, category));
        gui.open(player);
    }

    // -------------------------------------------------------------------------
    // Tier 3: <Stat> -> Flat Bonuses / Additive Buffs / Multiplicative Buffs
    // -------------------------------------------------------------------------

    public static void openStageBonuses(
            ServerPlayer player,
            EquipmentGui.StatsCategory category,
            Stat stat,
            StatsBreakdownModel.BreakdownStage stage,
            boolean fromPipeline,
            int page
    ) {
        ViewPrefs prefs = prefsFor(player);
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(player);
        StatPipeline.StatEntry entry = detailed.entry(stat);

        String title = stat.getDisplayName() + " " + SkyblockIcons.ARROW_RIGHT + " " + stage.getTitle();
        ServerGui gui = new ServerGui(6, Component.literal(title));

        List<StatsBreakdownModel.ResolvedEntry> resolved =
                StatsBreakdownModel.resolveStageEntries(entry, stage, prefs.flattenStatsMenu);

        if (prefs.groupByCategory) {
            List<StatsBreakdownModel.StageCard> cards = StatsBreakdownModel.groupEntries(resolved, stage);
            int totalPages = Math.max(1, (int) Math.ceil(cards.size() / (double) INTERIOR_SLOTS.length));
            int clampedPage = Math.clamp(page, 0, totalPages - 1);
            int start = clampedPage * INTERIOR_SLOTS.length;
            for (int i = 0; i < INTERIOR_SLOTS.length && (start + i) < cards.size(); i++) {
                StatsBreakdownModel.StageCard card = cards.get(start + i);
                if (card.grouped()) {
                    gui.setSlot(INTERIOR_SLOTS[i],
                            buildGroupedCategoryIcon(player, stat, stage, card),
                            (p, s, a) -> {
                                MenuIcons.playClickSound(p);
                                openCategoryDrillDown(p, category, stat, stage, fromPipeline, card.groupCategory(), 0);
                            });
                } else {
                    gui.setSlot(INTERIOR_SLOTS[i], buildResolvedEntryIcon(player, stat, stage, card.first()));
                }
            }
            addPaginationButtons(gui, clampedPage, totalPages,
                    p -> openStageBonuses(p, category, stat, stage, fromPipeline, clampedPage - 1),
                    p -> openStageBonuses(p, category, stat, stage, fromPipeline, clampedPage + 1));
        } else {
            int totalPages = Math.max(1, (int) Math.ceil(resolved.size() / (double) INTERIOR_SLOTS.length));
            int clampedPage = Math.clamp(page, 0, totalPages - 1);
            int start = clampedPage * INTERIOR_SLOTS.length;
            for (int i = 0; i < INTERIOR_SLOTS.length && (start + i) < resolved.size(); i++) {
                gui.setSlot(INTERIOR_SLOTS[i], buildResolvedEntryIcon(player, stat, stage, resolved.get(start + i)));
            }
            addPaginationButtons(gui, clampedPage, totalPages,
                    p -> openStageBonuses(p, category, stat, stage, fromPipeline, clampedPage - 1),
                    p -> openStageBonuses(p, category, stat, stage, fromPipeline, clampedPage + 1));
        }

        gui.fillBorder(ServerGui.glassPaneFiller());
        String backTarget = fromPipeline
                ? "Stats " + SkyblockIcons.ARROW_RIGHT + " " + stat.getDisplayName()
                : "Your Stats Breakdown";
        MenuIcons.addNavigationRow(gui, 5, backTarget, p -> {
            if (fromPipeline) {
                openStatPipeline(p, category, stat);
            } else {
                openCategoryBreakdown(p, category);
            }
        });

        gui.setSlot(50, MenuIcons.button(
                Items.NAME_TAG,
                "Group By Category",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Groups all modifiers from the same", ChatFormatting.GRAY),
                        MenuIcons.plain("category into one.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Enabled", prefs.groupByCategory ? "ON!" : "OFF",
                                prefs.groupByCategory ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain(prefs.groupByCategory ? "Click to disable!" : "Click to enable!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            prefs.groupByCategory = !prefs.groupByCategory;
            openStageBonuses(p, category, stat, stage, fromPipeline, 0);
        });

        if (stage == StatsBreakdownModel.BreakdownStage.FLAT) {
            gui.setSlot(51, MenuIcons.button(
                    prefs.flattenStatsMenu ? Items.COBBLESTONE_SLAB : Items.COBBLESTONE,
                    "Flatten Stats Menu",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Breaks down modifiers on items so", ChatFormatting.GRAY),
                            MenuIcons.plain("you can compare them individually.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Enabled", prefs.flattenStatsMenu ? "ON!" : "OFF",
                                    prefs.flattenStatsMenu ? ChatFormatting.GREEN : ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain(prefs.flattenStatsMenu ? "Click to disable!" : "Click to enable!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                prefs.flattenStatsMenu = !prefs.flattenStatsMenu;
                openStageBonuses(p, category, stat, stage, fromPipeline, 0);
            });
        }

        gui.open(player);
    }

    // -------------------------------------------------------------------------
    // Tier 4: <Stat> -> Category: <Category Name>
    // -------------------------------------------------------------------------

    public static void openCategoryDrillDown(
            ServerPlayer player,
            EquipmentGui.StatsCategory category,
            Stat stat,
            StatsBreakdownModel.BreakdownStage stage,
            boolean fromPipeline,
            StatModifierCategory modCategory,
            int page
    ) {
        ViewPrefs prefs = prefsFor(player);
        StatPipeline.DetailedStats detailed = StatPipeline.computeDetailed(player);
        StatPipeline.StatEntry entry = detailed.entry(stat);

        List<StatsBreakdownModel.ResolvedEntry> filtered = StatsBreakdownModel
                .resolveStageEntries(entry, stage, prefs.flattenStatsMenu)
                .stream()
                .filter(e -> e.category() == modCategory)
                .toList();

        String title = stat.getDisplayName() + " " + SkyblockIcons.ARROW_RIGHT + " Category: " + modCategory.getDisplayName();
        ServerGui gui = new ServerGui(6, Component.literal(title));

        int totalPages = Math.max(1, (int) Math.ceil(filtered.size() / (double) INTERIOR_SLOTS.length));
        int clampedPage = Math.clamp(page, 0, totalPages - 1);
        int start = clampedPage * INTERIOR_SLOTS.length;
        for (int i = 0; i < INTERIOR_SLOTS.length && (start + i) < filtered.size(); i++) {
            gui.setSlot(INTERIOR_SLOTS[i], buildResolvedEntryIcon(player, stat, stage, filtered.get(start + i)));
        }

        gui.fillBorder(ServerGui.glassPaneFiller());
        addPaginationButtons(gui, clampedPage, totalPages,
                p -> openCategoryDrillDown(p, category, stat, stage, fromPipeline, modCategory, clampedPage - 1),
                p -> openCategoryDrillDown(p, category, stat, stage, fromPipeline, modCategory, clampedPage + 1));

        String backLabel = stat.getDisplayName() + " " + SkyblockIcons.ARROW_RIGHT + " " + stage.getTitle();
        MenuIcons.addNavigationRow(gui, 5, backLabel,
                p -> openStageBonuses(p, category, stat, stage, fromPipeline, 0));
        gui.open(player);
    }

    private static void addPaginationButtons(
            ServerGui gui,
            int page,
            int totalPages,
            java.util.function.Consumer<ServerPlayer> onPrev,
            java.util.function.Consumer<ServerPlayer> onNext
    ) {
        if (page > 0) {
            gui.setSlot(45, MenuIcons.texturedHead(
                    MenuIcons.TEX_PREV_PAGE,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                onPrev.accept(p);
            });
        }
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.texturedHead(
                    MenuIcons.TEX_NEXT_PAGE,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2) + "/" + totalPages, ChatFormatting.YELLOW))
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                onNext.accept(p);
            });
        }
    }

    // -------------------------------------------------------------------------
    // Tier 1 & Tier 2 Stat Card Rendering
    // -------------------------------------------------------------------------

    private static ItemStack buildStatCardIcon(
            Stat stat,
            StatPipeline.StatEntry entry,
            StatPipeline.DetailedStats detailed,
            boolean includeClickPrompt
    ) {
        double value = entry.finalValue();
        Component name = MenuIcons.line(
                MenuIcons.text(stat.getIcon() + " " + stat.getDisplayName() + " ", stat.getColor()),
                MenuIcons.text(MenuIcons.formatStatNumber(value), ChatFormatting.WHITE)
        );
        List<Component> lore = buildStatCardLore(stat, entry, detailed, includeClickPrompt);
        return createStatBaseItem(stat, name, lore);
    }

    private static List<Component> buildStatCardLore(
            Stat stat,
            StatPipeline.StatEntry entry,
            StatPipeline.DetailedStats detailed,
            boolean includeClickPrompt
    ) {
        List<Component> lore = new ArrayList<>(statDescription(stat));
        boolean isZeroEmpty = Math.abs(entry.finalValue()) <= 1e-9 && entry.modifiers().isEmpty();
        boolean showOverview = StatsBreakdownModel.hasPipelineOverview(entry);
        double flatTotal = entry.base() + entry.flat();
        boolean hasFlat = Math.abs(flatTotal) > 1e-9;
        boolean hasAdditive = Math.abs(entry.additivePercent()) > 1e-9;
        boolean hasMult = Math.abs(entry.multiplicative() - 1.0) > 1e-9;
        boolean hasCap = stat.hasCap();

        if (!isZeroEmpty) {
            if (showOverview && (hasFlat || hasAdditive || hasMult || hasCap)) {
                lore.add(Component.empty());
                if (hasFlat) {
                    String sign = flatTotal >= 0.0 ? "+" : "";
                    lore.add(MenuIcons.kv("Flat", sign + MenuIcons.formatStatNumber(flatTotal) + stat.getIcon(), stat.getColor()));
                }
                if (hasAdditive) {
                    String sign = entry.additivePercent() >= 0.0 ? "+" : "";
                    lore.add(MenuIcons.kv("Additive", sign + MenuIcons.formatStatNumber(entry.additivePercent()) + "%", stat.getColor()));
                }
                if (hasMult) {
                    lore.add(MenuIcons.kv("Multiplicative", String.format(Locale.ROOT, "%.2fx", entry.multiplicative()), stat.getColor()));
                }
                if (hasCap) {
                    double cap = StatsBreakdownModel.effectiveCap(stat, detailed);
                    lore.add(MenuIcons.kv("Stat Cap",
                            MenuIcons.formatStatNumber(cap) + stat.getIcon() + " " + stat.getDisplayName(),
                            stat.getColor()));
                }
            }

            List<Component> details = statDerivedDetails(stat, detailed);
            if (!details.isEmpty()) {
                lore.add(Component.empty());
                lore.addAll(details);
            }
        }

        if (isZeroEmpty && includeClickPrompt) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("You have none of this stat!", ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        } else if (includeClickPrompt) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    private static List<Component> statDescription(Stat stat) {
        return switch (stat) {
            case HEALTH -> List.of(
                    MenuIcons.plain("Your Health stat increases your", ChatFormatting.GRAY),
                    MenuIcons.plain("maximum health.", ChatFormatting.GRAY)
            );
            case DEFENSE -> List.of(
                    MenuIcons.plain("Your Defense stat reduces the", ChatFormatting.GRAY),
                    MenuIcons.plain("damage that you take from enemies.", ChatFormatting.GRAY)
            );
            case TRUE_DEFENSE -> List.of(
                    MenuIcons.plain("Your True Defense stat reduces the", ChatFormatting.GRAY),
                    MenuIcons.plain("true damage that you take from", ChatFormatting.GRAY),
                    MenuIcons.plain("enemies.", ChatFormatting.GRAY)
            );
            case STRENGTH -> List.of(
                    MenuIcons.plain("Strength increases the damage you", ChatFormatting.GRAY),
                    MenuIcons.plain("deal.", ChatFormatting.GRAY)
            );
            case CRIT_CHANCE -> List.of(
                    MenuIcons.plain("Critical Chance is the percent", ChatFormatting.GRAY),
                    MenuIcons.plain("chance that you land a Critical Hit", ChatFormatting.GRAY),
                    MenuIcons.plain("when damaging an enemy.", ChatFormatting.GRAY)
            );
            case CRIT_DAMAGE -> List.of(
                    MenuIcons.plain("Critical Damage multiplies the damage", ChatFormatting.GRAY),
                    MenuIcons.plain("that you deal when you land a", ChatFormatting.GRAY),
                    MenuIcons.plain("Critical Hit.", ChatFormatting.GRAY)
            );
            case BONUS_ATTACK_SPEED -> List.of(
                    MenuIcons.plain("Attack Speed decreases the time", ChatFormatting.GRAY),
                    MenuIcons.plain("between hits on your opponent.", ChatFormatting.GRAY)
            );
            case FEROCITY -> List.of(
                    MenuIcons.plain("Ferocity grants percent chance to", ChatFormatting.GRAY),
                    MenuIcons.plain("double-strike enemies. Increments of", ChatFormatting.GRAY),
                    MenuIcons.plain("100 increases the base number of", ChatFormatting.GRAY),
                    MenuIcons.plain("strikes.", ChatFormatting.GRAY)
            );
            case SWING_RANGE -> List.of(
                    MenuIcons.plain("Increases your melee hit range.", ChatFormatting.GRAY)
            );
            case INTELLIGENCE -> List.of(
                    MenuIcons.plain("Intelligence increases the damage of", ChatFormatting.GRAY),
                    MenuIcons.plain("your magical items and your mana", ChatFormatting.GRAY),
                    MenuIcons.plain("pool.", ChatFormatting.GRAY)
            );
            case ABILITY_DAMAGE -> List.of(
                    MenuIcons.plain("Ability Damage increases the damage", ChatFormatting.GRAY),
                    MenuIcons.plain("applied by certain spells and item", ChatFormatting.GRAY),
                    MenuIcons.plain("abilities.", ChatFormatting.GRAY)
            );
            case HEALTH_REGEN -> List.of(
                    MenuIcons.plain("Health Regen increases the amount", ChatFormatting.GRAY),
                    MenuIcons.plain("of health that you naturally", ChatFormatting.GRAY),
                    MenuIcons.plain("regenerate over time.", ChatFormatting.GRAY)
            );
            case VITALITY -> List.of(
                    MenuIcons.plain("Vitality is a resource, similar to Mana,", ChatFormatting.GRAY),
                    MenuIcons.plain("but for healing abilities.", ChatFormatting.GRAY)
            );
            case MENDING -> List.of(
                    MenuIcons.plain("Mending increases your outgoing", ChatFormatting.GRAY),
                    MenuIcons.plain("healing.", ChatFormatting.GRAY)
            );
            case BREAKING_POWER -> List.of(
                    MenuIcons.plain("Breaking Power allows you to mine", ChatFormatting.GRAY),
                    MenuIcons.plain("stronger blocks", ChatFormatting.GRAY)
            );
            case MINING_SPEED -> List.of(
                    MenuIcons.plain("Increases the speed of breaking", ChatFormatting.GRAY),
                    MenuIcons.plain("mining blocks.", ChatFormatting.GRAY)
            );
            case MINING_SPREAD -> List.of(
                    MenuIcons.plain("Mining Spread is the chance to", ChatFormatting.GRAY),
                    MenuIcons.plain("automatically mine adjacent blocks", ChatFormatting.GRAY),
                    MenuIcons.plain("when mining Blocks, Ores, and", ChatFormatting.GRAY),
                    MenuIcons.plain("Dwarven Metals.", ChatFormatting.GRAY)
            );
            case GEMSTONE_SPREAD -> List.of(
                    MenuIcons.plain("Gemstone Spread is the chance to", ChatFormatting.GRAY),
                    MenuIcons.plain("automatically mine adjacent blocks", ChatFormatting.GRAY),
                    MenuIcons.plain("when mining Gemstones.", ChatFormatting.GRAY)
            );
            case PRISTINE -> List.of(
                    MenuIcons.plain("Pristine is the chance to increase", ChatFormatting.GRAY),
                    MenuIcons.plain("the quality of a Gemstone when it's", ChatFormatting.GRAY),
                    MenuIcons.plain("dropped.", ChatFormatting.GRAY)
            );
            case MINING_FORTUNE -> List.of(
                    MenuIcons.plain("Mining Fortune is the chance to get", ChatFormatting.GRAY),
                    MenuIcons.plain("multiple drops from Blocks, Ores,", ChatFormatting.GRAY),
                    MenuIcons.plain("Dwarven Metals, and Gemstones.", ChatFormatting.GRAY)
            );
            case ORE_FORTUNE -> subFortuneDesc("Ores", ChatFormatting.GOLD, SkyblockIcons.MINING_FORTUNE + " Mining Fortune");
            case BLOCK_FORTUNE -> subFortuneDesc("Blocks", ChatFormatting.BLUE, SkyblockIcons.MINING_FORTUNE + " Mining Fortune");
            case DWARVEN_METAL_FORTUNE -> subFortuneDesc("Dwarven Metals", ChatFormatting.DARK_GRAY, SkyblockIcons.MINING_FORTUNE + " Mining Fortune");
            case GEMSTONE_FORTUNE -> subFortuneDesc("Gemstones", ChatFormatting.LIGHT_PURPLE, SkyblockIcons.MINING_FORTUNE + " Mining Fortune");
            case BONUS_PEST_CHANCE -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Chance to spawn bonus ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.PEST + " Pests", ChatFormatting.DARK_GREEN)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("while on ", ChatFormatting.GRAY),
                            MenuIcons.text("The Garden", ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case OVERBLOOM -> List.of(
                    MenuIcons.plain("Overbloom increases your chances", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("of dropping ", ChatFormatting.GRAY),
                            MenuIcons.bold("RARE CROPS", ChatFormatting.GOLD),
                            MenuIcons.text(" from", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("farming or vacuuming ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.PEST + " Pests", ChatFormatting.DARK_GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case FARMING_FORTUNE -> List.of(
                    MenuIcons.plain("Farming Fortune is the chance to", ChatFormatting.GRAY),
                    MenuIcons.plain("gain multiple drops from crops.", ChatFormatting.GRAY)
            );
            case WHEAT_FORTUNE -> subFortuneDesc("Wheat", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case CARROT_FORTUNE -> subFortuneDesc("Carrot", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case POTATO_FORTUNE -> subFortuneDesc("Potato", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case PUMPKIN_FORTUNE -> subFortuneDesc("Pumpkin", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case SUGAR_CANE_FORTUNE -> subFortuneDesc("Sugar Cane", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case MELON_SLICE_FORTUNE -> subFortuneDesc("Melon Slice", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case CACTUS_FORTUNE -> subFortuneDesc("Cactus", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case COCOA_BEANS_FORTUNE -> subFortuneDesc("Cocoa Beans", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case MUSHROOM_FORTUNE -> subFortuneDesc("Mushroom", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case NETHER_WART_FORTUNE -> subFortuneDesc("Nether Wart", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case SUNFLOWER_FORTUNE -> subFortuneDesc("Sunflower", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case MOONFLOWER_FORTUNE -> subFortuneDesc("Moonflower", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case WILD_ROSE_FORTUNE -> subFortuneDesc("Wild Rose", ChatFormatting.GREEN, SkyblockIcons.FARMING_FORTUNE + " Farming Fortune");
            case SWEEP -> List.of(
                    MenuIcons.plain("Sweep is the ability to cut multiple", ChatFormatting.GRAY),
                    MenuIcons.plain("logs at once.", ChatFormatting.GRAY)
            );
            case FORAGING_FORTUNE -> List.of(
                    MenuIcons.plain("Foraging Fortune is the chance to", ChatFormatting.GRAY),
                    MenuIcons.plain("gain multiple drops from logs", ChatFormatting.GRAY)
            );
            case FIG_FORTUNE -> subFortuneDesc("Fig Trees", ChatFormatting.GREEN, SkyblockIcons.FORAGING_FORTUNE + " Foraging Fortune");
            case MANGROVE_FORTUNE -> subFortuneDesc("Mangrove Trees", ChatFormatting.GREEN, SkyblockIcons.FORAGING_FORTUNE + " Foraging Fortune");
            case HELIX_FORTUNE -> subFortuneDesc("Helix Trees", ChatFormatting.GREEN, SkyblockIcons.FORAGING_FORTUNE + " Foraging Fortune");
            case TIMBER -> List.of(
                    MenuIcons.plain("Timber is the chance to fell the", ChatFormatting.GRAY),
                    MenuIcons.plain("entire tree on your first melee axe", ChatFormatting.GRAY),
                    MenuIcons.plain("cut.", ChatFormatting.GRAY)
            );
            case FISHING_SPEED -> List.of(
                    MenuIcons.plain("Fishing Speed decreases the delay", ChatFormatting.GRAY),
                    MenuIcons.plain("before a fish will appear. Capped", ChatFormatting.GRAY),
                    MenuIcons.plain("Fishing Speed means a fish will", ChatFormatting.GRAY),
                    MenuIcons.plain("appear immediately after casting", ChatFormatting.GRAY),
                    MenuIcons.plain("your rod.", ChatFormatting.GRAY)
            );
            case SEA_CREATURE_CHANCE -> List.of(
                    MenuIcons.plain("Sea Creature Chance is your chance", ChatFormatting.GRAY),
                    MenuIcons.plain("to catch Sea Creatures while fishing.", ChatFormatting.GRAY)
            );
            case DOUBLE_HOOK_CHANCE -> List.of(
                    MenuIcons.plain("Chance to catch two Sea Creatures", ChatFormatting.GRAY),
                    MenuIcons.plain("at once.", ChatFormatting.GRAY)
            );
            case TROPHY_CHANCE -> List.of(
                    MenuIcons.plain("Increases your chance to catch", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("Trophies ", ChatFormatting.GOLD),
                            MenuIcons.text("while fishing on the ", ChatFormatting.GRAY),
                            MenuIcons.text("Crimson", ChatFormatting.RED)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Isle ", ChatFormatting.RED),
                            MenuIcons.text("and ", ChatFormatting.GRAY),
                            MenuIcons.text("Lotus Atoll", ChatFormatting.DARK_AQUA),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case TREASURE_CHANCE -> List.of(
                    MenuIcons.plain("Increases your chance to catch", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("Treasure ", ChatFormatting.GOLD),
                            MenuIcons.text("while fishing.", ChatFormatting.GRAY)
                    )
            );
            case SPEED -> List.of(
                    MenuIcons.plain("Your Speed stat increases how fast", ChatFormatting.GRAY),
                    MenuIcons.plain("you can walk.", ChatFormatting.GRAY)
            );
            case MAGIC_FIND -> List.of(
                    MenuIcons.plain("Magic Find increases your chance of", ChatFormatting.GRAY),
                    MenuIcons.plain("dropping items when killing mobs. For", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("every ", ChatFormatting.GRAY),
                            MenuIcons.text("+" + "1" + SkyblockIcons.MAGIC_FIND + " Magic Find ", ChatFormatting.AQUA),
                            MenuIcons.text("you have, all", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("mob drops have their chance", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("increased by ", ChatFormatting.GRAY),
                            MenuIcons.text("1% ", ChatFormatting.GREEN),
                            MenuIcons.text("of their original", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("value.", ChatFormatting.GRAY),
                    MenuIcons.plain("Drop Chances exceeding 100% have", ChatFormatting.DARK_GRAY),
                    MenuIcons.plain("a chance for an extra drop. A 105%", ChatFormatting.DARK_GRAY),
                    MenuIcons.plain("drop chance guarantees 1 drop, with", ChatFormatting.DARK_GRAY),
                    MenuIcons.plain("a 5% chance for 2!", ChatFormatting.DARK_GRAY)
            );
            case PET_GROWTH -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Pet Growth ", ChatFormatting.LIGHT_PURPLE),
                            MenuIcons.text("increases how much XP", ChatFormatting.GRAY)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("your ", ChatFormatting.GRAY),
                            MenuIcons.text("Pets ", ChatFormatting.YELLOW),
                            MenuIcons.text("gain. The more XP they", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("gain, the faster they level up!", ChatFormatting.GRAY)
            );
            case HEAT_RESISTANCE -> List.of(
                    MenuIcons.plain("Heat Resistance increases the", ChatFormatting.GRAY),
                    MenuIcons.plain("amount of time you can spend in hot", ChatFormatting.GRAY),
                    MenuIcons.plain("environments.", ChatFormatting.GRAY)
            );
            case COLD_RESISTANCE -> List.of(
                    MenuIcons.plain("Cold Resistance increases the", ChatFormatting.GRAY),
                    MenuIcons.plain("amount of time you can spend in cold", ChatFormatting.GRAY),
                    MenuIcons.plain("environments.", ChatFormatting.GRAY)
            );
            case RESPIRATION -> List.of(
                    MenuIcons.plain("Extends underwater breathing time.", ChatFormatting.GRAY)
            );
            case PRESSURE_RESISTANCE -> List.of(
                    MenuIcons.plain("Pressure Resistance reduces the", ChatFormatting.GRAY),
                    MenuIcons.plain("effects of Pressure when diving.", ChatFormatting.GRAY)
            );
            case FEAR -> List.of(
                    MenuIcons.plain("Makes Primal Fears spawn more", ChatFormatting.GRAY),
                    MenuIcons.plain("often and reduces damage taken", ChatFormatting.GRAY),
                    MenuIcons.plain("from Primal Fears.", ChatFormatting.GRAY)
            );
            case TRACKING -> List.of(
                    MenuIcons.plain("Increases your chances of finding", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text(SkyblockIcons.TRACKING + " Elusive ", ChatFormatting.LIGHT_PURPLE),
                            MenuIcons.text("mobs while doing certain", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("activities.", ChatFormatting.GRAY)
            );
            case PULL -> List.of(
                    MenuIcons.plain("Pull dictates both which fish you're", ChatFormatting.GRAY),
                    MenuIcons.plain("able to grab and how long it takes", ChatFormatting.GRAY),
                    MenuIcons.plain("using a fishing net.", ChatFormatting.GRAY)
            );
            case HUNTING_FORTUNE -> List.of(
                    MenuIcons.plain("Hunting Fortune is the chance to get", ChatFormatting.GRAY),
                    MenuIcons.plain("multiple shards from a Hunt, such as", ChatFormatting.GRAY),
                    MenuIcons.plain("charming a monster, and using", ChatFormatting.GRAY),
                    MenuIcons.plain("Hunting Tools.", ChatFormatting.GRAY)
            );
            case CHARM_CHANCE -> List.of(
                    MenuIcons.plain("Charm Chance is the chance you", ChatFormatting.GRAY),
                    MenuIcons.plain("have to charm mobs you kill. Charmed", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("mobs will drop their ", ChatFormatting.GRAY),
                            MenuIcons.text("Attribute Shard", ChatFormatting.BLUE),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case COMBAT_WISDOM, FARMING_WISDOM, FISHING_WISDOM, MINING_WISDOM,
                 FORAGING_WISDOM, ENCHANTING_WISDOM, ALCHEMY_WISDOM, CARPENTRY_WISDOM,
                 RUNECRAFTING_WISDOM, TAMING_WISDOM, SOCIAL_WISDOM, HUNTING_WISDOM -> {
                String skillName = stat.getDisplayName().replace(" Wisdom", "");
                yield List.of(
                        MenuIcons.plain(stat.getDisplayName() + " increases how much", ChatFormatting.GRAY),
                        MenuIcons.plain(skillName + " Skill XP that you gain.", ChatFormatting.GRAY)
                );
            }
            default -> List.of();
        };
    }

    private static List<Component> subFortuneDesc(String target, ChatFormatting targetColor, String baseName) {
        return List.of(
                MenuIcons.plain("Increases the chance to gain", ChatFormatting.GRAY),
                MenuIcons.line(
                        MenuIcons.text("multiple drops from ", ChatFormatting.GRAY),
                        MenuIcons.text(target, targetColor),
                        MenuIcons.text(". This", ChatFormatting.GRAY)
                ),
                MenuIcons.line(
                        MenuIcons.text("chance is added on top of your ", ChatFormatting.GRAY),
                        MenuIcons.text(baseName, ChatFormatting.GOLD),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )
        );
    }

    private static List<Component> statDerivedDetails(Stat stat, StatPipeline.DetailedStats detailed) {
        StatBlock stats = detailed.stats();
        double val = stats.get(stat);
        return switch (stat) {
            case DEFENSE -> {
                double hp = stats.get(Stat.HEALTH);
                double drPct = (val / (val + 100.0)) * 100.0;
                double ehp = hp * (1.0 + val / 100.0);
                yield List.of(
                        MenuIcons.kv("Damage Reduction", String.format(Locale.ROOT, "%.1f%%", drPct), ChatFormatting.GREEN),
                        MenuIcons.kv("Effective Health", String.format(Locale.ROOT, "%,.0f%s", ehp, SkyblockIcons.HEALTH), ChatFormatting.RED)
                );
            }
            case TRUE_DEFENSE -> {
                double trueDrPct = (val / (val + 100.0)) * 100.0;
                yield List.of(MenuIcons.kv("Damage Reduction", String.format(Locale.ROOT, "%.1f%%", trueDrPct), ChatFormatting.WHITE));
            }
            case STRENGTH -> List.of(
                    MenuIcons.kv("Damage Multiplier", String.format(Locale.ROOT, "%.1fx", 1.0 + val / 100.0), ChatFormatting.RED)
            );
            case CRIT_DAMAGE -> List.of(
                    MenuIcons.kv("Damage Multiplier", String.format(Locale.ROOT, "%.1fx", 1.0 + val / 100.0), ChatFormatting.BLUE),
                    MenuIcons.kv("Critical Chance", MenuIcons.formatStatValue(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)), ChatFormatting.BLUE)
            );
            case BONUS_ATTACK_SPEED -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("You now attack ", ChatFormatting.GRAY),
                            MenuIcons.text(MenuIcons.formatStatNumber(Math.max(0.0, val)) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("faster!", ChatFormatting.GRAY)
                    )
            );
            case FEROCITY -> {
                int baseStrikes = (int) Math.floor(Math.max(0.0, val) / 100.0);
                double remFero = Math.max(0.0, val) - (baseStrikes * 100.0);
                yield List.of(
                        MenuIcons.kv("Base extra strikes", Integer.toString(baseStrikes), ChatFormatting.RED),
                        MenuIcons.kv("Chance for 1 more", MenuIcons.formatStatNumber(remFero) + "%", ChatFormatting.RED)
                );
            }
            case SWING_RANGE -> {
                if (Math.abs(val - 3.0) < 1e-6) {
                    yield List.of(MenuIcons.plain("Your swing range isn't modified.", ChatFormatting.DARK_GRAY));
                }
                double delta = val - 3.0;
                String sign = delta >= 0.0 ? "+" : "";
                yield List.of(MenuIcons.kv("Swing Range Bonus", sign + MenuIcons.formatStatNumber(delta), ChatFormatting.YELLOW));
            }
            case INTELLIGENCE -> {
                int manaPool = catgirlclaude.slayersim.stats.PlayerVitals.computeMaxMana(val);
                yield List.of(
                        MenuIcons.kv("Magic Damage", "+" + MenuIcons.formatStatNumber(val) + "%", ChatFormatting.AQUA),
                        MenuIcons.kv("Mana Pool", String.format(Locale.ROOT, "%,d", manaPool), ChatFormatting.AQUA)
                );
            }
            case ABILITY_DAMAGE -> List.of(
                    MenuIcons.kv("Damage Multiplier", String.format(Locale.ROOT, "%.1fx", 1.0 + val / 100.0), ChatFormatting.RED)
            );
            case HEALTH_REGEN -> {
                double hp = stats.get(Stat.HEALTH);
                double avgHpPerSec = (0.01 * hp + 1.5) * (val / 100.0);
                yield List.of(
                        MenuIcons.line(
                                MenuIcons.text("Base regen ticks: ", ChatFormatting.GRAY),
                                MenuIcons.text("1% ", ChatFormatting.RED),
                                MenuIcons.text("of Max ", ChatFormatting.GRAY),
                                MenuIcons.text(SkyblockIcons.HEALTH + " ", ChatFormatting.RED),
                                MenuIcons.text("+ ", ChatFormatting.GRAY),
                                MenuIcons.text("1.5" + SkyblockIcons.HEALTH, ChatFormatting.RED)
                        ),
                        MenuIcons.kv("Regen interval", "Every 1 seconds", ChatFormatting.GREEN),
                        MenuIcons.kv("Health Regen", String.format(Locale.ROOT, "%.1fx", val / 100.0), ChatFormatting.DARK_RED),
                        Component.empty(),
                        MenuIcons.kv("Max Health", MenuIcons.formatStatNumber(hp) + SkyblockIcons.HEALTH, ChatFormatting.RED),
                        MenuIcons.kv("Avg HP/s", String.format(Locale.ROOT, "+%.1f%s", avgHpPerSec, SkyblockIcons.HEALTH), ChatFormatting.GREEN)
                );
            }
            case VITALITY -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("You will regenerate ", ChatFormatting.GRAY),
                            MenuIcons.text(String.format(Locale.ROOT, "%.1f%s Vitality ", val / 20.0, Stat.VITALITY.getIcon()), ChatFormatting.DARK_RED),
                            MenuIcons.text("per second.", ChatFormatting.GRAY)
                    )
            );
            case MENDING -> List.of(
                    MenuIcons.plain("All heals you cast on other players", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("are multiplied by ", ChatFormatting.GRAY),
                            MenuIcons.text(String.format(Locale.ROOT, "%.2fx", val / 100.0), ChatFormatting.GREEN),
                            MenuIcons.text(".", ChatFormatting.GRAY)
                    )
            );
            case MINING_SPREAD, GEMSTONE_SPREAD -> fortuneComponentLines(val, "blocks", true);
            case PRISTINE -> val > 0.0
                    ? List.of(MenuIcons.kv("Chance", MenuIcons.formatStatNumber(val) + "%", ChatFormatting.GREEN))
                    : List.of();
            case MINING_FORTUNE, FARMING_FORTUNE, FORAGING_FORTUNE, HUNTING_FORTUNE ->
                    fortuneComponentLines(val, "drops", false);
            case ORE_FORTUNE, BLOCK_FORTUNE, DWARVEN_METAL_FORTUNE, GEMSTONE_FORTUNE ->
                    subFortuneDetails(val, stats.get(Stat.MINING_FORTUNE), SkyblockIcons.MINING_FORTUNE);
            case WHEAT_FORTUNE, CARROT_FORTUNE, POTATO_FORTUNE, PUMPKIN_FORTUNE,
                 SUGAR_CANE_FORTUNE, MELON_SLICE_FORTUNE, CACTUS_FORTUNE, COCOA_BEANS_FORTUNE,
                 MUSHROOM_FORTUNE, NETHER_WART_FORTUNE, SUNFLOWER_FORTUNE, MOONFLOWER_FORTUNE, WILD_ROSE_FORTUNE ->
                    subFortuneDetails(val, stats.get(Stat.FARMING_FORTUNE), SkyblockIcons.FARMING_FORTUNE);
            case FIG_FORTUNE, MANGROVE_FORTUNE, HELIX_FORTUNE ->
                    subFortuneDetails(val, stats.get(Stat.FORAGING_FORTUNE), SkyblockIcons.FORAGING_FORTUNE);
            case BONUS_PEST_CHANCE -> bonusPestLines(val);
            case FISHING_SPEED -> List.of(
                    MenuIcons.plain("The cap changes on some islands!", ChatFormatting.GRAY),
                    Component.empty(),
                    MenuIcons.line(MenuIcons.text("The Hub ", ChatFormatting.GREEN), MenuIcons.text("cap: ", ChatFormatting.GRAY), MenuIcons.text("100" + SkyblockIcons.FISHING_SPEED, ChatFormatting.AQUA)),
                    MenuIcons.line(MenuIcons.text("Backwater Bayou ", ChatFormatting.DARK_GREEN), MenuIcons.text("cap: ", ChatFormatting.GRAY), MenuIcons.text("200" + SkyblockIcons.FISHING_SPEED, ChatFormatting.AQUA)),
                    MenuIcons.line(MenuIcons.text("Lotus Atoll ", ChatFormatting.DARK_AQUA), MenuIcons.text("cap: ", ChatFormatting.GRAY), MenuIcons.text("250" + SkyblockIcons.FISHING_SPEED, ChatFormatting.AQUA)),
                    MenuIcons.line(MenuIcons.text("Crimson Isle ", ChatFormatting.RED), MenuIcons.text("cap: ", ChatFormatting.GRAY), MenuIcons.text("350" + SkyblockIcons.FISHING_SPEED, ChatFormatting.AQUA)),
                    MenuIcons.line(MenuIcons.text("The cap is ", ChatFormatting.GRAY), MenuIcons.text("300" + SkyblockIcons.FISHING_SPEED + " ", ChatFormatting.AQUA), MenuIcons.text("everywhere else!", ChatFormatting.GRAY))
            );
            case SPEED -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("You are ", ChatFormatting.GRAY),
                            MenuIcons.text(MenuIcons.formatStatNumber(Math.max(0.0, val - 100.0)) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("faster!", ChatFormatting.GRAY)
                    )
            );
            case PET_GROWTH -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("Your ", ChatFormatting.GRAY),
                            MenuIcons.text("Pets ", ChatFormatting.YELLOW),
                            MenuIcons.text("gain ", ChatFormatting.GRAY),
                            MenuIcons.text(MenuIcons.formatStatNumber(val) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("more XP!", ChatFormatting.GRAY)
                    )
            );
            case PRESSURE_RESISTANCE -> List.of(
                    MenuIcons.plain("You will start feeling the effects of", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("pressure only ", ChatFormatting.GRAY),
                            MenuIcons.text(Math.round(val * 0.2) + " ", ChatFormatting.BLUE),
                            MenuIcons.text("blocks under", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("water.", ChatFormatting.GRAY),
                    MenuIcons.line(
                            MenuIcons.text("Pressure will also build up ", ChatFormatting.GRAY),
                            MenuIcons.text(MenuIcons.formatStatNumber(val) + "% ", ChatFormatting.BLUE),
                            MenuIcons.text("slower.", ChatFormatting.GRAY)
                    )
            );
            case TRACKING -> List.of(
                    MenuIcons.line(
                            MenuIcons.text("You are ", ChatFormatting.GRAY),
                            MenuIcons.text(MenuIcons.formatStatNumber(val) + "% ", ChatFormatting.GREEN),
                            MenuIcons.text("more likely to find ", ChatFormatting.GRAY),
                            MenuIcons.text(SkyblockIcons.TRACKING, ChatFormatting.LIGHT_PURPLE)
                    ),
                    MenuIcons.line(
                            MenuIcons.text("Elusive ", ChatFormatting.LIGHT_PURPLE),
                            MenuIcons.text("mobs.", ChatFormatting.GRAY)
                    )
            );
            case COMBAT_WISDOM, FARMING_WISDOM, FISHING_WISDOM, MINING_WISDOM,
                 FORAGING_WISDOM, ENCHANTING_WISDOM, ALCHEMY_WISDOM, CARPENTRY_WISDOM,
                 RUNECRAFTING_WISDOM, TAMING_WISDOM, SOCIAL_WISDOM, HUNTING_WISDOM -> List.of(
                    MenuIcons.kv("XP Multiplier", MenuIcons.formatStatNumber(1.0 + val / 100.0) + "x", ChatFormatting.DARK_AQUA)
            );
            default -> List.of();
        };
    }

    private static List<Component> subFortuneDetails(double subVal, double baseVal, String icon) {
        double total = subVal + baseVal;
        List<Component> out = new ArrayList<>();
        out.add(MenuIcons.kv("Total Fortune", "+" + MenuIcons.formatStatNumber(total) + icon, ChatFormatting.GOLD));
        if (total > 1e-9) {
            out.add(Component.empty());
            out.addAll(fortuneComponentLines(total, "drops", false));
        }
        return out;
    }

    private static List<Component> fortuneComponentLines(double value, String unit, boolean isSpread) {
        List<String> plainLines = StatsBreakdownModel.formatFortuneOrSpreadLines(value, unit, isSpread);
        if (plainLines.isEmpty()) {
            return List.of();
        }
        List<Component> out = new ArrayList<>(plainLines.size());
        if (value >= 300.0) {
            int guaranteed = (int) Math.floor(value / 100.0);
            double rem = value - guaranteed * 100.0;
            out.add(MenuIcons.kv("Bonus " + unit, "+" + guaranteed + "!", ChatFormatting.GOLD));
            if (rem > 1e-6) {
                out.add(MenuIcons.kv("Chance for 1 more", String.format(Locale.ROOT, "%.0f%%", rem), ChatFormatting.GOLD));
            }
        } else if (value >= 200.0) {
            double rem = value - 200.0;
            out.add(MenuIcons.line(MenuIcons.text("Chance for ", ChatFormatting.GRAY), MenuIcons.text("triple ", ChatFormatting.GOLD), MenuIcons.text(unit + ": ", ChatFormatting.GRAY), MenuIcons.text("100%", ChatFormatting.GREEN)));
            if (rem > 1e-6) {
                out.add(MenuIcons.line(MenuIcons.text("Chance for ", ChatFormatting.GRAY), MenuIcons.text("quadruple ", ChatFormatting.DARK_PURPLE), MenuIcons.text(unit + ": ", ChatFormatting.GRAY), MenuIcons.text(MenuIcons.formatStatNumber(rem) + "%", ChatFormatting.GREEN)));
            }
        } else if (value >= 100.0) {
            double rem = value - 100.0;
            out.add(MenuIcons.line(MenuIcons.text("Chance for ", ChatFormatting.GRAY), MenuIcons.text("double ", ChatFormatting.GREEN), MenuIcons.text(unit + ": ", ChatFormatting.GRAY), MenuIcons.text("100%", ChatFormatting.GREEN)));
            if (rem > 1e-6) {
                out.add(MenuIcons.line(MenuIcons.text("Chance for ", ChatFormatting.GRAY), MenuIcons.text("triple ", ChatFormatting.GOLD), MenuIcons.text(unit + ": ", ChatFormatting.GRAY), MenuIcons.text(MenuIcons.formatStatNumber(rem) + "%", ChatFormatting.GREEN)));
            }
        } else {
            out.add(MenuIcons.line(MenuIcons.text("Chance for ", ChatFormatting.GRAY), MenuIcons.text("double ", ChatFormatting.GREEN), MenuIcons.text(unit + ": ", ChatFormatting.GRAY), MenuIcons.text(MenuIcons.formatStatNumber(value) + "%", ChatFormatting.GREEN)));
        }
        return out;
    }

    private static List<Component> bonusPestLines(double value) {
        if (value <= 1e-9) {
            return List.of();
        }
        if (value < 100.0) {
            return List.of(MenuIcons.line(
                    MenuIcons.text("Chance for ", ChatFormatting.GRAY),
                    MenuIcons.text("1 ", ChatFormatting.GREEN),
                    MenuIcons.text("bonus pest: ", ChatFormatting.GRAY),
                    MenuIcons.text(MenuIcons.formatStatNumber(value) + "%", ChatFormatting.GREEN)
            ));
        }
        int guaranteed = (int) Math.floor(value / 100.0);
        double rem = value - guaranteed * 100.0;
        List<Component> out = new ArrayList<>(2);
        out.add(MenuIcons.line(
                MenuIcons.text("Chance for ", ChatFormatting.GRAY),
                MenuIcons.text(Integer.toString(guaranteed) + " ", ChatFormatting.GOLD),
                MenuIcons.text("bonus pests: ", ChatFormatting.GRAY),
                MenuIcons.text("100%", ChatFormatting.GREEN)
        ));
        if (rem > 1e-6) {
            out.add(MenuIcons.line(
                    MenuIcons.text("Chance for ", ChatFormatting.GRAY),
                    MenuIcons.text(Integer.toString(guaranteed + 1) + " ", ChatFormatting.DARK_PURPLE),
                    MenuIcons.text("bonus pests: ", ChatFormatting.GRAY),
                    MenuIcons.text(MenuIcons.formatStatNumber(rem) + "%", ChatFormatting.GREEN)
            ));
        }
        return out;
    }

    private static ItemStack createStatBaseItem(Stat stat, Component name, List<Component> lore) {
        return switch (stat) {
            case HEALTH -> MenuIcons.button(Items.GOLDEN_APPLE, name, lore);
            case DEFENSE -> MenuIcons.button(Items.IRON_CHESTPLATE, name, lore);
            case TRUE_DEFENSE -> MenuIcons.button(Items.BONE_MEAL, name, lore);
            case STRENGTH -> MenuIcons.button(Items.BLAZE_POWDER, name, lore);
            case CRIT_CHANCE -> MenuIcons.texturedHead(MenuIcons.TEX_CRIT_CHANCE, name, lore, false);
            case CRIT_DAMAGE -> MenuIcons.texturedHead(MenuIcons.TEX_CRIT_DAMAGE, name, lore, false);
            case BONUS_ATTACK_SPEED -> MenuIcons.button(Items.GOLDEN_AXE, name, lore);
            case FEROCITY -> MenuIcons.button(Items.DYE.red(), name, lore);
            case SWING_RANGE -> MenuIcons.button(Items.STONE_SWORD, name, lore);
            case INTELLIGENCE -> MenuIcons.button(Items.ENCHANTED_BOOK, name, lore);
            case ABILITY_DAMAGE -> MenuIcons.button(Items.BEACON, name, lore);
            case HEALTH_REGEN -> {
                ItemStack potion = MenuIcons.button(Items.POTION, name, lore);
                potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.REGENERATION));
                yield potion;
            }
            case VITALITY -> MenuIcons.button(Items.GLISTERING_MELON_SLICE, name, lore);
            case MENDING -> MenuIcons.button(Items.GHAST_TEAR, name, lore);
            case BREAKING_POWER -> MenuIcons.button(Items.EMERALD, name, lore);
            case MINING_SPEED -> MenuIcons.button(Items.DIAMOND_PICKAXE, name, lore);
            case MINING_SPREAD, GEMSTONE_SPREAD -> MenuIcons.button(Items.GOLDEN_PICKAXE, name, lore);
            case PRISTINE -> MenuIcons.texturedHead(MenuIcons.TEX_STAT_PRISTINE, name, lore, false);
            case MINING_FORTUNE, ORE_FORTUNE, BLOCK_FORTUNE, DWARVEN_METAL_FORTUNE, GEMSTONE_FORTUNE ->
                    MenuIcons.texturedHead(MenuIcons.TEX_STAT_MINING_FORTUNE, name, lore, false);
            case BONUS_PEST_CHANCE -> MenuIcons.button(Items.DIRT, name, lore);
            case OVERBLOOM -> MenuIcons.button(Items.CACTUS_FLOWER, name, lore);
            case FARMING_FORTUNE -> MenuIcons.texturedHead(MenuIcons.TEX_STAT_FARMING_FORTUNE, name, lore, false);
            case WHEAT_FORTUNE -> MenuIcons.button(Items.WHEAT, name, lore);
            case CARROT_FORTUNE -> MenuIcons.button(Items.CARROT, name, lore);
            case POTATO_FORTUNE -> MenuIcons.button(Items.POTATO, name, lore);
            case PUMPKIN_FORTUNE -> MenuIcons.button(Items.CARVED_PUMPKIN, name, lore);
            case SUGAR_CANE_FORTUNE -> MenuIcons.button(Items.SUGAR_CANE, name, lore);
            case MELON_SLICE_FORTUNE -> MenuIcons.button(Items.MELON_SLICE, name, lore);
            case CACTUS_FORTUNE -> MenuIcons.button(Items.CACTUS, name, lore);
            case COCOA_BEANS_FORTUNE -> MenuIcons.button(Items.COCOA_BEANS, name, lore);
            case MUSHROOM_FORTUNE -> MenuIcons.button(Items.RED_MUSHROOM, name, lore);
            case NETHER_WART_FORTUNE -> MenuIcons.button(Items.NETHER_WART, name, lore);
            case SUNFLOWER_FORTUNE -> MenuIcons.button(Items.SUNFLOWER, name, lore);
            case MOONFLOWER_FORTUNE -> MenuIcons.button(Items.BLUE_ORCHID, name, lore);
            case WILD_ROSE_FORTUNE -> MenuIcons.button(Items.ROSE_BUSH, name, lore);
            case SWEEP -> MenuIcons.button(Items.DIAMOND_AXE, name, lore);
            case FORAGING_FORTUNE -> MenuIcons.texturedHead(MenuIcons.TEX_STAT_FORAGING_FORTUNE, name, lore, false);
            case FIG_FORTUNE -> MenuIcons.withItemModel(MenuIcons.button(Items.PAPER, name, lore), "minecraft:stripped_spruce_log");
            case MANGROVE_FORTUNE -> MenuIcons.withItemModel(MenuIcons.button(Items.PAPER, name, lore), "minecraft:mangrove_log");
            case HELIX_FORTUNE -> MenuIcons.withItemModel(MenuIcons.button(Items.PAPER, name, lore), "minecraft:stripped_mangrove_wood");
            case TIMBER -> MenuIcons.withItemModel(MenuIcons.button(Items.PAPER, name, lore), "minecraft:netherite_axe");
            case FISHING_SPEED -> MenuIcons.button(Items.FISHING_ROD, name, lore);
            case SEA_CREATURE_CHANCE -> MenuIcons.button(Items.PRISMARINE_CRYSTALS, name, lore);
            case DOUBLE_HOOK_CHANCE -> MenuIcons.button(Items.COOKED_COD, name, lore);
            case TROPHY_CHANCE -> MenuIcons.texturedHead(MenuIcons.TEX_STAT_TROPHY_CHANCE, name, lore, false);
            case TREASURE_CHANCE -> MenuIcons.button(Items.CHEST, name, lore);
            case SPEED -> MenuIcons.button(Items.SUGAR, name, lore);
            case MAGIC_FIND -> MenuIcons.button(Items.STICK, name, lore);
            case PET_GROWTH -> MenuIcons.texturedHead(MenuIcons.TEX_STAT_PET_GROWTH, name, lore, false);
            case HEAT_RESISTANCE -> MenuIcons.button(Items.LAVA_BUCKET, name, lore);
            case COLD_RESISTANCE -> MenuIcons.button(Items.ICE, name, lore);
            case RESPIRATION -> MenuIcons.button(Items.GLASS_BOTTLE, name, lore);
            case PRESSURE_RESISTANCE -> MenuIcons.button(Items.POTION, name, lore);
            case FEAR -> MenuIcons.button(Items.CAULDRON, name, lore);
            case TRACKING -> MenuIcons.button(Items.COMPASS, name, lore);
            case PULL -> MenuIcons.button(Items.COBWEB, name, lore);
            case HUNTING_FORTUNE -> MenuIcons.button(Items.PRISMARINE_SHARD, name, lore);
            case CHARM_CHANCE -> MenuIcons.texturedHead(MenuIcons.TEX_STAT_CHARM_CHANCE, name, lore, false);
            case COMBAT_WISDOM -> MenuIcons.button(Items.STONE_SWORD, name, lore);
            case FARMING_WISDOM -> MenuIcons.button(Items.GOLDEN_HOE, name, lore);
            case FISHING_WISDOM -> MenuIcons.button(Items.FISHING_ROD, name, lore);
            case MINING_WISDOM -> MenuIcons.button(Items.STONE_PICKAXE, name, lore);
            case FORAGING_WISDOM -> MenuIcons.button(Items.JUNGLE_SAPLING, name, lore);
            case ENCHANTING_WISDOM -> MenuIcons.button(Items.ENCHANTING_TABLE, name, lore);
            case ALCHEMY_WISDOM -> MenuIcons.button(Items.BREWING_STAND, name, lore);
            case CARPENTRY_WISDOM -> MenuIcons.button(Items.CRAFTING_TABLE, name, lore);
            case RUNECRAFTING_WISDOM -> MenuIcons.button(Items.MAGMA_CREAM, name, lore);
            case TAMING_WISDOM -> MenuIcons.button(Items.POLAR_BEAR_SPAWN_EGG, name, lore);
            case SOCIAL_WISDOM -> MenuIcons.button(Items.EMERALD, name, lore);
            case HUNTING_WISDOM -> MenuIcons.button(Items.LEAD, name, lore);
            default -> MenuIcons.button(Items.PAPER, name, lore);
        };
    }

    // -------------------------------------------------------------------------
    // Tier 2 Stage Card Builders
    // -------------------------------------------------------------------------

    private static ItemStack buildStageOverviewIcon(
            Stat stat,
            StatPipeline.StatEntry entry,
            StatsBreakdownModel.BreakdownStage stage
    ) {
        List<StatsBreakdownModel.ResolvedEntry> items =
                StatsBreakdownModel.resolveStageEntries(entry, stage, false);
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(stat.getDisplayName() + " Stat", ChatFormatting.DARK_GRAY));

        Item icon = switch (stage) {
            case FLAT -> {
                lore.add(MenuIcons.plain("All of these are summed together", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("into a base amount.", ChatFormatting.GRAY));
                yield Items.PAPER;
            }
            case ADDITIVE -> {
                lore.add(MenuIcons.plain("These stat bonuses are added up", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("and then converted into the", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("(additive) multiplier.", ChatFormatting.GRAY));
                yield Items.BOOK;
            }
            case MULTIPLICATIVE -> {
                lore.add(MenuIcons.plain("These multipliers are multiplied", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("together with each other.", ChatFormatting.GRAY));
                yield Items.ENCHANTED_BOOK;
            }
            case CAP -> Items.LEATHER_HELMET;
        };

        lore.add(Component.empty());
        int shown = Math.min(7, items.size());
        for (int i = 0; i < shown; i++) {
            StatsBreakdownModel.ResolvedEntry e = items.get(i);
            lore.add(MenuIcons.line(
                    MenuIcons.text(" " + formatStageValue(stat, stage, e.value(), true) + " ", stat.getColor()),
                    MenuIcons.text(e.displayLabel(), ChatFormatting.WHITE)
            ));
        }
        if (items.size() > shown) {
            lore.add(MenuIcons.plain("  And " + (items.size() - shown) + " more...", ChatFormatting.DARK_GRAY));
        }
        lore.add(Component.empty());

        double agg = StatsBreakdownModel.computeAggregate(items, stage);
        switch (stage) {
            case FLAT -> lore.add(MenuIcons.line(
                    MenuIcons.text("Adds up to: ", ChatFormatting.GRAY),
                    MenuIcons.text(formatStageValue(stat, stage, agg, true) + " " + stat.getDisplayName(), stat.getColor())
            ));
            case ADDITIVE -> {
                lore.add(MenuIcons.line(
                        MenuIcons.text("Adds up to: ", ChatFormatting.GRAY),
                        MenuIcons.text(formatStageValue(stat, stage, agg, true), stat.getColor())
                ));
                lore.add(MenuIcons.line(
                        MenuIcons.text("As multiplier: ", ChatFormatting.GRAY),
                        MenuIcons.text(MenuIcons.formatStatNumber(1.0 + agg / 100.0) + "x", stat.getColor())
                ));
                lore.add(MenuIcons.plain("Multiplied with flat!", ChatFormatting.DARK_GRAY));
            }
            case MULTIPLICATIVE -> lore.add(MenuIcons.line(
                    MenuIcons.text("Multiplies to: ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.2fx", agg), stat.getColor())
            ));
            case CAP -> {
            }
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to dig deeper!", ChatFormatting.YELLOW));

        Component title = MenuIcons.text(stat.getIcon() + " " + stage.getTitle(), stat.getColor());
        return MenuIcons.button(icon, title, lore);
    }

    private static ItemStack buildCapStageIcon(Stat stat, StatPipeline.DetailedStats detailed) {
        double cap = StatsBreakdownModel.effectiveCap(stat, detailed);
        String suffix = stat.isPercentage() ? "%" : "";
        Component title = MenuIcons.text(stat.getIcon() + " Cap", stat.getColor());
        List<Component> lore = List.of(
                MenuIcons.plain(stat.getDisplayName() + " Stat", ChatFormatting.DARK_GRAY),
                MenuIcons.plain("There is a " + stat.getDisplayName().toLowerCase(Locale.ROOT) + " limit in SkyBlock!", ChatFormatting.GRAY),
                MenuIcons.plain("Some magic may let you change it!", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.kv("Value", MenuIcons.formatStatNumber(cap) + suffix + stat.getIcon(), stat.getColor())
        );
        ItemStack helmet = MenuIcons.button(Items.LEATHER_HELMET, title, lore);
        helmet.set(DataComponents.DYED_COLOR, new DyedItemColor(StatsBreakdownModel.rgbForFormatting(stat.getColor())));
        return helmet;
    }

    // -------------------------------------------------------------------------
    // Tier 3 & Tier 4 Source Card Rendering
    // -------------------------------------------------------------------------

    private static ItemStack buildGroupedCategoryIcon(
            ServerPlayer player,
            Stat stat,
            StatsBreakdownModel.BreakdownStage stage,
            StatsBreakdownModel.StageCard card
    ) {
        StatModifierCategory modCat = card.groupCategory();
        Component title = MenuIcons.text(stat.getIcon() + " Category: " + modCat.getDisplayName(), stat.getColor());

        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain("Grouped", ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.kv("Value", formatStageValue(stat, stage, card.aggregateValue(), true), stat.getColor()));
        lore.add(Component.empty());

        int shown = Math.min(7, card.items().size());
        for (int i = 0; i < shown; i++) {
            StatsBreakdownModel.ResolvedEntry e = card.items().get(i);
            lore.add(MenuIcons.line(
                    MenuIcons.text(" " + formatStageValue(stat, stage, e.value(), true) + " ", stat.getColor()),
                    MenuIcons.text(e.displayLabel(), ChatFormatting.WHITE)
            ));
        }
        if (card.items().size() > shown) {
            lore.add(MenuIcons.plain("  And " + (card.items().size() - shown) + " more...", ChatFormatting.DARK_GRAY));
        }
        lore.add(Component.empty());
        for (String line : modCat.getDescription()) {
            lore.add(MenuIcons.plain(line, ChatFormatting.DARK_GRAY));
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to dig even deeper!", ChatFormatting.YELLOW));

        Item icon = switch (modCat) {
            case SKILL -> Items.CRAFTING_TABLE;
            case SLAYER -> Items.ENDER_PEARL;
            case ACCESSORY_BAG, THAUMATURGIST_POWER -> Items.PAPER;
            case TUNING_POINTS -> Items.COMPARATOR;
            case ARMOR -> Items.IRON_CHESTPLATE;
            case EQUIPMENT -> Items.DIAMOND_CHESTPLATE;
            case HELD_ITEM -> Items.DIAMOND_SWORD;
            case PET_STATS, PET_ITEM -> Items.BONE;
            case POTION_EFFECT -> Items.POTION;
            case BASIC -> Items.GRASS_BLOCK;
            case REFORGE -> Items.ANVIL;
            case ENCHANTMENT -> Items.ENCHANTED_BOOK;
            case UPGRADE -> Items.BAKED_POTATO;
            case GEMSTONE -> Items.AMETHYST_SHARD;
            case ITEM_ABILITY -> Items.BLAZE_POWDER;
            default -> Items.PAPER;
        };
        return MenuIcons.button(icon, title, lore);
    }

    private static ItemStack buildResolvedEntryIcon(
            ServerPlayer player,
            Stat stat,
            StatsBreakdownModel.BreakdownStage stage,
            StatsBreakdownModel.ResolvedEntry entry
    ) {
        Component title = MenuIcons.text(stat.getIcon() + " " + entry.displayLabel(), stat.getColor());
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(entry.category().getDisplayName(), ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.kv("Value", formatStageValue(stat, stage, entry.value(), true), stat.getColor()));

        if (!entry.breakdown().isEmpty()) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Flat Bonuses:", ChatFormatting.GRAY));
            for (StatModifier.SubModifier sub : entry.breakdown()) {
                lore.add(MenuIcons.line(
                        MenuIcons.text(" " + formatStageValue(stat, stage, sub.value(), true) + " ", stat.getColor()),
                        MenuIcons.text(sub.label(), ChatFormatting.WHITE)
                ));
            }
        }

        if (entry.flattenedFromName() != null) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Modifier flattened from:", ChatFormatting.GRAY));
            ChatFormatting parentCol = entry.flattenedFromColor() != null ? entry.flattenedFromColor() : ChatFormatting.WHITE;
            lore.add(MenuIcons.plain(entry.flattenedFromName(), parentCol));
        }

        lore.add(Component.empty());
        for (String line : entry.category().getDescription()) {
            lore.add(MenuIcons.plain(line, ChatFormatting.DARK_GRAY));
        }

        return resolveSourceIcon(player, entry, title, lore);
    }

    private static ItemStack resolveSourceIcon(
            ServerPlayer player,
            StatsBreakdownModel.ResolvedEntry entry,
            Component title,
            List<Component> lore
    ) {
        String itemId = entry.itemId();
        if (itemId != null && !itemId.isBlank()) {
            if (itemId.startsWith("PET:")) {
                String petId = itemId.substring("PET:".length());
                String tex = resolvePetTexture(player, petId);
                if (tex != null) {
                    return MenuIcons.texturedHead(tex, title, lore, false);
                }
                return MenuIcons.button(Items.BONE, title, lore);
            }
            if (itemId.startsWith("PET_ITEM:")) {
                String petItemId = itemId.substring("PET_ITEM:".length());
                PetItemType pit = PetItemRegistry.get(petItemId);
                if (pit != null) {
                    if (pit.skullTextureHash() != null && !pit.skullTextureHash().isBlank()) {
                        return MenuIcons.texturedHead(pit.skullTextureHash(), title, lore, pit.glint());
                    }
                    return MenuIcons.button(pit.vanillaItem(), title, lore, pit.glint());
                }
            }
            if (itemId.startsWith("POTION:")) {
                SkyblockPotionEffect pe = SkyblockPotionEffect.fromId(itemId.substring("POTION:".length()));
                if (pe != null) {
                    return MenuIcons.coloredPotion(pe.getPotionColorRgb(), title, lore, false);
                }
            }
            SkyblockItem sbItem = ItemRegistry.get(itemId);
            if (sbItem != null) {
                return buildIconFromSkyblockItem(sbItem, title, lore);
            }
        }

        String labelLower = entry.displayLabel().toLowerCase(Locale.ROOT);
        return switch (entry.category()) {
            case INNATE -> MenuIcons.button(Items.NETHER_STAR, title, lore);
            case SKYBLOCK_LEVELS -> MenuIcons.texturedHead(MenuIcons.TEX_SKYBLOCK_LEVEL, title, lore, false);
            case SKILL -> resolveSkillIcon(labelLower, title, lore);
            case SLAYER -> resolveSlayerIcon(labelLower, title, lore);
            case THAUMATURGIST_POWER -> MenuIcons.button(Items.PAPER, title, lore);
            case TUNING_POINTS -> MenuIcons.button(Items.COMPARATOR, title, lore);
            case POTION_EFFECT -> {
                if (labelLower.contains("god potion")) {
                    yield MenuIcons.texturedHead(MenuIcons.TEX_GOD_POTION, title, lore, false);
                }
                yield MenuIcons.button(Items.POTION, title, lore);
            }
            case PET_STATS -> MenuIcons.button(Items.BONE, title, lore);
            case PET_ITEM -> MenuIcons.button(Items.NAME_TAG, title, lore);
            case GEMSTONE -> MenuIcons.button(Items.AMETHYST_SHARD, title, lore);
            case ENCHANTMENT -> MenuIcons.button(Items.ENCHANTED_BOOK, title, lore);
            case REFORGE -> MenuIcons.button(Items.ANVIL, title, lore);
            case UPGRADE -> MenuIcons.button(Items.BAKED_POTATO, title, lore);
            case ITEM_ABILITY -> MenuIcons.button(Items.BLAZE_POWDER, title, lore);
            default -> MenuIcons.button(Items.PAPER, title, lore);
        };
    }

    private static ItemStack buildIconFromSkyblockItem(SkyblockItem item, Component title, List<Component> lore) {
        ItemStack stack = item.createItemStack();
        stack.set(DataComponents.CUSTOM_NAME, title);
        stack.set(DataComponents.LORE, new ItemLore(lore));
        stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.POTION_CONTENTS, true)
                .withHidden(DataComponents.UNBREAKABLE, true));
        return stack;
    }

    private static String resolvePetTexture(ServerPlayer player, String petId) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        Optional<PetStorage.PetRecord> active = profile.getPetStorage().getActivePet();
        if (active.isPresent() && petId.equalsIgnoreCase(active.get().petTypeId())) {
            return PetsGui.textureHash(active.get());
        }
        PetType type = PetRegistry.get(petId);
        return type != null ? type.textureHash() : null;
    }

    private static ItemStack resolveSkillIcon(String labelLower, Component title, List<Component> lore) {
        if (labelLower.contains("farming")) return MenuIcons.button(Items.GOLDEN_HOE, title, lore);
        if (labelLower.contains("fishing")) return MenuIcons.button(Items.FISHING_ROD, title, lore);
        if (labelLower.contains("combat")) return MenuIcons.button(Items.STONE_SWORD, title, lore);
        if (labelLower.contains("mining")) return MenuIcons.button(Items.STONE_PICKAXE, title, lore);
        if (labelLower.contains("foraging")) return MenuIcons.button(Items.JUNGLE_SAPLING, title, lore);
        if (labelLower.contains("enchanting")) return MenuIcons.button(Items.ENCHANTING_TABLE, title, lore);
        if (labelLower.contains("alchemy")) return MenuIcons.button(Items.BREWING_STAND, title, lore);
        if (labelLower.contains("carpentry")) return MenuIcons.button(Items.CRAFTING_TABLE, title, lore);
        if (labelLower.contains("runecrafting")) return MenuIcons.button(Items.MAGMA_CREAM, title, lore);
        if (labelLower.contains("taming")) return MenuIcons.button(Items.POLAR_BEAR_SPAWN_EGG, title, lore);
        if (labelLower.contains("social")) return MenuIcons.button(Items.EMERALD, title, lore);
        if (labelLower.contains("hunting")) return MenuIcons.button(Items.LEAD, title, lore);
        if (labelLower.contains("dungeoneering")) return MenuIcons.texturedHead(MenuIcons.TEX_DUNGEONEERING, title, lore, false);
        return MenuIcons.button(Items.EXPERIENCE_BOTTLE, title, lore);
    }

    private static ItemStack resolveSlayerIcon(String labelLower, Component title, List<Component> lore) {
        if (labelLower.contains("revenant")) return MenuIcons.button(Items.ROTTEN_FLESH, title, lore);
        if (labelLower.contains("tarantula")) return MenuIcons.button(Items.STRING, title, lore);
        if (labelLower.contains("sven")) return MenuIcons.button(Items.MUTTON, title, lore);
        if (labelLower.contains("voidgloom")) return MenuIcons.button(Items.ENDER_PEARL, title, lore);
        if (labelLower.contains("inferno")) return MenuIcons.button(Items.BLAZE_POWDER, title, lore);
        return MenuIcons.button(Items.REDSTONE, title, lore);
    }

    private static String formatStageValue(
            Stat stat,
            StatsBreakdownModel.BreakdownStage stage,
            double value,
            boolean includeStatIcon
    ) {
        return switch (stage) {
            case FLAT -> {
                String sign = value >= 0.0 ? "+" : "";
                String suffix = stat.isPercentage() ? "%" : "";
                yield sign + MenuIcons.formatStatNumber(value) + suffix + (includeStatIcon ? stat.getIcon() : "");
            }
            case ADDITIVE -> {
                String sign = value >= 0.0 ? "+" : "";
                yield sign + MenuIcons.formatStatNumber(value) + "%";
            }
            case MULTIPLICATIVE -> String.format(Locale.ROOT, "%.2fx", value);
            case CAP -> MenuIcons.formatStatNumber(value) + (includeStatIcon ? stat.getIcon() : "");
        };
    }
}
