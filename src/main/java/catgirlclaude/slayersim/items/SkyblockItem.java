package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Base contract for every custom SkyBlock item (one class per item definition).
 */
public interface SkyblockItem {

    String getSkyblockId();

    String getDisplayName();

    Item getVanillaItem();

    Rarity getBaseRarity();

    ItemCategory getCategory();

    StatBlock getBaseStats();

    default StatBlock getBaseStatsForFloor(DungeonFloor floor) {
        return getBaseStats();
    }

    default List<GemstoneSlot.GemstoneSlotType> getGemstoneSlotTypes() {
        return List.of();
    }

    default boolean isStackable() {
        return getCategory() == ItemCategory.MATERIAL || getCategory() == ItemCategory.MISC;
    }

    default boolean hasGlint() {
        return false;
    }

    default String getSkullTextureHash() {
        return null;
    }

    default String getCategorySubtitle() {
        return getCategory().getDisplayName();
    }

    default Integer getLeatherColor() {
        return null;
    }

    default Identifier getItemModelId() {
        return null;
    }

    default boolean isReforgeable() {
        ItemCategory c = getCategory();
        return c.isMeleeWeapon() || c.isBow() || c.isWearable();
    }

    default List<Component> getStatBlockExtraLines(ItemData data) {
        return List.of();
    }

    default List<Component> getExtraLore(ItemData data) {
        return List.of();
    }

    default List<Component> getExtraLore(ItemData data, SkyblockProfile profile) {
        return getExtraLore(data);
    }

    default boolean hasProfileDependentLore() {
        return false;
    }

    default List<Component> getRequirementLore(ItemData data) {
        return List.of();
    }

    default List<ItemRequirement> getRequirements(ItemData data) {
        return List.of();
    }

    default StatBlock getExtraStats(ItemData data) {
        return StatBlock.empty();
    }

    default ItemData createDefaultData() {
        ItemData.Builder builder = ItemData.builder(getSkyblockId());
        if (!isStackable()) {
            builder.randomUuidIfAbsent();
        }
        return builder.build();
    }

    default ItemStack createItemStack() {
        return createItemStack(createDefaultData());
    }

    default ItemStack createItemStack(ItemData data) {
        ItemStack stack = new ItemStack(getVanillaItem());
        ItemData.writeTo(stack, data);
        ItemLoreBuilder.apply(stack, new ItemDef(this, data));
        return stack;
    }

    default void rebuildItemStack(ItemStack stack, ItemData updatedData) {
        rebuildItemStack(stack, updatedData, null);
    }

    default void rebuildItemStack(ItemStack stack, ItemData updatedData, SkyblockProfile profile) {
        ItemData.writeTo(stack, updatedData);
        ItemLoreBuilder.apply(stack, new ItemDef(this, updatedData), profile);
    }
}
