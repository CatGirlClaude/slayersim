package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure catalog organization model and inventory spawning helpers for the revamped
 * Centauri Item Catalog ({@link SandboxCatalogGui}).
 */
public final class CatalogModel {

    public enum CatalogCategory {
        WEAPONS("weapons", "Weapons", "Swords, Bows, Shortbows, and Wands."),
        ARMOR("armor", "Armor", "Full sets, fragged variants, and Dungeon armor."),
        COLLECTIONS("collections", "Collection Items", "Collection materials and their enchanted forms."),
        MISCELLANEOUS("miscellaneous", "Miscellaneous", "Utility items, crafting ingredients, and other items."),
        UPGRADES("upgrades", "Upgrades & Stones", "Potato Books, Recombobulator, and Power Stones."),
        ACCESSORIES("accessories", "Accessories", "Talismans, Rings, Artifacts, and Relics."),
        EQUIPMENT("equipment", "Equipment", "Necklaces, Cloaks, Belts, and Gloves.");

        private final String id;
        private final String displayName;
        private final String description;

        CatalogCategory(String id, String displayName, String description) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
        }

        public String getId() {
            return id;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDescription() {
            return description;
        }
    }

    public record UpgradeFamily(String id, String displayName, List<String> itemIds) {
        public List<SkyblockItem> resolveItems() {
            List<SkyblockItem> resolved = new ArrayList<>();
            for (String itemId : itemIds) {
                SkyblockItem item = ItemRegistry.get(itemId);
                if (item != null) {
                    resolved.add(item);
                }
            }
            return resolved;
        }
    }

    public record ArmorSetEntry(
            String setId,
            String baseSetId,
            String displayName,
            boolean fragged,
            boolean dungeonMobArmor,
            List<SkyblockItem> pieces
    ) {
        public SkyblockItem representativePiece() {
            for (ItemCategory target : List.of(
                    ItemCategory.HELMET,
                    ItemCategory.CHESTPLATE,
                    ItemCategory.LEGGINGS,
                    ItemCategory.BOOTS
            )) {
                for (SkyblockItem piece : pieces) {
                    if (piece.getCategory() == target) {
                        return piece;
                    }
                }
            }
            return pieces.getFirst();
        }
    }

    private static final Set<String> UPGRADE_ITEM_IDS = Set.of(
            "HOT_POTATO_BOOK",
            "FUMING_POTATO_BOOK",
            "THE_ART_OF_WAR",
            "RECOMBOBULATOR_3000"
    );

    private static final List<UpgradeFamily> BASE_UPGRADE_FAMILIES = List.of(
            new UpgradeFamily("wheat", "Wheat", List.of("WHEAT", "ENCHANTED_WHEAT", "ENCHANTED_HAY_BLOCK")),
            new UpgradeFamily("iron", "Iron Ingot", List.of("IRON_INGOT", "ENCHANTED_IRON", "ENCHANTED_IRON_BLOCK")),
            new UpgradeFamily("gold", "Gold Ingot", List.of("GOLD_INGOT", "ENCHANTED_GOLD", "ENCHANTED_GOLD_BLOCK")),
            new UpgradeFamily("redstone", "Redstone Dust", List.of("REDSTONE", "ENCHANTED_REDSTONE", "ENCHANTED_REDSTONE_BLOCK")),
            new UpgradeFamily("emerald", "Emerald", List.of("EMERALD", "ENCHANTED_EMERALD", "ENCHANTED_EMERALD_BLOCK")),
            new UpgradeFamily("slime", "Slimeball", List.of("SLIME_BALL", "ENCHANTED_SLIME_BALL", "ENCHANTED_SLIME_BLOCK")),
            new UpgradeFamily("ice", "Ice", List.of("ICE", "ENCHANTED_ICE", "ENCHANTED_PACKED_ICE")),
            new UpgradeFamily("sand", "Sand", List.of("SAND", "ENCHANTED_SAND")),
            new UpgradeFamily("gunpowder", "Gunpowder", List.of("SULPHUR", "ENCHANTED_GUNPOWDER", "ENCHANTED_FIREWORK_ROCKET")),
            new UpgradeFamily("string", "String", List.of("STRING", "ENCHANTED_STRING")),
            new UpgradeFamily("cactus", "Cactus", List.of("CACTUS", "ENCHANTED_CACTUS_GREEN", "ENCHANTED_CACTUS"))
    );

    private static volatile List<UpgradeFamily> upgradeFamiliesCache;
    private static volatile Map<String, UpgradeFamily> itemIdToFamilyCache;

    private CatalogModel() {
    }

