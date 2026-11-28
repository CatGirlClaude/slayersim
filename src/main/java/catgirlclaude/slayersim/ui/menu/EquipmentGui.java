package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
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

/**
 * SkyBlock Your Equipment &amp; Armor menu (6x9) supporting equipping/unequipping
 * Necklace, Cloak, Belt, and Gloves from the player's inventory.
 */
public final class EquipmentGui {

    private static final String[] ARMOR_LABELS = {"Helmet", "Chestplate", "Leggings", "Boots"};

    private EquipmentGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        EquipmentStorage eq = profile.getEquipmentStorage();
        StatBlock stats = StatPipeline.getStats(player);

        ServerGui gui = new ServerGui(6, Component.literal("Your Equipment"));

        // Column 1 (rows 1..4): Live Armor display
        for (int i = 0; i < EquipmentStorage.ARMOR_PIECES; i++) {
            EquipmentSlot slot = EquipmentStorage.ARMOR_SLOTS[i];
            ItemStack worn = player.getItemBySlot(slot);
            if (worn.isEmpty()) {
                gui.setSlot(1 + i, 1, MenuIcons.button(
                        Items.LIGHT_GRAY_STAINED_GLASS_PANE,
                        "Empty " + ARMOR_LABELS[i] + " Slot",
                        ChatFormatting.GRAY,
                        List.of(MenuIcons.plain("Equip armor normally or via Wardrobe", ChatFormatting.DARK_GRAY))
                ));
            } else {
                gui.setSlot(1 + i, 1, worn.copy());
            }
        }

        // Column 2 (rows 1..4): 4 Interactive Equipment slots
        EquipmentStorage.EquipmentSlotType[] eqTypes = EquipmentStorage.EquipmentSlotType.values();
        for (int i = 0; i < eqTypes.length; i++) {
            EquipmentStorage.EquipmentSlotType eqType = eqTypes[i];
            ItemStack equipped = eq.getEquipment(eqType);
            int row = 1 + i;
            if (equipped.isEmpty()) {
                gui.setSlot(row, 2, MenuIcons.button(
                        Items.PURPLE_STAINED_GLASS_PANE,
                        "Empty " + eqType.getDisplayName() + " Slot",
                        ChatFormatting.DARK_PURPLE,
                        List.of(MenuIcons.plain("Click a " + eqType.getDisplayName() + " in your inventory to equip!", ChatFormatting.GRAY))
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

        // Column 5: Stats summary & Wardrobe link
        gui.setSlot(1, 5, MenuIcons.button(
                Items.PLAYER_HEAD,
                "Equipped Stats Overview",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Health: %,.0f", Stat.HEALTH.getIcon(), stats.get(Stat.HEALTH)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Defense: %,.0f", Stat.DEFENSE.getIcon(), stats.get(Stat.DEFENSE)), ChatFormatting.GREEN),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Strength: %,.0f", Stat.STRENGTH.getIcon(), stats.get(Stat.STRENGTH)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Crit Damage: %,.0f%%", Stat.CRIT_DAMAGE.getIcon(), stats.get(Stat.CRIT_DAMAGE)), ChatFormatting.BLUE),
                        MenuIcons.plain(String.format(Locale.ROOT, "%s Intelligence: %,.0f", Stat.INTELLIGENCE.getIcon(), stats.get(Stat.INTELLIGENCE)), ChatFormatting.AQUA)
                )
        ));

        int activeWd = eq.getEquippedWardrobeSlot();
        gui.setSlot(2, 5, MenuIcons.button(
                Items.ARMOR_STAND,
                "Wardrobe",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain(activeWd >= 0
                                ? "Active Slot: #" + (activeWd + 1)
                                : "No Wardrobe slot active", ChatFormatting.GRAY),
                        MenuIcons.plain("Click to open 18-slot Wardrobe!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> WardrobeGui.open(p, 0));

        gui.setSlot(3, 5, MenuIcons.button(
                Items.CHEST,
                "Sandbox Loadouts",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Save and swap full combat setups", ChatFormatting.GRAY))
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
