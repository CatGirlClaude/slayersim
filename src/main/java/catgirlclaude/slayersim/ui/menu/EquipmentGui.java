package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 1:1 Hypixel SkyBlock "Stats &amp; Equipment" menu (6x9) matching {@code reference/guis/004_stats_equipment.md}
 * plus the "Your Stats Breakdown" drill-down view matching {@code reference/guis/006_your_stats_breakdown.md}.
 */
public final class EquipmentGui {

    private static final String[] ARMOR_LABELS = {"Helmet", "Chestplate", "Leggings", "Boots"};

    private EquipmentGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        EquipmentStorage eq = profile.getEquipmentStorage();
        StatBlock stats = StatPipeline.getStats(player);

        ServerGui gui = new ServerGui(6, Component.literal("Stats & Equipment"));

        // Slot 2: SkyBlock Menu shortcut (matching 004_stats_equipment.md)
        gui.setSlot(2, MenuIcons.button(
                Items.NETHER_STAR,
                MenuIcons.line(
                        MenuIcons.text("SkyBlock Menu ", ChatFormatting.GREEN),
                        MenuIcons.text("(Click)", ChatFormatting.GRAY)
                ),
                List.of(
                        MenuIcons.plain("View all of your SkyBlock progress,", ChatFormatting.GRAY),
                        MenuIcons.plain("including your Skills, Collections,", ChatFormatting.GRAY),
                        MenuIcons.plain("Recipes, and more!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> SkyblockMenuGui.open(p));

        // Column 1 (slots 10, 19, 28, 37): Equipment slots (Necklace, Cloak, Belt, Gloves)
        EquipmentStorage.EquipmentSlotType[] eqTypes = EquipmentStorage.EquipmentSlotType.values();
        for (int i = 0; i < eqTypes.length; i++) {
            EquipmentStorage.EquipmentSlotType eqType = eqTypes[i];
            ItemStack equipped = eq.getEquipment(eqType);
            int row = 1 + i;
            if (equipped.isEmpty()) {
                gui.setSlot(row, 1, MenuIcons.button(
                        Items.STAINED_GLASS_PANE.lightGray(),
                        "Empty Equipment Slot",
                        ChatFormatting.GRAY,
                        List.of(
                                MenuIcons.plain("> " + eqType.getDisplayName(), ChatFormatting.DARK_GRAY),
                                Component.empty(),
                                MenuIcons.plain("Click a " + eqType.getDisplayName() + " in your", ChatFormatting.GRAY),
                                MenuIcons.plain("inventory to equip!", ChatFormatting.GRAY)
                        )
                ));
            } else {
                if (ItemLoreBuilder.syncRequirementLore(equipped, profile)) {
                    profile.markDirty();
                }
                gui.setSlot(row, 1, equipped.copy(), (p, s, a) -> {
                    ItemStack removed = eq.getEquipment(eqType).copy();
                    eq.setEquipment(eqType, ItemStack.EMPTY);
                    profile.markDirty();
                    if (!p.getInventory().add(removed)) {
                        p.drop(removed, false);
                    }
                    StatPipeline.invalidate(p.getUUID());
                    open(p);
                });
            }
        }

        // Column 2 (slots 11, 20, 29, 38): Armor pieces (Helmet, Chestplate, Leggings, Boots)
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            EquipmentSlot armorSlot = EquipmentStorage.ARMOR_SLOTS[i];
            ItemStack worn = player.getItemBySlot(armorSlot);
            if (worn.isEmpty()) {
                gui.setSlot(1 + i, 2, MenuIcons.button(
                        Items.STAINED_GLASS_PANE.lightGray(),
                        "Empty Armor Slot",
                        ChatFormatting.GRAY,
                        List.of(
                                MenuIcons.plain("> " + ARMOR_LABELS[i], ChatFormatting.DARK_GRAY),
                                Component.empty(),
                                MenuIcons.plain("Equip armor in your inventory", ChatFormatting.GRAY),
                                MenuIcons.plain("or via Armor Sets.", ChatFormatting.GRAY)
                        )
                ));
            } else {
                if (ItemLoreBuilder.syncRequirementLore(worn, profile)) {
                    player.getInventory().setChanged();
                }
                gui.setSlot(1 + i, 2, worn.copy(), (p, s, a) -> {
                    ItemStack removed = p.getItemBySlot(armorSlot).copy();
                    p.setItemSlot(armorSlot, ItemStack.EMPTY);
                    if (!p.getInventory().add(removed)) {
                        p.drop(removed, false);
                    }
                    StatPipeline.invalidate(p.getUUID());
                    open(p);
                });
            }
        }

        // Stats Categories (Cols 5..7, Rows 1..3) matching 004_stats_equipment.md
        int[] categorySlots = {14, 15, 16, 23, 24, 25, 32, 34};
        StatsCategory[] categories = StatsCategory.values();
        for (int i = 0; i < categories.length; i++) {
            StatsCategory cat = categories[i];
            gui.setSlot(categorySlots[i], MenuIcons.button(
                    cat.icon,
                    cat.title,
                    cat.color,
                    buildCategoryLore(cat, stats, true)
            ), (p, s, a) -> openStatsBreakdown(p, cat));
        }

        // Row 5: Slot 47 Active Pet, Slot 48 Go Back, Slot 49 Close, Slot 50 Active Effects, Slot 51 Achievements
        Optional<PetStorage.PetRecord> activePet = profile.getPetStorage().getActivePet();
        if (activePet.isPresent()) {
            PetStorage.PetRecord pet = activePet.get();
            gui.setSlot(47, MenuIcons.texturedHead(
                    PetsGui.textureHash(pet),
                    1,
                    MenuIcons.line(
                            MenuIcons.text("[Lvl " + PetsGui.currentLevel(pet) + "] ", ChatFormatting.GRAY),
                            MenuIcons.text(PetsGui.displayName(pet.petTypeId()), PetsGui.rarityColor(pet.rarity()))
                    ),
                    List.of(
                            MenuIcons.plain("Combat Pet", ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            MenuIcons.bold("MAX LEVEL", ChatFormatting.AQUA),
                            Component.empty(),
                            MenuIcons.plain("Click to open Pets!", ChatFormatting.YELLOW)
                    ),
                    false
            ), (p, s, a) -> PetsGui.open(p));
        } else {
            gui.setSlot(47, MenuIcons.button(
                    Items.STAINED_GLASS_PANE.lightGray(),
                    "No Active Pet",
                    ChatFormatting.GRAY,
                    List.of(
                            MenuIcons.plain("Summon a pet from your Pets menu!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Click to open Pets!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> PetsGui.open(p));
        }

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);

        gui.setSlot(50, MenuIcons.button(
                Items.POTION,
                "Active Effects",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and manage all of your active", ChatFormatting.GRAY),
                        MenuIcons.plain("potion effects and buffs.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Drink Potions or splash them on the", ChatFormatting.GRAY),
                        MenuIcons.plain("ground to buff yourself!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Currently Active", "0", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /effects.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(51, MenuIcons.button(
                Items.DIAMOND,
                "SkyBlock Achievements",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("View the available ", ChatFormatting.GRAY),
                                MenuIcons.text("Hypixel", ChatFormatting.YELLOW)
                        ),
                        MenuIcons.plain("achievements for SkyBlock.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("These achievements reward", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("Achievement Points", ChatFormatting.YELLOW),
                                MenuIcons.text(", which let you", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("unlock rewards on the Hypixel", ChatFormatting.GRAY),
                        MenuIcons.plain("Network.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text("0", ChatFormatting.AQUA),
                                MenuIcons.text("/", ChatFormatting.GRAY),
                                MenuIcons.text("337 ", ChatFormatting.AQUA),
                                MenuIcons.text("(0%)", ChatFormatting.DARK_GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Points: ", ChatFormatting.GRAY),
                                MenuIcons.text("0", ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GRAY),
                                MenuIcons.text("3,125 ", ChatFormatting.YELLOW),
                                MenuIcons.text("(0%)", ChatFormatting.DARK_GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.kv("Legacy Unlocked", "0", ChatFormatting.AQUA),
                        MenuIcons.kv("Legacy Points", "0", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to view achievements!", ChatFormatting.YELLOW)
                )
        ));

        // Click-from-inventory handler to equip Necklace/Cloak/Belt/Gloves
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            ItemDef def = ItemRegistry.resolve(clickedStack);
            if (def == null) {
                return;
            }
            EquipmentStorage.EquipmentSlotType targetType =
                    EquipmentStorage.EquipmentSlotType.fromCategory(def.item().getCategory());
            if (targetType == null) {
                return;
            }
            ItemStack previous = eq.getEquipment(targetType).copy();
            eq.setEquipment(targetType, clickedStack.copy());
            p.getInventory().setItem(invIndex, previous);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            ItemRequirement unmet = def.firstUnmetRequirement(profile);
            if (unmet != null) {
                ItemRequirement.notifyCannotUse(p, unmet);
            }
            open(p);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public enum StatsCategory {
        COMBAT("Combat Stats", Items.STONE_SWORD, ChatFormatting.RED),
        MINING("Mining Stats", Items.STONE_PICKAXE, ChatFormatting.GOLD),
        FARMING("Farming Stats", Items.GOLDEN_HOE, ChatFormatting.GREEN),
        FORAGING("Foraging Stats", Items.JUNGLE_SAPLING, ChatFormatting.DARK_GREEN),
        FISHING("Fishing Stats", Items.FISHING_ROD, ChatFormatting.AQUA),
        MISC("Miscellaneous Stats", Items.CLOCK, ChatFormatting.LIGHT_PURPLE),
        HUNTING("Hunting Stats", Items.LEAD, ChatFormatting.YELLOW),
        WISDOM("Wisdom Stats", Items.BOOK, ChatFormatting.DARK_AQUA);

        final String title;
        final Item icon;
        final ChatFormatting color;

        StatsCategory(String title, Item icon, ChatFormatting color) {
            this.title = title;
            this.icon = icon;
            this.color = color;
        }
    }

    /**
     * 1:1 "Your Stats Breakdown" sub-GUI matching {@code reference/guis/006_your_stats_breakdown.md}.
     */
    public static void openStatsBreakdown(ServerPlayer player, StatsCategory category) {
        StatBlock stats = StatPipeline.getStats(player);
        ServerGui gui = new ServerGui(6, Component.literal("Your Stats Breakdown"));

        gui.setSlot(4, MenuIcons.button(
                category.icon,
                category.title,
                category.color,
                buildCategoryLore(category, stats, false)
        ));

        int[] statGrid = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        List<ItemStack> entries = buildBreakdownEntries(category, stats);
        for (int i = 0; i < entries.size() && i < statGrid.length; i++) {
            gui.setSlot(statGrid[i], entries.get(i));
        }

        // Reference 006 has empty slots in rows 3-4, filled border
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
                        MenuIcons.kv("Show all stats", "Yes", ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ));
        gui.open(player);
    }

    private static List<Component> buildCategoryLore(StatsCategory category, StatBlock stats, boolean includeClickPrompt) {
        List<Component> lore = new java.util.ArrayList<>();
        switch (category) {
            case COMBAT -> {
                lore.add(MenuIcons.plain("Stats that influence how much", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("damage you take and deal when in", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("combat.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.statLine(Stat.HEALTH, stats.get(Stat.HEALTH)));
                lore.add(MenuIcons.statLine(Stat.DEFENSE, stats.get(Stat.DEFENSE)));
                lore.add(MenuIcons.statLine(Stat.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE)));
                lore.add(MenuIcons.statLine(Stat.STRENGTH, stats.get(Stat.STRENGTH)));
                lore.add(MenuIcons.statLine(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)));
                lore.add(MenuIcons.statLine(Stat.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)));
                lore.add(MenuIcons.statLine(Stat.BONUS_ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED)));
                lore.add(MenuIcons.statLine(Stat.FEROCITY, stats.get(Stat.FEROCITY)));
                lore.add(MenuIcons.statLine(Stat.SWING_RANGE, stats.get(Stat.SWING_RANGE)));
                lore.add(MenuIcons.statLine(Stat.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)));
                lore.add(MenuIcons.statLine(Stat.ABILITY_DAMAGE, stats.get(Stat.ABILITY_DAMAGE)));
                lore.add(MenuIcons.statLine(Stat.HEALTH_REGEN, stats.get(Stat.HEALTH_REGEN)));
                lore.add(MenuIcons.statLine(Stat.VITALITY, stats.get(Stat.VITALITY)));
                lore.add(MenuIcons.statLine(Stat.MENDING, stats.get(Stat.MENDING)));
            }
            case MINING -> {
                lore.add(MenuIcons.plain("Stats that influence what you can", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("break, how quickly you can break it,", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("and how many drops you receive", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("when mining.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(rawStatLine(SkyblockIcons.BREAKING_POWER, "Breaking Power", "0", ChatFormatting.DARK_GREEN));
                lore.add(MenuIcons.statLine(Stat.MINING_SPEED, stats.get(Stat.MINING_SPEED)));
                lore.add(rawStatLine(SkyblockIcons.MINING_SPREAD, "Mining Spread", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.GEMSTONE_SPREAD, "Gemstone Spread", "0", ChatFormatting.DARK_AQUA));
                lore.add(MenuIcons.statLine(Stat.PRISTINE, stats.get(Stat.PRISTINE)));
                lore.add(MenuIcons.statLine(Stat.MINING_FORTUNE, stats.get(Stat.MINING_FORTUNE)));
            }
            case FARMING -> {
                lore.add(MenuIcons.plain("Stats that influence how many drops", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("you receive and how many pests", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("spawn when farming.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(rawStatLine(SkyblockIcons.BONUS_PEST_CHANCE, "Bonus Pest Chance", "0%", ChatFormatting.DARK_GREEN));
                lore.add(rawStatLine(SkyblockIcons.OVERBLOOM, "Overbloom", "0", ChatFormatting.GREEN));
                lore.add(MenuIcons.statLine(Stat.FARMING_FORTUNE, stats.get(Stat.FARMING_FORTUNE)));
            }
            case FORAGING -> {
                lore.add(MenuIcons.plain("Stat that includes how many drops", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("you receive when foraging.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(rawStatLine(SkyblockIcons.SWEEP, "Sweep", "0", ChatFormatting.DARK_GREEN));
                lore.add(MenuIcons.statLine(Stat.FORAGING_FORTUNE, stats.get(Stat.FORAGING_FORTUNE)));
                lore.add(rawStatLine(SkyblockIcons.TIMBER, "Timber", "0%", ChatFormatting.DARK_RED));
            }
            case FISHING -> {
                lore.add(MenuIcons.plain("Stats that influence what you catch", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("and how quickly you catch it while", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("fishing.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(rawStatLine(SkyblockIcons.FISHING_SPEED, "Fishing Speed", "0", ChatFormatting.AQUA));
                lore.add(MenuIcons.statLine(Stat.SEA_CREATURE_CHANCE, stats.get(Stat.SEA_CREATURE_CHANCE)));
                lore.add(rawStatLine(SkyblockIcons.DOUBLE_HOOK_CHANCE, "Double Hook Chance", "0%", ChatFormatting.BLUE));
                lore.add(rawStatLine(SkyblockIcons.TROPHY_CHANCE, "Trophy Chance", "0%", ChatFormatting.GOLD));
                lore.add(MenuIcons.statLine(Stat.TREASURE_CHANCE, stats.get(Stat.TREASURE_CHANCE)));
            }
            case MISC -> {
                lore.add(MenuIcons.plain("Stats that augment various aspects", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("of your gameplay.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.statLine(Stat.SPEED, stats.get(Stat.SPEED)));
                lore.add(MenuIcons.statLine(Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND)));
                lore.add(MenuIcons.statLine(Stat.PET_GROWTH, stats.get(Stat.PET_GROWTH)));
                lore.add(MenuIcons.statLine(Stat.HEAT_RESISTANCE, stats.get(Stat.HEAT_RESISTANCE)));
                lore.add(MenuIcons.statLine(Stat.COLD_RESISTANCE, stats.get(Stat.COLD_RESISTANCE)));
                lore.add(MenuIcons.statLine(Stat.RESPIRATION, stats.get(Stat.RESPIRATION)));
                lore.add(MenuIcons.statLine(Stat.PRESSURE_RESISTANCE, stats.get(Stat.PRESSURE_RESISTANCE)));
                lore.add(MenuIcons.statLine(Stat.FEAR, stats.get(Stat.FEAR)));
                lore.add(MenuIcons.statLine(Stat.TRACKING, stats.get(Stat.TRACKING)));
            }
            case HUNTING -> {
                lore.add(MenuIcons.plain("Stats that influence how quickly you", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("hunt mobs and how many shards you", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("get for doing so.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(rawStatLine(SkyblockIcons.PULL, "Pull", "0", ChatFormatting.AQUA));
                lore.add(MenuIcons.statLine(Stat.HUNTING_FORTUNE, stats.get(Stat.HUNTING_FORTUNE)));
                lore.add(MenuIcons.statLine(Stat.CHARM_CHANCE, stats.get(Stat.CHARM_CHANCE)));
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
                lore.add(Component.empty());
                lore.add(MenuIcons.statLine(Stat.COMBAT_WISDOM, stats.get(Stat.COMBAT_WISDOM)));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Farming Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Fishing Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Mining Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Foraging Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Enchanting Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Alchemy Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Carpentry Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Runecrafting Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Taming Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Social Wisdom", "0", ChatFormatting.DARK_AQUA));
                lore.add(rawStatLine(SkyblockIcons.WISDOM, "Hunting Wisdom", "0", ChatFormatting.DARK_AQUA));
            }
        }
        if (includeClickPrompt) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click for details!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    private static Component rawStatLine(String icon, String name, String value, ChatFormatting color) {
        return MenuIcons.line(
                MenuIcons.text(" " + icon + " " + name + " ", color),
                MenuIcons.text(value, ChatFormatting.WHITE)
        );
    }

    private static List<ItemStack> buildBreakdownEntries(StatsCategory category, StatBlock stats) {
        if (category == StatsCategory.COMBAT) {
            double hp = stats.get(Stat.HEALTH);
            double def = stats.get(Stat.DEFENSE);
            double trueDef = stats.get(Stat.TRUE_DEFENSE);
            double str = stats.get(Stat.STRENGTH);
            double cc = stats.get(Stat.CRIT_CHANCE);
            double cd = stats.get(Stat.CRIT_DAMAGE);
            double atk = stats.get(Stat.BONUS_ATTACK_SPEED);
            double fero = stats.get(Stat.FEROCITY);
            double swingRange = stats.get(Stat.SWING_RANGE);
            double intel = stats.get(Stat.INTELLIGENCE);
            double abilityDmg = stats.get(Stat.ABILITY_DAMAGE);
            double healthRegen = stats.get(Stat.HEALTH_REGEN);
            double vitality = stats.get(Stat.VITALITY);
            double mending = stats.get(Stat.MENDING);

            double drPct = (def / (def + 100.0)) * 100.0;
            double trueDrPct = (trueDef / (trueDef + 100.0)) * 100.0;
            double ehp = hp * (1.0 + def / 100.0);
            int baseStrikes = (int) Math.floor(Math.max(0.0, fero) / 100.0);
            double remFero = Math.max(0.0, fero) - (baseStrikes * 100.0);
            int manaPool = catgirlclaude.slayersim.stats.PlayerVitals.computeMaxMana(intel);

            return List.of(
                    statCard(Items.GOLDEN_APPLE, Stat.HEALTH, hp, List.of(
                            MenuIcons.plain("Your Health stat increases your", ChatFormatting.GRAY),
                            MenuIcons.plain("maximum health.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.IRON_CHESTPLATE, Stat.DEFENSE, def, List.of(
                            MenuIcons.plain("Your Defense stat reduces the", ChatFormatting.GRAY),
                            MenuIcons.plain("damage that you take from enemies.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(def) + Stat.DEFENSE.getIcon(), ChatFormatting.GREEN),
                            Component.empty(),
                            MenuIcons.kv("Damage Reduction", String.format(Locale.ROOT, "%.0f%%", drPct), ChatFormatting.GREEN),
                            MenuIcons.kv("Effective Health", String.format(Locale.ROOT, "%,.0f%s", ehp, SkyblockIcons.HEALTH), ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.BONE_MEAL, Stat.TRUE_DEFENSE, trueDef, List.of(
                            MenuIcons.plain("Your True Defense stat reduces the", ChatFormatting.GRAY),
                            MenuIcons.plain("true damage that you take from", ChatFormatting.GRAY),
                            MenuIcons.plain("enemies.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Damage Reduction", String.format(Locale.ROOT, "%.1f%%", trueDrPct), ChatFormatting.WHITE),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.BLAZE_POWDER, Stat.STRENGTH, str, List.of(
                            MenuIcons.plain("Strength increases the damage you", ChatFormatting.GRAY),
                            MenuIcons.plain("deal.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(str) + Stat.STRENGTH.getIcon(), ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.kv("Damage Multiplier", String.format(Locale.ROOT, "%.1fx", 1.0 + str / 100.0), ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    texturedStatCard(MenuIcons.TEX_CRIT_CHANCE, Stat.CRIT_CHANCE, cc, List.of(
                            MenuIcons.plain("Critical Chance is the percent", ChatFormatting.GRAY),
                            MenuIcons.plain("chance that you land a Critical Hit", ChatFormatting.GRAY),
                            MenuIcons.plain("when damaging an enemy.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    texturedStatCard(MenuIcons.TEX_CRIT_DAMAGE, Stat.CRIT_DAMAGE, cd, List.of(
                            MenuIcons.plain("Critical Damage multiplies the damage", ChatFormatting.GRAY),
                            MenuIcons.plain("that you deal when you land a", ChatFormatting.GRAY),
                            MenuIcons.plain("Critical Hit.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(cd) + Stat.CRIT_DAMAGE.getIcon(), ChatFormatting.BLUE),
                            Component.empty(),
                            MenuIcons.kv("Damage Multiplier", String.format(Locale.ROOT, "%.1fx", 1.0 + cd / 100.0), ChatFormatting.BLUE),
                            MenuIcons.kv("Critical Chance", MenuIcons.formatStatValue(Stat.CRIT_CHANCE, cc), ChatFormatting.BLUE),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.GOLDEN_AXE, Stat.BONUS_ATTACK_SPEED, atk, List.of(
                            MenuIcons.plain("Attack Speed decreases the time", ChatFormatting.GRAY),
                            MenuIcons.plain("between hits on your opponent.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(atk) + Stat.BONUS_ATTACK_SPEED.getIcon(), ChatFormatting.YELLOW),
                            MenuIcons.kv("Stat Cap", "100" + Stat.BONUS_ATTACK_SPEED.getIcon() + " Attack Speed", ChatFormatting.YELLOW),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("You now attack ", ChatFormatting.GRAY),
                                    MenuIcons.text(String.format(Locale.ROOT, "%.0f%% ", Math.max(0.0, atk)), ChatFormatting.GREEN),
                                    MenuIcons.text("faster!", ChatFormatting.GRAY)
                            ),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.DYE.red(), Stat.FEROCITY, fero, List.of(
                            MenuIcons.plain("Ferocity grants percent chance to", ChatFormatting.GRAY),
                            MenuIcons.plain("double-strike enemies. Increments of", ChatFormatting.GRAY),
                            MenuIcons.plain("100 increases the base number of", ChatFormatting.GRAY),
                            MenuIcons.plain("strikes.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(fero) + Stat.FEROCITY.getIcon(), ChatFormatting.RED),
                            MenuIcons.kv("Stat Cap", "500" + Stat.FEROCITY.getIcon() + " Ferocity", ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.kv("Base extra strikes", Integer.toString(baseStrikes), ChatFormatting.RED),
                            MenuIcons.kv("Chance for 1 more", MenuIcons.formatStatNumber(remFero) + "%", ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.STONE_SWORD, Stat.SWING_RANGE, swingRange, List.of(
                            MenuIcons.plain("Increases your melee hit range.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(swingRange) + Stat.SWING_RANGE.getIcon(), ChatFormatting.YELLOW),
                            MenuIcons.kv("Stat Cap", "15" + Stat.SWING_RANGE.getIcon() + " Swing Range", ChatFormatting.YELLOW),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.ENCHANTED_BOOK, Stat.INTELLIGENCE, intel, List.of(
                            MenuIcons.plain("Intelligence increases the damage of", ChatFormatting.GRAY),
                            MenuIcons.plain("your magical items and your mana", ChatFormatting.GRAY),
                            MenuIcons.plain("pool.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Flat", "+" + MenuIcons.formatStatNumber(intel) + Stat.INTELLIGENCE.getIcon(), ChatFormatting.AQUA),
                            Component.empty(),
                            MenuIcons.kv("Magic Damage", "+" + MenuIcons.formatStatNumber(intel) + "%", ChatFormatting.AQUA),
                            MenuIcons.kv("Mana Pool", String.format(Locale.ROOT, "%,d", manaPool), ChatFormatting.AQUA),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.BEACON, Stat.ABILITY_DAMAGE, abilityDmg, List.of(
                            MenuIcons.plain("Ability Damage increases the damage", ChatFormatting.GRAY),
                            MenuIcons.plain("applied by certain spells and item", ChatFormatting.GRAY),
                            MenuIcons.plain("abilities.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Damage Multiplier", String.format(Locale.ROOT, "%.1fx", 1.0 + abilityDmg / 100.0), ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.POTION, Stat.HEALTH_REGEN, healthRegen, List.of(
                            MenuIcons.plain("Health Regen increases the amount", ChatFormatting.GRAY),
                            MenuIcons.plain("of health that you naturally", ChatFormatting.GRAY),
                            MenuIcons.plain("regenerate over time.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("Base regen ticks: ", ChatFormatting.GRAY),
                                    MenuIcons.text("1% ", ChatFormatting.RED),
                                    MenuIcons.text("of Max ", ChatFormatting.GRAY),
                                    MenuIcons.text(SkyblockIcons.HEALTH + " ", ChatFormatting.RED),
                                    MenuIcons.text("+ ", ChatFormatting.GRAY),
                                    MenuIcons.text("1.5" + SkyblockIcons.HEALTH, ChatFormatting.RED)
                            ),
                            MenuIcons.kv("Regen interval", "Every 1 seconds", ChatFormatting.GREEN),
                            MenuIcons.kv("Health Regen", String.format(Locale.ROOT, "%.1fx", healthRegen / 100.0), ChatFormatting.DARK_RED),
                            Component.empty(),
                            MenuIcons.kv("Max Health", MenuIcons.formatStatNumber(hp) + SkyblockIcons.HEALTH, ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.GLISTERING_MELON_SLICE, Stat.VITALITY, vitality, List.of(
                            MenuIcons.plain("Vitality is a resource, similar to Mana,", ChatFormatting.GRAY),
                            MenuIcons.plain("but for healing abilities.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("You will regenerate ", ChatFormatting.GRAY),
                                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%s Vitality ", vitality / 20.0, Stat.VITALITY.getIcon()), ChatFormatting.DARK_RED),
                                    MenuIcons.text("per second.", ChatFormatting.GRAY)
                            ),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )),
                    statCard(Items.GHAST_TEAR, Stat.MENDING, mending, List.of(
                            MenuIcons.plain("Mending increases your outgoing", ChatFormatting.GRAY),
                            MenuIcons.plain("healing.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("All heals you cast on other players", ChatFormatting.GRAY),
                            MenuIcons.line(
                                    MenuIcons.text("are multiplied by ", ChatFormatting.GRAY),
                                    MenuIcons.text(String.format(Locale.ROOT, "%.2fx", mending / 100.0), ChatFormatting.GREEN),
                                    MenuIcons.text(".", ChatFormatting.GRAY)
                            ),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    ))
            );
        }
        if (category == StatsCategory.MISC) {
            return List.of(
                    simpleStatCard(Items.SUGAR, Stat.SPEED, stats.get(Stat.SPEED), "Increases movement speed."),
                    simpleStatCard(Items.NETHER_STAR, Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND), "Increases rare drop chances."),
                    simpleStatCard(Items.BONE, Stat.PET_GROWTH, stats.get(Stat.PET_GROWTH), "Increases Pet XP gained from all sources by +1% per Pet Growth."),
                    simpleStatCard(Items.MAGMA_CREAM, Stat.HEAT_RESISTANCE, stats.get(Stat.HEAT_RESISTANCE), "Reduces heat gain."),
                    simpleStatCard(Items.PACKED_ICE, Stat.COLD_RESISTANCE, stats.get(Stat.COLD_RESISTANCE), "Reduces cold gain."),
                    simpleStatCard(Items.PRISMARINE_CRYSTALS, Stat.RESPIRATION, stats.get(Stat.RESPIRATION), "Underwater breath capacity."),
                    simpleStatCard(Items.OBSIDIAN, Stat.PRESSURE_RESISTANCE, stats.get(Stat.PRESSURE_RESISTANCE), "Deep water pressure resistance."),
                    simpleStatCard(Items.JACK_O_LANTERN, Stat.FEAR, stats.get(Stat.FEAR), "Spooky event fear stat."),
                    simpleStatCard(Items.COMPASS, Stat.TRACKING, stats.get(Stat.TRACKING), "Increases elusive mob chance.")
            );
        }
        if (category == StatsCategory.WISDOM) {
            return List.of(
                    simpleStatCard(Items.STONE_SWORD, Stat.COMBAT_WISDOM, stats.get(Stat.COMBAT_WISDOM), "Multiplies Combat XP gained.")
            );
        }
        if (category == StatsCategory.MINING) {
            return List.of(
                    simpleStatCard(Items.GOLDEN_PICKAXE, Stat.MINING_SPEED, stats.get(Stat.MINING_SPEED), "Increases how quickly you break blocks."),
                    simpleStatCard(Items.STONE_PICKAXE, Stat.MINING_FORTUNE, stats.get(Stat.MINING_FORTUNE), "Increases chance for multiple ore drops."),
                    simpleStatCard(Items.AMETHYST_SHARD, Stat.PRISTINE, stats.get(Stat.PRISTINE), "Increases chance to mine flawed gemstones.")
            );
        }
        if (category == StatsCategory.FARMING) {
            return List.of(
                    simpleStatCard(Items.GOLDEN_HOE, Stat.FARMING_FORTUNE, stats.get(Stat.FARMING_FORTUNE), "Increases chance for multiple crop drops.")
            );
        }
        if (category == StatsCategory.FORAGING) {
            return List.of(
                    simpleStatCard(Items.JUNGLE_SAPLING, Stat.FORAGING_FORTUNE, stats.get(Stat.FORAGING_FORTUNE), "Increases chance for multiple log drops.")
            );
        }
        if (category == StatsCategory.FISHING) {
            return List.of(
                    simpleStatCard(Items.PRISMARINE_CRYSTALS, Stat.SEA_CREATURE_CHANCE, stats.get(Stat.SEA_CREATURE_CHANCE), "Increases chance to catch sea creatures."),
                    simpleStatCard(Items.FISHING_ROD, Stat.TREASURE_CHANCE, stats.get(Stat.TREASURE_CHANCE), "Increases chance to catch treasure while fishing.")
            );
        }
        if (category == StatsCategory.HUNTING) {
            return List.of(
                    simpleStatCard(Items.LEAD, Stat.HUNTING_FORTUNE, stats.get(Stat.HUNTING_FORTUNE), "Increases shards gained from hunting."),
                    simpleStatCard(Items.HEART_OF_THE_SEA, Stat.CHARM_CHANCE, stats.get(Stat.CHARM_CHANCE), "Increases chance to charm hunted mobs.")
            );
        }
        return List.of(MenuIcons.button(category.icon, category.title, category.color,
                List.of(MenuIcons.plain("No active bonuses in this category.", ChatFormatting.GRAY))));
    }

    private static Component breakdownTitle(Stat stat, double value) {
        return MenuIcons.line(
                MenuIcons.text(stat.getIcon() + " " + stat.getDisplayName() + " ", stat.getColor()),
                MenuIcons.text(MenuIcons.formatStatNumber(value), ChatFormatting.WHITE)
        );
    }

    private static ItemStack statCard(Item item, Stat stat, double value, List<Component> lore) {
        return MenuIcons.button(item, breakdownTitle(stat, value), lore);
    }

    private static ItemStack texturedStatCard(String textureHash, Stat stat, double value, List<Component> lore) {
        return MenuIcons.texturedHead(textureHash, 1, breakdownTitle(stat, value), lore, false);
    }

    private static ItemStack simpleStatCard(Item item, Stat stat, double value, String desc) {
        return statCard(item, stat, value, List.of(
                MenuIcons.plain(desc, ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
        ));
    }
}
