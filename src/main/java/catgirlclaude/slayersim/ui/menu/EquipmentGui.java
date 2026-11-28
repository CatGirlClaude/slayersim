package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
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
                List.of(MenuIcons.plain("View other menus and features.", ChatFormatting.GRAY))
        ), (p, s, a) -> SkyblockMenuGui.open(p));

        // Column 1 (slots 10, 19, 28, 37): Equipment slots (Necklace, Cloak, Belt, Gloves)
        EquipmentStorage.EquipmentSlotType[] eqTypes = EquipmentStorage.EquipmentSlotType.values();
        for (int i = 0; i < eqTypes.length; i++) {
            EquipmentStorage.EquipmentSlotType eqType = eqTypes[i];
            ItemStack equipped = eq.getEquipment(eqType);
            int row = 1 + i;
            if (equipped.isEmpty()) {
                gui.setSlot(row, 1, MenuIcons.button(
                        Items.LIGHT_GRAY_STAINED_GLASS_PANE,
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
                        Items.LIGHT_GRAY_STAINED_GLASS_PANE,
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

        // Stats Categories (Cols 5..7, Rows 1..3)
        // Slot 14: Combat Stats
        gui.setSlot(14, MenuIcons.button(
                Items.STONE_SWORD,
                "Combat Stats",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Stats that improve your strength", ChatFormatting.GRAY),
                        MenuIcons.plain("and abilities against enemies!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.statLine(Stat.HEALTH, stats.get(Stat.HEALTH)),
                        MenuIcons.statLine(Stat.DEFENSE, stats.get(Stat.DEFENSE)),
                        MenuIcons.statLine(Stat.STRENGTH, stats.get(Stat.STRENGTH)),
                        MenuIcons.statLine(Stat.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)),
                        MenuIcons.statLine(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)),
                        MenuIcons.statLine(Stat.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)),
                        MenuIcons.statLine(Stat.BONUS_ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED)),
                        MenuIcons.statLine(Stat.ABILITY_DAMAGE, stats.get(Stat.ABILITY_DAMAGE)),
                        MenuIcons.statLine(Stat.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE)),
                        MenuIcons.statLine(Stat.FEROCITY, stats.get(Stat.FEROCITY)),
                        MenuIcons.statLine(Stat.HEALTH_REGEN, stats.get(Stat.HEALTH_REGEN)),
                        MenuIcons.statLine(Stat.VITALITY, stats.get(Stat.VITALITY)),
                        MenuIcons.statLine(Stat.MENDING, stats.get(Stat.MENDING)),
                        MenuIcons.statLine(Stat.SWING_RANGE, stats.get(Stat.SWING_RANGE)),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.COMBAT));

        // Slot 15: Mining Stats
        gui.setSlot(15, MenuIcons.button(
                Items.STONE_PICKAXE,
                "Mining Stats",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Stats that allow you to break", ChatFormatting.GRAY),
                        MenuIcons.plain("blocks faster and receive extra", ChatFormatting.GRAY),
                        MenuIcons.plain("resources!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.statLine(Stat.HEAT_RESISTANCE, stats.get(Stat.HEAT_RESISTANCE)),
                        MenuIcons.statLine(Stat.COLD_RESISTANCE, stats.get(Stat.COLD_RESISTANCE)),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.MINING));

        // Slot 16: Farming Stats
        gui.setSlot(16, MenuIcons.button(
                Items.GOLDEN_HOE,
                "Farming Stats",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Stats that increase your crop", ChatFormatting.GRAY),
                        MenuIcons.plain("yields when farming.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Farming Fortune", "0", ChatFormatting.WHITE),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.FARMING));

        // Slot 23: Foraging Stats
        gui.setSlot(23, MenuIcons.button(
                Items.JUNGLE_SAPLING,
                "Foraging Stats",
                ChatFormatting.DARK_GREEN,
                List.of(
                        MenuIcons.plain("Stats that enhance how you", ChatFormatting.GRAY),
                        MenuIcons.plain("gather wood and chop trees.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Foraging Fortune", "0", ChatFormatting.WHITE),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.FORAGING));

        // Slot 24: Fishing Stats
        gui.setSlot(24, MenuIcons.button(
                Items.FISHING_ROD,
                "Fishing Stats",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Stats that help you reel in", ChatFormatting.GRAY),
                        MenuIcons.plain("treasure and Sea Creatures.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.statLine(Stat.RESPIRATION, stats.get(Stat.RESPIRATION)),
                        MenuIcons.statLine(Stat.PRESSURE_RESISTANCE, stats.get(Stat.PRESSURE_RESISTANCE)),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.FISHING));

        // Slot 25: Miscellaneous Stats
        gui.setSlot(25, MenuIcons.button(
                Items.CLOCK,
                "Miscellaneous Stats",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Various utility and luck stats.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.statLine(Stat.SPEED, stats.get(Stat.SPEED)),
                        MenuIcons.statLine(Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND)),
                        MenuIcons.statLine(Stat.PET_LUCK, stats.get(Stat.PET_LUCK)),
                        MenuIcons.statLine(Stat.FEAR, stats.get(Stat.FEAR)),
                        MenuIcons.statLine(Stat.HEAT_RESISTANCE, stats.get(Stat.HEAT_RESISTANCE)),
                        MenuIcons.statLine(Stat.COLD_RESISTANCE, stats.get(Stat.COLD_RESISTANCE)),
                        MenuIcons.statLine(Stat.RESPIRATION, stats.get(Stat.RESPIRATION)),
                        MenuIcons.statLine(Stat.PRESSURE_RESISTANCE, stats.get(Stat.PRESSURE_RESISTANCE)),
                        MenuIcons.statLine(Stat.TRACKING, stats.get(Stat.TRACKING)),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.MISC));

        // Slot 32: Hunting Stats
        gui.setSlot(32, MenuIcons.button(
                Items.LEAD,
                "Hunting Stats",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Stats that influence how quickly you", ChatFormatting.GRAY),
                        MenuIcons.plain("hunt mobs and how many shards you", ChatFormatting.GRAY),
                        MenuIcons.plain("get for doing so.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(MenuIcons.text(" Pull ", ChatFormatting.AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" Hunting Fortune ", ChatFormatting.LIGHT_PURPLE), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" Charm Chance ", ChatFormatting.AQUA), MenuIcons.text("0%", ChatFormatting.WHITE)),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.HUNTING));

        // Slot 34: Wisdom Stats
        gui.setSlot(34, MenuIcons.button(
                Items.BOOK,
                "Wisdom Stats",
                ChatFormatting.DARK_AQUA,
                List.of(
                        MenuIcons.plain("Stats that influence how much Skill", ChatFormatting.GRAY),
                        MenuIcons.plain("XP you gain.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.statLine(Stat.COMBAT_WISDOM, stats.get(Stat.COMBAT_WISDOM)),
                        MenuIcons.line(MenuIcons.text(" " + SkyblockIcons.WISDOM + " Farming Wisdom ", ChatFormatting.DARK_AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" " + SkyblockIcons.WISDOM + " Fishing Wisdom ", ChatFormatting.DARK_AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" " + SkyblockIcons.WISDOM + " Mining Wisdom ", ChatFormatting.DARK_AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" " + SkyblockIcons.WISDOM + " Foraging Wisdom ", ChatFormatting.DARK_AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" " + SkyblockIcons.WISDOM + " Enchanting Wisdom ", ChatFormatting.DARK_AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        MenuIcons.line(MenuIcons.text(" " + SkyblockIcons.WISDOM + " Alchemy Wisdom ", ChatFormatting.DARK_AQUA), MenuIcons.text("0", ChatFormatting.WHITE)),
                        Component.empty(),
                        MenuIcons.plain("Click for details!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openStatsBreakdown(p, StatsCategory.WISDOM));

        // Row 5: Slot 47 Active Pet, Slot 48 Go Back, Slot 49 Close, Slot 50 Active Effects, Slot 51 Achievements
        Optional<PetStorage.PetRecord> activePet = profile.getPetStorage().getActivePet();
        if (activePet.isPresent()) {
            PetStorage.PetRecord pet = activePet.get();
            gui.setSlot(47, MenuIcons.texturedHead(
                    PetsGui.textureHash(pet.petTypeId()),
                    1,
                    MenuIcons.line(
                            MenuIcons.text("[Lvl " + PetsGui.maxLevel(pet.petTypeId()) + "] ", ChatFormatting.GRAY),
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
                    Items.LIGHT_GRAY_STAINED_GLASS_PANE,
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
                        MenuIcons.plain("View the available Hypixel", ChatFormatting.GRAY),
                        MenuIcons.plain("achievements for SkyBlock.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text("0", ChatFormatting.AQUA),
                                MenuIcons.text("/", ChatFormatting.GRAY),
                                MenuIcons.text("337 ", ChatFormatting.AQUA),
                                MenuIcons.text("(0%)", ChatFormatting.DARK_GRAY)
                        ),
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
                List.of(MenuIcons.plain("Detailed stat breakdown.", ChatFormatting.GRAY))
        ));

        int[] statGrid = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        List<ItemStack> entries = buildBreakdownEntries(category, stats);
        for (int i = 0; i < entries.size() && i < statGrid.length; i++) {
            gui.setSlot(statGrid[i], entries.get(i));
        }

        // Only fill border + unused slots in rows 1-2 with black panes? Reference 006 has empty rows 3-4!
        gui.fillBorder(ServerGui.glassPaneFiller());
        MenuIcons.addNavigationRow(gui, 5, "Stats & Equipment", EquipmentGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.PUFFERFISH,
                "Toggle Show All Stats",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Toggles whether zero-value stats", ChatFormatting.GRAY),
                        MenuIcons.plain("are displayed in the breakdown.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Show All Stats", "ON", ChatFormatting.GREEN)
                )
        ));
        gui.open(player);
    }

    private static List<ItemStack> buildBreakdownEntries(StatsCategory category, StatBlock stats) {
        if (category == StatsCategory.COMBAT) {
            double hp = stats.get(Stat.HEALTH);
            double def = stats.get(Stat.DEFENSE);
            double drPct = (def / (def + 100.0)) * 100.0;
            double ehp = hp * (1.0 + def / 100.0);
            return List.of(
                    statCard(Items.GOLDEN_APPLE, Stat.HEALTH, hp,
                            "Health is your total maximum", "health before dying."),
                    MenuIcons.button(Items.IRON_CHESTPLATE,
                            MenuIcons.text(Stat.DEFENSE.getIcon() + " Defense " + MenuIcons.formatStatValue(Stat.DEFENSE, def), Stat.DEFENSE.getColor()),
                            List.of(
                                    MenuIcons.plain("Defense reduces the damage that you", ChatFormatting.GRAY),
                                    MenuIcons.plain("take from enemies.", ChatFormatting.GRAY),
                                    Component.empty(),
                                    MenuIcons.kv("Damage Reduction", String.format(Locale.ROOT, "%.1f%%", drPct), ChatFormatting.GREEN),
                                    MenuIcons.kv("Effective Health", String.format(Locale.ROOT, "%,.0f", ehp), ChatFormatting.RED)
                            )),
                    statCard(Items.BONE_MEAL, Stat.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE),
                            "True Defense reduces True Damage", "taken from attacks."),
                    statCard(Items.BLAZE_POWDER, Stat.STRENGTH, stats.get(Stat.STRENGTH),
                            "Strength increases your base", "damage from melee and bows."),
                    MenuIcons.texturedHead(MenuIcons.TEX_CRIT_CHANCE,
                            MenuIcons.text(Stat.CRIT_CHANCE.getIcon() + " Crit Chance " + MenuIcons.formatStatValue(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)), Stat.CRIT_CHANCE.getColor()),
                            List.of(MenuIcons.plain("Chance to deal critical strikes.", ChatFormatting.GRAY)), false),
                    MenuIcons.texturedHead(MenuIcons.TEX_CRIT_DAMAGE,
                            MenuIcons.text(Stat.CRIT_DAMAGE.getIcon() + " Crit Damage " + MenuIcons.formatStatValue(Stat.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)), Stat.CRIT_DAMAGE.getColor()),
                            List.of(MenuIcons.plain("Multiplier added on critical hits.", ChatFormatting.GRAY)), false),
                    statCard(Items.GOLDEN_AXE, Stat.BONUS_ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED),
                            "Attack Speed decreases cooldown", "between melee & shortbow hits."),
                    statCard(Items.RED_DYE, Stat.FEROCITY, stats.get(Stat.FEROCITY),
                            "Chance for an attack to strike", "additional times on hit."),
                    statCard(Items.STICK, Stat.SWING_RANGE, stats.get(Stat.SWING_RANGE),
                            "Increases your melee reach distance", "in blocks."),
                    statCard(Items.ENCHANTED_BOOK, Stat.INTELLIGENCE, stats.get(Stat.INTELLIGENCE),
                            "Increases your Max Mana Pool and", "scales Magic Ability Damage."),
                    statCard(Items.BEACON, Stat.ABILITY_DAMAGE, stats.get(Stat.ABILITY_DAMAGE),
                            "Increases damage dealt by", "item abilities."),
                    statCard(Items.GHAST_TEAR, Stat.HEALTH_REGEN, stats.get(Stat.HEALTH_REGEN),
                            "Increases passive Health regeneration", "every tick."),
                    statCard(Items.GLISTERING_MELON_SLICE, Stat.VITALITY, stats.get(Stat.VITALITY),
                            "Multiplies all incoming healing", "received by your character."),
                    statCard(Items.ENCHANTED_GOLDEN_APPLE, Stat.MENDING, stats.get(Stat.MENDING),
                            "Increases healing you grant", "to other players.")
            );
        }
        if (category == StatsCategory.MISC) {
            return List.of(
                    statCard(Items.SUGAR, Stat.SPEED, stats.get(Stat.SPEED), "Increases movement speed.", ""),
                    statCard(Items.NETHER_STAR, Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND), "Increases rare drop chances.", ""),
                    statCard(Items.BONE, Stat.PET_LUCK, stats.get(Stat.PET_LUCK), "Increases Pet crafting luck.", ""),
                    statCard(Items.JACK_O_LANTERN, Stat.FEAR, stats.get(Stat.FEAR), "Spooky event fear stat.", ""),
                    statCard(Items.MAGMA_CREAM, Stat.HEAT_RESISTANCE, stats.get(Stat.HEAT_RESISTANCE), "Reduces heat gain.", ""),
                    statCard(Items.PACKED_ICE, Stat.COLD_RESISTANCE, stats.get(Stat.COLD_RESISTANCE), "Reduces cold gain.", ""),
                    statCard(Items.PRISMARINE_CRYSTALS, Stat.RESPIRATION, stats.get(Stat.RESPIRATION), "Underwater breath capacity.", ""),
                    statCard(Items.OBSIDIAN, Stat.PRESSURE_RESISTANCE, stats.get(Stat.PRESSURE_RESISTANCE), "Deep water pressure resistance.", ""),
                    statCard(Items.COMPASS, Stat.TRACKING, stats.get(Stat.TRACKING), "Increases elusive mob chance.", "")
            );
        }
        if (category == StatsCategory.WISDOM) {
            return List.of(
                    statCard(Items.STONE_SWORD, Stat.COMBAT_WISDOM, stats.get(Stat.COMBAT_WISDOM),
                            "Multiplies Combat XP gained.", "")
            );
        }
        return List.of(MenuIcons.button(category.icon, category.title, category.color,
                List.of(MenuIcons.plain("No active bonuses in this category.", ChatFormatting.GRAY))));
    }

    private static ItemStack statCard(Item item, Stat stat, double value, String desc1, String desc2) {
        List<Component> lore = new java.util.ArrayList<>();
        if (!desc1.isEmpty()) {
            lore.add(MenuIcons.plain(desc1, ChatFormatting.GRAY));
        }
        if (!desc2.isEmpty()) {
            lore.add(MenuIcons.plain(desc2, ChatFormatting.GRAY));
        }
        return MenuIcons.button(
                item,
                MenuIcons.text(stat.getIcon() + " " + stat.getDisplayName() + " " + MenuIcons.formatStatValue(stat, value), stat.getColor()),
                lore
        );
    }
}
