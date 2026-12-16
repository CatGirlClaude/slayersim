package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable snapshot of a player's per-profile vanilla inventory (slots 0..35, excluding
 * the locked SkyBlock Menu slot 8), worn armor (HEAD/CHEST/LEGS/FEET), Ender Chest (27 slots),
 * and selected hotbar index.
 */
public record ProfileInventorySnapshot(
        List<ItemStack> mainInventory,
        List<ItemStack> armor,
        List<ItemStack> enderChest,
        int selectedHotbarSlot
) {
    public static final int MAIN_INVENTORY_SIZE = 36;
    public static final int ARMOR_SIZE = EquipmentStorage.ARMOR_PIECES;
    public static final int ENDER_CHEST_SIZE = 27;

    public static final Codec<ProfileInventorySnapshot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("main_inventory", List.of()).forGetter(ProfileInventorySnapshot::mainInventory),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("armor", List.of()).forGetter(ProfileInventorySnapshot::armor),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("ender_chest", List.of()).forGetter(ProfileInventorySnapshot::enderChest),
            Codec.INT.optionalFieldOf("selected_slot", 0).forGetter(ProfileInventorySnapshot::selectedHotbarSlot)
    ).apply(instance, ProfileInventorySnapshot::new));

    public ProfileInventorySnapshot {
        mainInventory = normalizeList(mainInventory, MAIN_INVENTORY_SIZE, true);
        armor = normalizeList(armor, ARMOR_SIZE, false);
        enderChest = normalizeList(enderChest, ENDER_CHEST_SIZE, false);
        selectedHotbarSlot = Math.clamp(selectedHotbarSlot, 0, 8);
    }

    public static ProfileInventorySnapshot empty() {
        return new ProfileInventorySnapshot(List.of(), List.of(), List.of(), 0);
    }

    public static ProfileInventorySnapshot captureFrom(ServerPlayer player) {
        if (player == null) {
            return empty();
        }
        Inventory inv = player.getInventory();
        List<ItemStack> main = new ArrayList<>(MAIN_INVENTORY_SIZE);
        for (int i = 0; i < MAIN_INVENTORY_SIZE; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                main.add(ItemStack.EMPTY);
            } else {
                ItemStack stack = inv.getItem(i);
                main.add(stack == null || stack.isEmpty() || SkyblockMenuItem.isMenuStar(stack)
                        ? ItemStack.EMPTY
                        : stack.copy());
            }
        }

        List<ItemStack> armorList = new ArrayList<>(ARMOR_SIZE);
        for (int i = 0; i < ARMOR_SIZE; i++) {
            ItemStack worn = player.getItemBySlot(EquipmentStorage.ARMOR_SLOTS[i]);
            armorList.add(worn == null || worn.isEmpty() ? ItemStack.EMPTY : worn.copy());
        }

        Container ender = player.getEnderChestInventory();
        List<ItemStack> enderList = new ArrayList<>(ENDER_CHEST_SIZE);
        for (int i = 0; i < ENDER_CHEST_SIZE; i++) {
            ItemStack stack = i < ender.getContainerSize() ? ender.getItem(i) : ItemStack.EMPTY;
            enderList.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }

        return new ProfileInventorySnapshot(main, armorList, enderList, inv.getSelectedSlot());
    }

    public void applyTo(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < MAIN_INVENTORY_SIZE; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                inv.setItem(i, ItemStack.EMPTY);
            } else {
                inv.setItem(i, mainInventory.get(i).copy());
            }
        }

        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        for (int i = 0; i < ARMOR_SIZE; i++) {
            player.setItemSlot(EquipmentStorage.ARMOR_SLOTS[i], armor.get(i).copy());
        }

        Container ender = player.getEnderChestInventory();
        int enderSlots = Math.min(ENDER_CHEST_SIZE, ender.getContainerSize());
        for (int i = 0; i < enderSlots; i++) {
            ender.setItem(i, enderChest.get(i).copy());
        }

        inv.setSelectedSlot(selectedHotbarSlot);
        SkyblockMenuItem.ensureInHotbar(player);
        inv.setChanged();
        ender.setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    /**
     * Returns non-empty armor pieces in HEAD -> CHEST -> LEGS -> FEET order for Profile Management tooltips.
     */
    public List<ItemStack> getNonEmptyArmor() {
        List<ItemStack> out = new ArrayList<>(ARMOR_SIZE);
        for (ItemStack piece : armor) {
            if (piece != null && !piece.isEmpty()) {
                out.add(piece.copy());
            }
        }
        return List.copyOf(out);
    }

    public int countNonEmptyItems() {
        int count = 0;
        for (ItemStack stack : mainInventory) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        for (ItemStack stack : armor) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        for (ItemStack stack : enderChest) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private static List<ItemStack> normalizeList(List<ItemStack> source, int size, boolean excludeMenuSlot) {
        List<ItemStack> normalized = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            if (excludeMenuSlot && i == SkyblockMenuItem.HOTBAR_SLOT) {
                normalized.add(ItemStack.EMPTY);
                continue;
            }
            ItemStack s = (source != null && i < source.size()) ? source.get(i) : ItemStack.EMPTY;
            if (s == null || s.isEmpty() || (excludeMenuSlot && SkyblockMenuItem.isMenuStar(s))) {
                normalized.add(ItemStack.EMPTY);
            } else {
                normalized.add(s.copy());
            }
        }
        return List.copyOf(normalized);
    }
}
