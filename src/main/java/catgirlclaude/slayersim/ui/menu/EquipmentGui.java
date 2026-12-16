package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.StashManager;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.TabListManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;

/**
 * 1:1 Hypixel SkyBlock "Stats &amp; Equipment" menu (6x9) matching {@code reference/guis/004_stats_equipment.md}
 * and {@code reference/guis/all stats breakdown/007_stats_equipment.md}, delegating the 4-tier
 * "Your Stats Breakdown" drill-down menus to {@link StatsBreakdownGui}.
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
                    StashManager.giveOrStash(p, removed);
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
                    StashManager.giveOrStash(p, removed);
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
                    StatsBreakdownGui.buildCategoryLore(cat, stats, true)
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                StatsBreakdownGui.openCategoryBreakdown(p, cat);
            });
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

        long now = player.level().getServer().getTickCount();
        List<PlayerBuffManager.ActiveEffect> activeEffects =
                PlayerBuffManager.getActiveEffects(player.getUUID(), now, profile);
        List<Component> effectLore = new java.util.ArrayList<>(List.of(
                MenuIcons.plain("View and manage all of your active", ChatFormatting.GRAY),
                MenuIcons.plain("potion effects and buffs.", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.plain("Drink Potions or splash them on the", ChatFormatting.GRAY),
                MenuIcons.plain("ground to buff yourself!", ChatFormatting.GRAY),
                Component.empty(),
                MenuIcons.kv("Currently Active", Integer.toString(activeEffects.size()), ChatFormatting.YELLOW)
        ));
        int shown = Math.min(5, activeEffects.size());
        for (int i = 0; i < shown; i++) {
            PlayerBuffManager.ActiveEffect eff = activeEffects.get(i);
            effectLore.add(MenuIcons.line(
                    MenuIcons.text(" " + eff.displayName() + " ", ChatFormatting.LIGHT_PURPLE),
                    MenuIcons.text(TabListManager.formatEffectDuration(eff.remainingTicks()), ChatFormatting.GRAY)
            ));
        }
        effectLore.add(Component.empty());
        effectLore.add(MenuIcons.plain("Also accessible via /effects.", ChatFormatting.DARK_GRAY));
        effectLore.add(Component.empty());
        effectLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        gui.setSlot(50, MenuIcons.button(
                Items.POTION,
                "Active Effects",
                ChatFormatting.GREEN,
                effectLore
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            ActiveEffectsGui.open(p, 0, true);
        });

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

    public static void openStatsBreakdown(ServerPlayer player, StatsCategory category) {
        StatsBreakdownGui.openCategoryBreakdown(player, category);
    }
}
