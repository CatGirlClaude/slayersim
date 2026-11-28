package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.stats.StatPipeline;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent storage for the 4 SkyBlock Equipment slots (Necklace, Cloak, Belt, Gloves)
 * and the 18-slot (2-page x 9-column) SkyBlock Wardrobe storing real {@link ItemStack}s.
 */
public final class EquipmentStorage {

    public static final int EQUIPMENT_SLOTS = 4;
    public static final int WARDROBE_SLOTS = 18;
    public static final int ARMOR_PIECES = 4;

    public static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    public enum EquipmentSlotType {
        NECKLACE(0, "Necklace", ItemCategory.NECKLACE),
        CLOAK(1, "Cloak", ItemCategory.CLOAK),
        BELT(2, "Belt", ItemCategory.BELT),
        GLOVES(3, "Gloves", ItemCategory.GLOVES);

        private final int index;
        private final String displayName;
        private final ItemCategory category;

        EquipmentSlotType(int index, String displayName, ItemCategory category) {
            this.index = index;
            this.displayName = displayName;
            this.category = category;
        }

        public int getIndex() {
            return index;
        }

        public String getDisplayName() {
            return displayName;
        }

        public ItemCategory getCategory() {
            return category;
        }

        public static EquipmentSlotType fromCategory(ItemCategory category) {
            if (category == null) {
                return null;
            }
            for (EquipmentSlotType type : values()) {
                if (type.category == category) {
                    return type;
                }
            }
            return null;
        }
    }