    private static void ensureFamiliesLoaded() {
        if (upgradeFamiliesCache != null) {
            return;
        }
        CollectionRegistry.loadDefaults();
        List<UpgradeFamily> families = new ArrayList<>(BASE_UPGRADE_FAMILIES);
        Map<String, UpgradeFamily> lookup = new LinkedHashMap<>();
        for (UpgradeFamily family : families) {
            for (String itemId : family.itemIds()) {
                lookup.put(itemId, family);
            }
        }
        for (CollectionDef def : CollectionRegistry.allRegular()) {
            List<String> rawIds = def.upgradeFamilyIds();
            if (rawIds.size() < 2) {
                continue;
            }
            List<String> available = new ArrayList<>();
            boolean overlapsExisting = false;
            for (String itemId : rawIds) {
                if (lookup.containsKey(itemId)) {
                    overlapsExisting = true;
                    break;
                }
                if (ItemRegistry.get(itemId) != null) {
                    available.add(itemId);
                }
            }
            if (overlapsExisting || available.size() < 2) {
                continue;
            }
            UpgradeFamily fam = new UpgradeFamily(def.id().toLowerCase(java.util.Locale.ROOT), def.displayName(), List.copyOf(available));
            families.add(fam);
            for (String itemId : available) {
                lookup.put(itemId, fam);
            }
        }
        upgradeFamiliesCache = List.copyOf(families);
        itemIdToFamilyCache = Map.copyOf(lookup);
    }

    public static List<UpgradeFamily> getUpgradeFamilies() {
        ensureFamiliesLoaded();
        return upgradeFamiliesCache;
    }

    public static UpgradeFamily findUpgradeFamily(String skyblockId) {
        if (skyblockId == null) {
            return null;
        }
        ensureFamiliesLoaded();
        return itemIdToFamilyCache.get(skyblockId);
    }

    public static int getPreviewStackCount(UpgradeFamily family) {
        if (family == null) {
            return 1;
        }
        int count = family.resolveItems().size();
        return Math.clamp(Math.max(1, count), 1, 99);
    }

    public static boolean isCollectionItem(SkyblockItem item) {
        if (item == null) {
            return false;
        }
        ensureFamiliesLoaded();
        String id = item.getSkyblockId();
        return item.getCategory() == ItemCategory.MATERIAL
                || CollectionRegistry.findByItemId(id) != null
                || itemIdToFamilyCache.containsKey(id);
    }

    public static CatalogCategory classify(SkyblockItem item) {
        if (item == null) {
            return CatalogCategory.MISCELLANEOUS;
        }
        ItemCategory cat = item.getCategory();
        if (cat.isWeapon() || cat == ItemCategory.DEPLOYABLE) {
            return CatalogCategory.WEAPONS;
        }
        if (cat.isArmor()) {
            return CatalogCategory.ARMOR;
        }
        if (cat == ItemCategory.POWER_STONE || UPGRADE_ITEM_IDS.contains(item.getSkyblockId())) {
            return CatalogCategory.UPGRADES;
        }
        if (cat == ItemCategory.ACCESSORY) {
            return CatalogCategory.ACCESSORIES;
        }
        if (cat.isEquipment()) {
            return CatalogCategory.EQUIPMENT;
        }
        if (isCollectionItem(item)) {
            return CatalogCategory.COLLECTIONS;
        }
        return CatalogCategory.MISCELLANEOUS;
    }

    public static List<SkyblockItem> getItemsForCategory(CatalogCategory category) {
        List<SkyblockItem> result = new ArrayList<>();
        Set<String> seenFamilies = new LinkedHashSet<>();
        for (SkyblockItem item : ItemRegistry.allItems()) {
            if (classify(item) != category) {
                continue;
            }
            if (category == CatalogCategory.COLLECTIONS) {
                UpgradeFamily family = findUpgradeFamily(item.getSkyblockId());
                if (family != null) {
                    if (seenFamilies.add(family.id())) {
                        List<SkyblockItem> members = family.resolveItems();
                        if (!members.isEmpty()) {
                            result.add(members.getFirst());
                        }
                    }
                    continue;
                }
            }
            result.add(item);
        }
        return result;
    }

    public static List<ArmorSetEntry> getArmorSets() {
        Map<String, List<SkyblockItem>> grouped = new LinkedHashMap<>();
        for (SkyblockItem item : ItemRegistry.allItems()) {
            if (!item.getCategory().isArmor()) {
                continue;
            }
            String setId = item instanceof WearableItem w && w.getSetId() != null
                    ? w.getSetId()
                    : item.getSkyblockId();
            grouped.computeIfAbsent(setId, k -> new ArrayList<>()).add(item);
        }

        List<ArmorSetEntry> baseEntries = new ArrayList<>();
        List<ArmorSetEntry> fraggedEntries = new ArrayList<>();

        for (Map.Entry<String, List<SkyblockItem>> entry : grouped.entrySet()) {
            List<SkyblockItem> pieces = new ArrayList<>(entry.getValue());
            pieces.sort(Comparator.comparingInt(p -> armorPieceOrder(p.getCategory())));
            SkyblockItem first = pieces.getFirst();
            boolean fragged = first instanceof WearableItem w && w.isFragged();
            boolean dungeonMob = first instanceof WearableItem w && w.isDungeonMobArmor();
            String baseSetId = first instanceof WearableItem w && w.getBaseSetId() != null
                    ? w.getBaseSetId()
                    : entry.getKey();
            String displayName = deriveSetDisplayName(entry.getKey(), first);
            ArmorSetEntry setEntry = new ArmorSetEntry(entry.getKey(), baseSetId, displayName, fragged, dungeonMob, List.copyOf(pieces));
            if (fragged) {
                fraggedEntries.add(setEntry);
            } else {
                baseEntries.add(setEntry);
            }
        }

        // Order each fragged set directly next to its matching base set
        List<ArmorSetEntry> ordered = new ArrayList<>(baseEntries.size() + fraggedEntries.size());
        Set<String> placedFragged = new LinkedHashSet<>();
        for (ArmorSetEntry base : baseEntries) {
            ordered.add(base);
            for (ArmorSetEntry frag : fraggedEntries) {
                if (frag.baseSetId().equalsIgnoreCase(base.setId()) && placedFragged.add(frag.setId())) {
                    ordered.add(frag);
                }
            }
        }
        for (ArmorSetEntry frag : fraggedEntries) {
            if (placedFragged.add(frag.setId())) {
                ordered.add(frag);
            }
        }
        return ordered;
    }

