package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Converts between {@link PetStorage.PetRecord} and physical {@link ItemStack} pet items
 * backed by structured {@code slayersim.pet} NBT inside {@link DataComponents#CUSTOM_DATA}.
 */
public final class PetItemStackHelper {

    public static final String ROOT_KEY = "slayersim";
    public static final String PET_KEY = "pet";

    private PetItemStackHelper() {
    }

    public static boolean isPetItemStack(ItemStack stack) {
        return fromItemStack(stack) != null;
    }

    public static ItemStack toItemStack(PetStorage.PetRecord record, SkyblockProfile profile) {
        if (record == null) {
            return ItemStack.EMPTY;
        }
        PetType type = PetRegistry.getOrDefault(record.petTypeId());
        Rarity effectiveRarity = PetStatCalculator.computeEffectiveRarity(record);

        ItemStack stack = MenuIcons.texturedHead(
                type.textureHashFor(record),
                1,
                PetLoreBuilder.buildDisplayName(record, false),
                PetLoreBuilder.buildMenuLore(record, profile, false, false, false),
                false
        );
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.remove(DataComponents.EQUIPPABLE);

        CompoundTag petTag = new CompoundTag();
        petTag.putString("id", record.id());
        petTag.putString("pet_type_id", type.id());
        petTag.putString("rarity", record.rarity());
        petTag.putDouble("xp", record.xp());
        record.heldItemId().ifPresent(itemId -> petTag.putString("held_item_id", itemId));
        petTag.putBoolean("favorite", record.favorite());
        petTag.putInt("candy_used", record.candyUsed());

        CompoundTag root = new CompoundTag();
        root.put(PET_KEY, petTag);
        CompoundTag custom = new CompoundTag();
        custom.put(ROOT_KEY, root);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        stack.set(DataComponents.TOOLTIP_STYLE, effectiveRarity.getTooltipStyleId());
        return stack;
    }

    public static PetStorage.PetRecord fromItemStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag custom = customData.copyTag();
        if (!custom.contains(ROOT_KEY)) {
            return null;
        }
        CompoundTag root = custom.getCompoundOrEmpty(ROOT_KEY);
        if (!root.contains(PET_KEY)) {
            return null;
        }
        CompoundTag petTag = root.getCompoundOrEmpty(PET_KEY);
        String typeId = petTag.getStringOr("pet_type_id", "");
        if (typeId.isBlank()) {
            return null;
        }
        String id = petTag.getStringOr("id", UUID.randomUUID().toString());
        String rarity = petTag.getStringOr("rarity", "COMMON");
        double xp = petTag.getDoubleOr("xp", 0.0);
        String heldRaw = petTag.getStringOr("held_item_id", "");
        Optional<String> held = heldRaw.isBlank() ? Optional.empty() : Optional.of(heldRaw);
        boolean favorite = petTag.getBooleanOr("favorite", false);
        int candyUsed = petTag.getIntOr("candy_used", 0);
        return new PetStorage.PetRecord(id, typeId, rarity, xp, held, favorite, candyUsed);
    }
}
