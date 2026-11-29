package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.items.armor.FinalDestinationArmorItem;
import catgirlclaude.slayersim.items.armor.ShadowAssassinArmorItem;
import catgirlclaude.slayersim.items.armor.SkeletonMasterArmorItem;
import catgirlclaude.slayersim.items.utility.WandOfAtonementItem;
import catgirlclaude.slayersim.items.weapons.AspectOfTheVoidItem;
import catgirlclaude.slayersim.items.weapons.AtomsplitKatanaItem;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Central registry mapping stable {@code skyblockId} strings to {@link SkyblockItem} definitions.
 */
public final class ItemRegistry {

    private static final Map<String, SkyblockItem> ITEMS = new LinkedHashMap<>();

    private ItemRegistry() {
    }

    public static void register(SkyblockItem item) {
        String id = item.getSkyblockId().toUpperCase(Locale.ROOT);
        if (ITEMS.containsKey(id)) {
            throw new IllegalStateException("Duplicate SkyblockItem ID: " + id);
        }
        ITEMS.put(id, item);
    }

    public static void registerDefaults() {
        if (!ITEMS.isEmpty()) {
            return;
        }
        register(new AspectOfTheVoidItem());
        register(new AtomsplitKatanaItem());
        register(new JujuShortbowItem());
        register(FinalDestinationArmorItem.helmet());
        register(FinalDestinationArmorItem.chestplate());
        register(FinalDestinationArmorItem.leggings());
        register(FinalDestinationArmorItem.boots());
        register(ShadowAssassinArmorItem.helmet(false));
        register(ShadowAssassinArmorItem.chestplate(false));
        register(ShadowAssassinArmorItem.leggings(false));
        register(ShadowAssassinArmorItem.boots(false));
        register(ShadowAssassinArmorItem.helmet(true));
        register(ShadowAssassinArmorItem.chestplate(true));
        register(ShadowAssassinArmorItem.leggings(true));
        register(ShadowAssassinArmorItem.boots(true));
        register(SkeletonMasterArmorItem.helmet());
        register(SkeletonMasterArmorItem.chestplate());
        register(SkeletonMasterArmorItem.leggings());
        register(SkeletonMasterArmorItem.boots());
        register(new WandOfAtonementItem());
        MentionedItems.registerAll();
    }

    public static SkyblockItem get(String id) {
        if (id == null) {
            return null;
        }
        return ITEMS.get(id.toUpperCase(Locale.ROOT));
    }

    public static ItemDef resolve(ItemStack stack) {
        ItemData data = ItemData.readFrom(stack);
        if (data == null) {
            return null;
        }
        SkyblockItem item = get(data.id());
        if (item == null) {
            return null;
        }
        return new ItemDef(item, data);
    }

    public static ItemStack createStack(String id) {
        SkyblockItem item = get(id);
        return item == null ? ItemStack.EMPTY : item.createItemStack();
    }

    public static ItemStack createStack(String id, Consumer<ItemData.Builder> customizer) {
        SkyblockItem item = get(id);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemData.Builder builder = item.createDefaultData().toBuilder();
        customizer.accept(builder);
        return item.createItemStack(builder.build());
    }

    public static Set<String> allIds() {
        return Collections.unmodifiableSet(ITEMS.keySet());
    }

    public static Collection<SkyblockItem> allItems() {
        return Collections.unmodifiableCollection(ITEMS.values());
    }
}