    public static final Codec<EquipmentStorage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("equipment_stacks", List.of()).forGetter(EquipmentStorage::encodeEquipment),
            ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("wardrobe_stacks", List.of()).forGetter(EquipmentStorage::encodeWardrobe),
            Codec.INT.optionalFieldOf("equipped_wardrobe_slot", -1).forGetter(EquipmentStorage::getEquippedWardrobeSlot)
    ).apply(instance, EquipmentStorage::new));

    private final ItemStack[] equipment = new ItemStack[EQUIPMENT_SLOTS];
    private final ItemStack[][] wardrobe = new ItemStack[WARDROBE_SLOTS][ARMOR_PIECES];
    private int equippedWardrobeSlot;

    public EquipmentStorage(List<ItemStack> equipmentList, List<ItemStack> wardrobeFlat, int equippedWardrobeSlot) {
        for (int i = 0; i < EQUIPMENT_SLOTS; i++) {
            ItemStack stack = (equipmentList != null && i < equipmentList.size()) ? equipmentList.get(i) : ItemStack.EMPTY;
            this.equipment[i] = stack == null ? ItemStack.EMPTY : stack.copy();
        }
        for (int s = 0; s < WARDROBE_SLOTS; s++) {
            for (int p = 0; p < ARMOR_PIECES; p++) {
                int flatIdx = s * ARMOR_PIECES + p;
                ItemStack stack = (wardrobeFlat != null && flatIdx < wardrobeFlat.size()) ? wardrobeFlat.get(flatIdx) : ItemStack.EMPTY;
                this.wardrobe[s][p] = stack == null ? ItemStack.EMPTY : stack.copy();
            }
        }
        this.equippedWardrobeSlot = (equippedWardrobeSlot >= 0 && equippedWardrobeSlot < WARDROBE_SLOTS)
                ? equippedWardrobeSlot
                : -1;
    }

    public static EquipmentStorage empty() {
        return new EquipmentStorage(List.of(), List.of(), -1);
    }

    private List<ItemStack> encodeEquipment() {
        List<ItemStack> list = new ArrayList<>(EQUIPMENT_SLOTS);
        for (ItemStack s : equipment) {
            list.add(s == null ? ItemStack.EMPTY : s);
        }
        return list;
    }

    private List<ItemStack> encodeWardrobe() {
        List<ItemStack> flat = new ArrayList<>(WARDROBE_SLOTS * ARMOR_PIECES);
        for (int s = 0; s < WARDROBE_SLOTS; s++) {
            for (int p = 0; p < ARMOR_PIECES; p++) {
                ItemStack stack = wardrobe[s][p];
                flat.add(stack == null ? ItemStack.EMPTY : stack);
            }
        }
        return flat;
    }

    public ItemStack getEquipment(EquipmentSlotType type) {
        return equipment[type.getIndex()];
    }

    public void setEquipment(EquipmentSlotType type, ItemStack stack) {
        equipment[type.getIndex()] = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack.copy();
    }

    public ItemStack getWardrobePiece(int slot, int armorIdx) {
        checkWardrobeIndices(slot, armorIdx);
        return wardrobe[slot][armorIdx];
    }

    public void setWardrobePiece(int slot, int armorIdx, ItemStack stack) {
        checkWardrobeIndices(slot, armorIdx);
        wardrobe[slot][armorIdx] = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack.copy();
    }

    public boolean isWardrobeSlotEmpty(int slot) {
        if (slot < 0 || slot >= WARDROBE_SLOTS) {
            return true;
        }
        for (int p = 0; p < ARMOR_PIECES; p++) {
            if (!wardrobe[slot][p].isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public int getEquippedWardrobeSlot() {
        return equippedWardrobeSlot;
    }

    public void setEquippedWardrobeSlot(int equippedWardrobeSlot) {
        this.equippedWardrobeSlot = (equippedWardrobeSlot >= 0 && equippedWardrobeSlot < WARDROBE_SLOTS)
                ? equippedWardrobeSlot
                : -1;
    }

    /**
     * Equips, unequips, or swaps the armor in {@code targetSlot} with the player's worn armor
     * without ever deleting existing items.
     */
    public void equipOrSwapWardrobeSlot(ServerPlayer player, int targetSlot) {
        if (targetSlot < 0 || targetSlot >= WARDROBE_SLOTS) {
            return;
        }

        if (equippedWardrobeSlot == targetSlot) {
            // Unequip active wardrobe slot back into wardrobe[targetSlot]
            for (int p = 0; p < ARMOR_PIECES; p++) {
                ItemStack worn = player.getItemBySlot(ARMOR_SLOTS[p]);
                if (!worn.isEmpty()) {
                    if (wardrobe[targetSlot][p].isEmpty()) {
                        wardrobe[targetSlot][p] = worn.copy();
                    } else if (!player.getInventory().add(worn.copy())) {
                        player.drop(worn.copy(), false);
                    }
                    player.setItemSlot(ARMOR_SLOTS[p], ItemStack.EMPTY);
                }
            }
            equippedWardrobeSlot = -1;
            StatPipeline.invalidate(player.getUUID());
            return;
        }

        // Return currently equipped wardrobe armor to its slot first
        if (equippedWardrobeSlot >= 0) {
            int prev = equippedWardrobeSlot;
            for (int p = 0; p < ARMOR_PIECES; p++) {
                ItemStack worn = player.getItemBySlot(ARMOR_SLOTS[p]);
                if (!worn.isEmpty()) {
                    if (wardrobe[prev][p].isEmpty()) {
                        wardrobe[prev][p] = worn.copy();
                    } else if (!player.getInventory().add(worn.copy())) {
                        player.drop(worn.copy(), false);
                    }
                    player.setItemSlot(ARMOR_SLOTS[p], ItemStack.EMPTY);
                }
            }
        }

        // Swap targetSlot pieces onto player; store any non-wardrobe worn pieces safely
        for (int p = 0; p < ARMOR_PIECES; p++) {
            ItemStack currentlyWorn = player.getItemBySlot(ARMOR_SLOTS[p]).copy();
            ItemStack nextPiece = wardrobe[targetSlot][p].copy();
            wardrobe[targetSlot][p] = ItemStack.EMPTY;
            player.setItemSlot(ARMOR_SLOTS[p], nextPiece);
            if (!currentlyWorn.isEmpty()) {
                wardrobe[targetSlot][p] = currentlyWorn;
            }
        }

        equippedWardrobeSlot = targetSlot;
        StatPipeline.invalidate(player.getUUID());
    }

    public static int armorIndexForSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            case FEET -> 3;
            default -> -1;
        };
    }

    private static void checkWardrobeIndices(int slot, int armorIdx) {
        if (slot < 0 || slot >= WARDROBE_SLOTS || armorIdx < 0 || armorIdx >= ARMOR_PIECES) {
            throw new IndexOutOfBoundsException("Wardrobe index (" + slot + ", " + armorIdx + ") out of bounds");
        }
    }
}