    private static int armorPieceOrder(ItemCategory category) {
        return switch (category) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
            default -> 4;
        };
    }

    private static String deriveSetDisplayName(String setId, SkyblockItem firstPiece) {
        String raw = firstPiece.getDisplayName();
        for (String suffix : List.of(" Helmet", " Chestplate", " Leggings", " Boots")) {
            if (raw.endsWith(suffix)) {
                return raw.substring(0, raw.length() - suffix.length()) + " Armor";
            }
        }
        return setId;
    }

    public static ItemData buildPieceData(SkyblockItem item, int dungeonStatBoost, DungeonFloor floor) {
        ItemData.Builder builder = item.createDefaultData().toBuilder();
        if (item instanceof WearableItem w && w.isDungeonMobArmor()) {
            builder.dungeonStatBoost(dungeonStatBoost);
            if (floor != null) {
                builder.dungeonFloor(floor);
            }
        }
        return builder.build();
    }

    /**
     * Counts how many slots in the 36-slot main inventory (excluding SkyBlock Menu slot 8)
     * would be filled by Shift-Left-Click.
     */
    public static int countEmptyInventorySlotsExcludingMenu(boolean[] occupiedSlots36) {
        int empty = 0;
        for (int i = 0; i < Math.min(36, occupiedSlots36.length); i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (!occupiedSlots36[i]) {
                empty++;
            }
        }
        return empty;
    }

    public static void giveCatalogItem(
            ServerPlayer player,
            SkyblockItem item,
            int dungeonStatBoost,
            DungeonFloor floor,
            ServerGui.ClickAction action
    ) {
        if (action == ServerGui.ClickAction.SHIFT_LEFT) {
            int filled = fillEmptyInventorySlots(player, item, dungeonStatBoost, floor);
            if (filled > 0) {
                playSpawnSound(player, 1.25f);
                player.sendSystemMessage(MenuIcons.plain(
                        "Filled " + filled + " inventory slot(s) with " + item.getDisplayName() + ".",
                        ChatFormatting.GREEN
                ));
            } else {
                player.sendSystemMessage(MenuIcons.plain("No empty inventory slots available!", ChatFormatting.RED));
            }
            return;
        }

        int count = action == ServerGui.ClickAction.RIGHT && item.isStackable() ? 64 : 1;
        ItemStack stack = createConfiguredStack(item, dungeonStatBoost, floor, count);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        playSpawnSound(player, 1.15f);
        String qty = count > 1 ? " x" + count : "";
        player.sendSystemMessage(MenuIcons.plain("Added " + item.getDisplayName() + qty + " to inventory.", ChatFormatting.GREEN));
    }

    public static void giveFullArmorSet(
            ServerPlayer player,
            ArmorSetEntry entry,
            int dungeonStatBoost,
            DungeonFloor floor
    ) {
        for (SkyblockItem piece : entry.pieces()) {
            ItemStack stack = createConfiguredStack(piece, dungeonStatBoost, floor, 1);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        playSpawnSound(player, 1.3f);
        player.sendSystemMessage(MenuIcons.plain("Added " + entry.displayName() + " to inventory.", ChatFormatting.GREEN));
    }

    private static int fillEmptyInventorySlots(
            ServerPlayer player,
            SkyblockItem item,
            int dungeonStatBoost,
            DungeonFloor floor
    ) {
        Inventory inv = player.getInventory();
        int countPerSlot = item.isStackable() ? 64 : 1;
        int filled = 0;
        for (int slot = 0; slot < 36; slot++) {
            if (slot == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (inv.getItem(slot).isEmpty()) {
                inv.setItem(slot, createConfiguredStack(item, dungeonStatBoost, floor, countPerSlot));
                filled++;
            }
        }
        return filled;
    }

    private static ItemStack createConfiguredStack(
            SkyblockItem item,
            int dungeonStatBoost,
            DungeonFloor floor,
            int count
    ) {
        ItemData data = buildPieceData(item, dungeonStatBoost, floor);
        ItemStack stack = item.createItemStack(data);
        int clamped = Math.clamp(count, 1, stack.getMaxStackSize());
        stack.setCount(clamped);
        return stack;
    }

    private static void playSpawnSound(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.45f, pitch);
    }
}
