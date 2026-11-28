package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Hypixel SkyBlock "Your Equipment and Stats" menu (6x9): Armor slots (col 1),
 * Equipment slots (col 2), Player Stats Breakdown categories, and Wardrobe / Pets / Accessory shortcuts.
 */
public final class EquipmentGui {

    private static final String[] ARMOR_LABELS = {"Helmet", "Chestplate", "Leggings", "Boots"};

    private EquipmentGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        EquipmentStorage eq = profile.getEquipmentStorage();
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);

        ServerGui gui = new ServerGui(6, Component.literal("Your Equipment and Stats"));

        // Column 1 (slots 10, 19, 28, 37): Armor pieces
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            EquipmentSlot slot = EquipmentStorage.ARMOR_SLOTS[i];
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty()) {
                gui.setSlot(1 + i, 1, MenuIcons.button(
                        Items.LIGHT_GRAY_STAINED_GLASS_PANE,
                        "Empty Armor Slot",
                        ChatFormatting.GRAY,
                        List.of(
                                MenuIcons.plain("> " + ARMOR_LABELS[i], ChatFormatting.DARK_GRAY),
                                Component.empty(),
                                MenuIcons.plain("Equip armor in your inventory", ChatFormatting.GRAY),
                                MenuIcons.plain("or via the Wardrobe.", ChatFormatting.GRAY)
                        )
                ));
            } else {
                gui.setSlot(1 + i, 1, worn.copy());
            }
        }

        // Column 2 (slots 11, 20, 29, 38): Interactive Equipment slots
        EquipmentStorage.EquipmentSlotType[] eqTypes = EquipmentStorage.EquipmentSlotType.values();
        for (int i = 0; i < eqTypes.length; i++) {
            EquipmentStorage.EquipmentSlotType eqType = eqTypes[i];
            ItemStack equipped = eq.getEquipment(eqType);
            int row = 1 + i;
            if (equipped.isEmpty()) {
                gui.setSlot(row, 2, MenuIcons.button(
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
                gui.setSlot(row, 2, equipped.copy(), (p, s, a) -> {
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

        // Slot 13: Your SkyBlock Profile head
        gui.setSlot(13, MenuIcons.playerHead(
                player,
                "Your SkyBlock Profile",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text(" " + Stat.HEALTH.getIcon() + " Health ", Stat.HEALTH.getColor()),
                                MenuIcons.text(String.format(Locale.ROOT, "%,.0f", vitals.getCurrentHealth())
                                        + "/" + String.format(Locale.ROOT, "%,.0f", stats.get(Stat.HEALTH)), ChatFormatting.WHITE)
                        ),
                        MenuIcons.statLine(Stat.DEFENSE, stats.get(Stat.DEFENSE)),
                        MenuIcons.statLine(Stat.SPEED, stats.get(Stat.SPEED)),
                        MenuIcons.statLine(Stat.STRENGTH, stats.get(Stat.STRENGTH)),
                        MenuIcons.statLine(Stat.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)),
                        MenuIcons.statLine(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)),
                        MenuIcons.statLine(Stat.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)),
                        MenuIcons.statLine(Stat.BONUS_ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED)),
                        MenuIcons.statLine(Stat.ABILITY_DAMAGE, stats.get(Stat.ABILITY_DAMAGE)),
                        MenuIcons.statLine(Stat.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE)),
                        MenuIcons.statLine(Stat.FEROCITY, stats.get(Stat.FEROCITY)),
                        MenuIcons.statLine(Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND)),
                        MenuIcons.statLine(Stat.VITALITY, stats.get(Stat.VITALITY))
                )
        ));

        // Stats Breakdown Categories (Cols 6-7)
        gui.setSlot(15, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Combat Stats",
                ChatFormatting.RED,
                List.of(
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
                        MenuIcons.statLine(Stat.SWING_RANGE, stats.get(Stat.SWING_RANGE))
                )
        ));

        gui.setSlot(16, MenuIcons.button(
                Items.IRON_PICKAXE,
                "Gathering Stats",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("View Mining, Farming, and", ChatFormatting.GRAY),
                        MenuIcons.plain("Foraging fortune & speed stats.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(24, MenuIcons.button(
                Items.BOOK,
                "Wisdom Stats",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.statLine(Stat.COMBAT_WISDOM, stats.get(Stat.COMBAT_WISDOM)),
                        Component.empty(),
                        MenuIcons.plain("Increases Skill XP gained", ChatFormatting.GRAY),
                        MenuIcons.plain("across your adventures.", ChatFormatting.GRAY)
                )
        ));

        gui.setSlot(25, MenuIcons.button(
                Items.NETHER_STAR,
                "Misc Stats",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.statLine(Stat.SPEED, stats.get(Stat.SPEED)),
                        MenuIcons.statLine(Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND)),
                        MenuIcons.statLine(Stat.PET_LUCK, stats.get(Stat.PET_LUCK)),
                        MenuIcons.statLine(Stat.SOULFLOW, stats.get(Stat.SOULFLOW)),
                        MenuIcons.statLine(Stat.HEAT_RESISTANCE, stats.get(Stat.HEAT_RESISTANCE)),
                        MenuIcons.statLine(Stat.COLD_RESISTANCE, stats.get(Stat.COLD_RESISTANCE)),
                        MenuIcons.statLine(Stat.FEAR, stats.get(Stat.FEAR)),
                        MenuIcons.statLine(Stat.TRACKING, stats.get(Stat.TRACKING))
                )
        ));

        // Shortcuts (Rows 3-4, Cols 6-7)
        int activeWd = eq.getEquippedWardrobeSlot();
        gui.setSlot(33, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Store armor sets and quickly", ChatFormatting.GRAY),
                        MenuIcons.plain("swap between them!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Active Slot", activeWd >= 0 ? "#" + (activeWd + 1) : "None",
                                activeWd >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> WardrobeGui.open(p, 0));

        Optional<PetStorage.PetRecord> activePet = profile.getPetStorage().getActivePet();
        gui.setSlot(34, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and manage all of your", ChatFormatting.GRAY),
                        MenuIcons.plain("Pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        activePet.map(pet -> MenuIcons.kv("Selected pet",
                                        PetsGui.displayName(pet.petTypeId()),
                                        PetsGui.rarityColor(pet.rarity())))
                                .orElseGet(() -> MenuIcons.kv("Selected pet", "None", ChatFormatting.RED)),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> PetsGui.open(p));

        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        PowerStone stone = PowerStone.fromId(bag.getSelectedPowerStone());
        gui.setSlot(42, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Accessory Bag",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Manage your Magical Power,", ChatFormatting.GRAY),
                        MenuIcons.plain("Power Stones, and Stats Tuning.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Magical Power", String.format(Locale.ROOT, "%,d MP", mp), ChatFormatting.GOLD),
                        MenuIcons.kv("Selected Power", stone.getDisplayName(), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> AccessoryBagGui.open(p));

        gui.setSlot(43, MenuIcons.button(
                Items.BARREL,
                "Loadouts",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Save and swap full combat", ChatFormatting.GRAY),
                        MenuIcons.plain("loadout presets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> LoadoutGui.open(p));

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

        MenuIcons.addNavigationRow(gui, 5, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
