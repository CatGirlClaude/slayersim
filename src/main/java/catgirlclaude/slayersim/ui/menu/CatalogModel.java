package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.DungeonFloor;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SimpleWearableItem;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WearableItem;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure catalog organization model, filtering/sorting helpers, armor set preview builder,
 * and inventory spawning helpers for the Centauri Item Catalog ({@link SandboxCatalogGui}).
 */
public final class CatalogModel {

    public enum CatalogCategory {
        WEAPONS("weapons", "Weapons", "Swords, Bows, Shortbows, and Wands."),
        ARMOR("armor", "Armor", "Armor sets and standalone pieces."),
        PETS("pets", "Pets", "Pets, Pet Items, and Kat upgrade items."),
        COLLECTIONS("collections", "Collection Items", "Collection materials and their enchanted forms."),
        MISCELLANEOUS("miscellaneous", "Miscellaneous", "Utility items, crafting ingredients, and other items."),
        UPGRADES("upgrades", "Upgrades & Stones", "Upgrade books, Reforge Stones, and Power Stones."),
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

    public enum SortMode {
        A_TO_Z("A to Z"),
        Z_TO_A("Z to A"),
        RARITY("Rarity");

        private final String label;

        SortMode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public SortMode next() {
            SortMode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public SortMode previous() {
            SortMode[] all = values();
            return all[Math.floorMod(ordinal() - 1, all.length)];
        }
    }

    public record CatalogViewState(int page, SortMode sort, Rarity rarityFilter, String searchQuery) {
        public static final CatalogViewState DEFAULT = new CatalogViewState(0, SortMode.A_TO_Z, null, "");

        public CatalogViewState {
            sort = sort == null ? SortMode.A_TO_Z : sort;
            searchQuery = searchQuery == null ? "" : searchQuery.trim();
        }

        public CatalogViewState withPage(int nextPage) {
            return new CatalogViewState(Math.max(0, nextPage), sort, rarityFilter, searchQuery);
        }

        public CatalogViewState withSort(SortMode nextSort) {
            return new CatalogViewState(0, nextSort, rarityFilter, searchQuery);
        }

        public CatalogViewState withRarityFilter(Rarity nextFilter) {
            return new CatalogViewState(0, sort, nextFilter, searchQuery);
        }

        public CatalogViewState withSearchQuery(String nextQuery) {
            return new CatalogViewState(0, sort, rarityFilter, nextQuery);
        }
    }

    public record UpgradeFamily(String id, String displayName, List<String> itemIds, boolean preferHighestRepresentative) {
        public UpgradeFamily(String id, String displayName, List<String> itemIds) {
            this(id, displayName, itemIds, false);
        }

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

        public SkyblockItem representativeItem() {
            List<SkyblockItem> resolved = resolveItems();
            if (resolved.isEmpty()) {
                return null;
            }
            return preferHighestRepresentative ? resolved.getLast() : resolved.getFirst();
        }
    }

    public record ArmorSetEntry(
            String setId,
            String baseSetId,
            String displayName,
            boolean fragged,
            boolean dungeonMobArmor,
            List<DungeonFloor> obtainableFloors,
            List<SkyblockItem> pieces
    ) {
        public ArmorSetEntry(
                String setId,
                String baseSetId,
                String displayName,
                boolean fragged,
                boolean dungeonMobArmor,
                List<SkyblockItem> pieces
        ) {
            this(setId, baseSetId, displayName, fragged, dungeonMobArmor,
                    resolveObtainableFloors(pieces, dungeonMobArmor), pieces);
        }

        private static List<DungeonFloor> resolveObtainableFloors(List<SkyblockItem> pieces, boolean dungeonMobArmor) {
            if (!dungeonMobArmor || pieces == null || pieces.isEmpty()) {
                return List.of();
            }
            for (SkyblockItem piece : pieces) {
                if (piece instanceof WearableItem w) {
                    List<DungeonFloor> floors = w.getObtainableDungeonFloors();
                    if (floors != null && !floors.isEmpty()) {
                        return List.copyOf(floors);
                    }
                }
            }
            return List.of(DungeonFloor.values());
        }

        /**
         * Returns Helmet first, falling back to Chestplate -> Leggings -> Boots.
         */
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

        /**
         * Returns the highest rarity across all pieces in the set (evaluated Helmet -> Chestplate -> Leggings -> Boots).
         */
        public Rarity displayRarity() {
            Rarity best = Rarity.COMMON;
            boolean any = false;
            for (ItemCategory target : List.of(
                    ItemCategory.HELMET,
                    ItemCategory.CHESTPLATE,
                    ItemCategory.LEGGINGS,
                    ItemCategory.BOOTS
            )) {
                for (SkyblockItem piece : pieces) {
                    if (piece.getCategory() == target) {
                        Rarity r = piece.getBaseRarity();
                        if (!any || r.ordinal() > best.ordinal()) {
                            best = r;
                            any = true;
                        }
                    }
                }
            }
            if (!any && !pieces.isEmpty()) {
                return pieces.getFirst().getBaseRarity();
            }
            return best;
        }
    }

    private static final List<String> ARMOR_PIECE_SUFFIXES = List.of(
            " Helmet", " Chestplate", " Leggings", " Boots",
            " Mask", " Hat", " Crown", " Hood", " Cap", " Visor",
            " Shirt", " Tunic", " Vest",
            " Pants", " Trousers", " Trunks",
            " Sandals", " Slippers", " Shoes", " Striders"
    );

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

    private static final List<UpgradeFamily> NON_COLLECTION_FAMILIES = List.of(
            // Weapons
            new UpgradeFamily("enderman_katana", "Enderman Katanas",
                    List.of("VOIDWALKER_KATANA", "VOIDEDGE_KATANA", "VORPAL_KATANA", "ATOMSPLIT_KATANA"), true),
            new UpgradeFamily("healing_wand", "Healing Wands",
                    List.of("WAND_OF_HEALING", "WAND_OF_MENDING", "WAND_OF_RESTORATION", "WAND_OF_ATONEMENT"), true),
            new UpgradeFamily("zombie_slayer_sword", "Zombie Slayer Swords",
                    List.of("REVENANT_SWORD", "REAPER_SWORD", "AXE_OF_THE_SHREDDED"), true),
            new UpgradeFamily("spider_slayer_sword", "Spider Slayer Swords",
                    List.of("RECLUSE_FANG", "TARANTULA_FANG", "SCORPION_FOIL"), true),
            new UpgradeFamily("wolf_slayer_sword", "Wolf Slayer Swords",
                    List.of("SHAMAN_SWORD", "POOCH_SWORD"), true),
            new UpgradeFamily("ice_scythe", "Ice Scythes",
                    List.of("FROZEN_SCYTHE", "GLACIAL_SCYTHE"), true),
            // Accessories
            new UpgradeFamily("accretion_accessory", "Accretion",
                    List.of("ACCRETION_TALISMAN", "ACCRETION_RING", "ACCRETION_ARTIFACT"), true),
            new UpgradeFamily("blood_donor_accessory", "Blood Donor",
                    List.of("BLOOD_DONOR_TALISMAN", "BLOOD_DONOR_RING", "BLOOD_DONOR_ARTIFACT"), true),
            new UpgradeFamily("feather_accessory", "Feather",
                    List.of("FEATHER_TALISMAN", "FEATHER_RING", "FEATHER_ARTIFACT"), true),
            new UpgradeFamily("glacial_accessory", "Glacial",
                    List.of("GLACIAL_TALISMAN", "GLACIAL_RING", "GLACIAL_ARTIFACT"), true),
            new UpgradeFamily("haste_accessory", "Haste",
                    List.of("HASTE_RING", "HASTE_ARTIFACT"), true),
            new UpgradeFamily("healing_accessory", "Healing",
                    List.of("HEALING_TALISMAN", "HEALING_RING"), true),
            new UpgradeFamily("honeycomb_accessory", "Honeycomb",
                    List.of("HONEYCOMB_TALISMAN", "HONEYCOMB_RING", "HONEYCOMB_ARTIFACT"), true),
            new UpgradeFamily("hotspot_accessory", "Hotspot",
                    List.of("HOTSPOT_TALISMAN", "HOTSPOT_RING", "HOTSPOT_ARTIFACT"), true),
            new UpgradeFamily("fish_bowl_accessory", "Fish Bowl",
                    List.of("SMALL_FISH_BOWL", "MEDIUM_FISH_BOWL", "LARGE_FISH_BOWL"), true),
            new UpgradeFamily("lumberjack_accessory", "Lumberjack",
                    List.of("LUMBERJACK_TALISMAN", "LUMBERJACK_RING", "LUMBERJACK_ARTIFACT"), true),
            new UpgradeFamily("personal_compactor", "Personal Compactor",
                    List.of("PERSONAL_COMPACTOR_4000", "PERSONAL_COMPACTOR_5000", "PERSONAL_COMPACTOR_6000", "PERSONAL_COMPACTOR_7000"), true),
            new UpgradeFamily("personal_deletor", "Personal Deletor",
                    List.of("PERSONAL_DELETOR_4000", "PERSONAL_DELETOR_5000", "PERSONAL_DELETOR_6000", "PERSONAL_DELETOR_7000"), true),
            new UpgradeFamily("piggy_bank", "Piggy Bank",
                    List.of("BROKEN_PIGGY_BANK", "CRACKED_PIGGY_BANK", "PIGGY_BANK"), true),
            new UpgradeFamily("potion_affinity_accessory", "Potion Affinity",
                    List.of("POTION_AFFINITY_TALISMAN", "RING_POTION_AFFINITY", "ARTIFACT_POTION_AFFINITY"), true),
            new UpgradeFamily("power_accessory", "Power",
                    List.of("POWER_TALISMAN", "POWER_RING", "POWER_ARTIFACT"), true),
            new UpgradeFamily("pressure_accessory", "Pressure",
                    List.of("PRESSURE_TALISMAN", "PRESSURE_RING", "PRESSURE_ARTIFACT"), true),
            new UpgradeFamily("sea_creature_accessory", "Sea Creature",
                    List.of("SEA_CREATURE_TALISMAN", "SEA_CREATURE_RING", "SEA_CREATURE_ARTIFACT"), true),
            new UpgradeFamily("speed_accessory", "Speed",
                    List.of("SPEED_TALISMAN", "SPEED_RING", "SPEED_ARTIFACT"), true),
            // Miscellaneous
            new UpgradeFamily("backpack", "Backpacks",
                    List.of("SMALL_BACKPACK", "MEDIUM_BACKPACK", "LARGE_BACKPACK", "GREATER_BACKPACK", "JUMBO_BACKPACK"), true),
            new UpgradeFamily("enchanted_chest", "Minion Storage",
                    List.of("SMALL_ENCHANTED_CHEST", "MEDIUM_ENCHANTED_CHEST", "LARGE_ENCHANTED_CHEST"), true)
    );

    private static final List<String> SACK_TIER_PREFIXES = List.of(
            "LARGE_ENCHANTED_", "BEGINNER_", "SMALL_", "MEDIUM_", "LARGE_"
    );

    private static volatile List<UpgradeFamily> upgradeFamiliesCache;
    private static volatile Map<String, UpgradeFamily> itemIdToFamilyCache;
    private static volatile Set<String> collectionFamilyItemIdsCache;

    private CatalogModel() {
    }

    private static void ensureFamiliesLoaded() {
        if (upgradeFamiliesCache != null) {
            return;
        }
        CollectionRegistry.loadDefaults();
        List<UpgradeFamily> families = new ArrayList<>(BASE_UPGRADE_FAMILIES);
        Map<String, UpgradeFamily> lookup = new LinkedHashMap<>();
        Set<String> collectionIds = new LinkedHashSet<>();
        for (UpgradeFamily family : families) {
            for (String itemId : family.itemIds()) {
                lookup.put(itemId, family);
                collectionIds.add(itemId);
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
            UpgradeFamily fam = new UpgradeFamily(def.id().toLowerCase(Locale.ROOT), def.displayName(), List.copyOf(available));
            families.add(fam);
            for (String itemId : available) {
                lookup.put(itemId, fam);
                collectionIds.add(itemId);
            }
        }

        // Curated non-collection families (Weapons, Accessories, Backpacks, Minion Storage)
        for (UpgradeFamily candidate : NON_COLLECTION_FAMILIES) {
            registerNonCollectionFamily(candidate, families, lookup);
        }

        // Dynamic Sack families grouped by sack base key and ordered Beginner -> Small -> Medium -> Large -> Large Enchanted
        Map<String, List<String>> sackGroups = new LinkedHashMap<>();
        for (SkyblockItem item : ItemRegistry.allItems()) {
            if (item.getCategory() != ItemCategory.MISC) {
                continue;
            }
            String id = item.getSkyblockId();
            if (!id.endsWith("_SACK") || lookup.containsKey(id) || collectionIds.contains(id)) {
                continue;
            }
            String matchedPrefix = findSackTierPrefix(id);
            if (matchedPrefix == null) {
                continue;
            }
            String baseKey = id.substring(matchedPrefix.length(), id.length() - "_SACK".length());
            if (!baseKey.isEmpty()) {
                sackGroups.computeIfAbsent(baseKey, k -> new ArrayList<>()).add(id);
            }
        }
        for (Map.Entry<String, List<String>> entry : sackGroups.entrySet()) {
            List<String> ids = entry.getValue();
            if (ids.size() < 2) {
                continue;
            }
            ids.sort(Comparator.comparingInt(CatalogModel::sackTierOrder));
            String familyId = "sack_" + entry.getKey().toLowerCase(Locale.ROOT);
            String displayName = formatTitleCase(entry.getKey()) + " Sack";
            registerNonCollectionFamily(
                    new UpgradeFamily(familyId, displayName, List.copyOf(ids), true),
                    families,
                    lookup
            );
        }

        collectionFamilyItemIdsCache = Set.copyOf(collectionIds);
        upgradeFamiliesCache = List.copyOf(families);
        itemIdToFamilyCache = Map.copyOf(lookup);
    }

    private static void registerNonCollectionFamily(
            UpgradeFamily candidate,
            List<UpgradeFamily> families,
            Map<String, UpgradeFamily> lookup
    ) {
        List<String> available = new ArrayList<>();
        for (String itemId : candidate.itemIds()) {
            if (lookup.containsKey(itemId)) {
                return;
            }
            if (ItemRegistry.get(itemId) != null) {
                available.add(itemId);
            }
        }
        if (available.size() < 2) {
            return;
        }
        UpgradeFamily fam = new UpgradeFamily(
                candidate.id(),
                candidate.displayName(),
                List.copyOf(available),
                candidate.preferHighestRepresentative()
        );
        families.add(fam);
        for (String itemId : available) {
            lookup.put(itemId, fam);
        }
    }

    private static String findSackTierPrefix(String id) {
        for (String prefix : SACK_TIER_PREFIXES) {
            if (id.startsWith(prefix)) {
                return prefix;
            }
        }
        return null;
    }

    private static int sackTierOrder(String id) {
        if (id.startsWith("BEGINNER_")) {
            return 0;
        }
        if (id.startsWith("SMALL_")) {
            return 1;
        }
        if (id.startsWith("MEDIUM_")) {
            return 2;
        }
        if (id.startsWith("LARGE_ENCHANTED_")) {
            return 4;
        }
        if (id.startsWith("LARGE_")) {
            return 3;
        }
        return 5;
    }

    private static String formatTitleCase(String snakeCase) {
        String[] parts = snakeCase.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return sb.toString();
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
                || collectionFamilyItemIdsCache.contains(id);
    }

    private static boolean isUpgradeItem(SkyblockItem item) {
        ItemCategory cat = item.getCategory();
        if (cat == ItemCategory.POWER_STONE || UPGRADE_ITEM_IDS.contains(item.getSkyblockId())) {
            return true;
        }
        if (cat != ItemCategory.MISC || isCollectionItem(item)) {
            return false;
        }
        int checkedNonBlank = 0;
        for (Component line : item.getExtraLore(item.createDefaultData())) {
            String trimmed = line.getString().trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if ("Reforge Stone".equals(trimmed) || "Combinable in Anvil".equals(trimmed)) {
                return true;
            }
            checkedNonBlank++;
            if (checkedNonBlank >= 2) {
                break;
            }
        }
        return false;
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
        if (cat == ItemCategory.PET_ITEM
                || "KAT_FLOWER".equals(item.getSkyblockId())
                || "KAT_BOUQUET".equals(item.getSkyblockId())) {
            return CatalogCategory.PETS;
        }
        if (isUpgradeItem(item)) {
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
            if (category != CatalogCategory.ARMOR) {
                UpgradeFamily family = findUpgradeFamily(item.getSkyblockId());
                if (family != null) {
                    if (seenFamilies.add(family.id())) {
                        SkyblockItem rep = family.representativeItem();
                        if (rep != null && classify(rep) == category) {
                            result.add(rep);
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
            String displayName = deriveSetDisplayName(pieces);
            ArmorSetEntry setEntry = new ArmorSetEntry(
                    entry.getKey(), baseSetId, displayName, fragged, dungeonMob, List.copyOf(pieces));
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

    public static List<ArmorSetEntry> filterAndSortArmorSets(List<ArmorSetEntry> entries, CatalogViewState state) {
        CatalogViewState active = state == null ? CatalogViewState.DEFAULT : state;
        String query = active.searchQuery().toLowerCase(Locale.ROOT);
        Rarity filter = active.rarityFilter();

        List<ArmorSetEntry> filtered = new ArrayList<>();
        for (ArmorSetEntry entry : entries) {
            if (filter != null && entry.displayRarity() != filter) {
                continue;
            }
            if (!query.isEmpty() && !matchesArmorQuery(entry, query)) {
                continue;
            }
            filtered.add(entry);
        }

        Comparator<ArmorSetEntry> alpha = Comparator
                .comparing((ArmorSetEntry e) -> normalizeSortName(e.displayName()), String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(e -> e.fragged() ? 1 : 0);

        Comparator<ArmorSetEntry> cmp = switch (active.sort()) {
            case A_TO_Z -> alpha;
            case Z_TO_A -> Comparator
                    .comparing((ArmorSetEntry e) -> normalizeSortName(e.displayName()), String.CASE_INSENSITIVE_ORDER.reversed())
                    .thenComparingInt(e -> e.fragged() ? 1 : 0);
            case RARITY -> Comparator
                    .comparingInt((ArmorSetEntry e) -> e.displayRarity().ordinal()).reversed()
                    .thenComparing(alpha);
        };
        filtered.sort(cmp);
        return filtered;
    }

    public static List<SkyblockItem> filterAndSortItems(List<SkyblockItem> items, CatalogViewState state) {
        CatalogViewState active = state == null ? CatalogViewState.DEFAULT : state;
        String query = active.searchQuery().toLowerCase(Locale.ROOT);
        Rarity filter = active.rarityFilter();

        List<SkyblockItem> filtered = new ArrayList<>();
        for (SkyblockItem item : items) {
            if (!matchesItemRarity(item, filter)) {
                continue;
            }
            if (!query.isEmpty() && !matchesItemQuery(item, query)) {
                continue;
            }
            filtered.add(item);
        }

        sortItemsInPlace(filtered, active.sort());
        return filtered;
    }

    public static List<SkyblockItem> filterAndSortUpgradeTiers(List<SkyblockItem> tiers, CatalogViewState state) {
        return filterAndSortFlatItems(tiers, state);
    }

    public static List<SkyblockItem> searchAllItems(CatalogViewState state) {
        return filterAndSortFlatItems(ItemRegistry.allItems(), state);
    }

    private static List<SkyblockItem> filterAndSortFlatItems(Iterable<SkyblockItem> source, CatalogViewState state) {
        CatalogViewState active = state == null ? CatalogViewState.DEFAULT : state;
        String query = active.searchQuery().toLowerCase(Locale.ROOT);
        Rarity filter = active.rarityFilter();

        List<SkyblockItem> filtered = new ArrayList<>();
        for (SkyblockItem item : source) {
            if (filter != null && item.getBaseRarity() != filter) {
                continue;
            }
            if (!query.isEmpty() && !item.getDisplayName().toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            filtered.add(item);
        }

        sortItemsInPlace(filtered, active.sort());
        return filtered;
    }

    private static void sortItemsInPlace(List<SkyblockItem> items, SortMode sort) {
        Comparator<SkyblockItem> alpha = Comparator
                .comparing((SkyblockItem i) -> normalizeSortName(i.getDisplayName()), String.CASE_INSENSITIVE_ORDER);

        Comparator<SkyblockItem> cmp = switch (sort) {
            case A_TO_Z -> alpha;
            case Z_TO_A -> alpha.reversed();
            case RARITY -> Comparator
                    .comparingInt((SkyblockItem i) -> i.getBaseRarity().ordinal()).reversed()
                    .thenComparing(alpha);
        };
        items.sort(cmp);
    }

    private static boolean matchesItemRarity(SkyblockItem item, Rarity filter) {
        if (filter == null) {
            return true;
        }
        if (item.getBaseRarity() == filter) {
            return true;
        }
        UpgradeFamily family = findUpgradeFamily(item.getSkyblockId());
        if (family != null) {
            for (SkyblockItem member : family.resolveItems()) {
                if (member.getBaseRarity() == filter) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesArmorQuery(ArmorSetEntry entry, String lowerQuery) {
        if (entry.displayName().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
            return true;
        }
        for (SkyblockItem piece : entry.pieces()) {
            if (piece.getDisplayName().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesItemQuery(SkyblockItem item, String lowerQuery) {
        if (item.getDisplayName().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
            return true;
        }
        UpgradeFamily family = findUpgradeFamily(item.getSkyblockId());
        if (family != null) {
            if (family.displayName().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                return true;
            }
            for (SkyblockItem member : family.resolveItems()) {
                if (member.getDisplayName().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String normalizeSortName(String name) {
        if (name == null) {
            return "";
        }
        String fragPrefix = SkyblockIcons.FRAGMENTED + " ";
        if (name.startsWith(fragPrefix)) {
            return name.substring(fragPrefix.length());
        }
        return name;
    }

    /**
     * Builds the Centauri Armor Catalog preview stack following the armor set display rules:
     * representative piece icon, set rarity color, combined base stats (or 1% minFloor - 50% maxFloor range),
     * full-set/tiered bonuses only on multi-piece sets, requirements preserved, and zero redundant noise.
     */
    public static ItemStack buildArmorSetPreview(ArmorSetEntry entry) {
        SkyblockItem rep = entry.representativePiece();
        Rarity setRarity = entry.displayRarity();

        ItemStack stack = new ItemStack(rep.getVanillaItem());
        stack.set(DataComponents.CUSTOM_NAME, MenuIcons.text(entry.displayName(), setRarity.getColor()));
        stack.set(DataComponents.TOOLTIP_STYLE, setRarity.getTooltipStyleId());
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.UNBREAKABLE, true));

        Identifier modelId = rep.getItemModelId();
        if (modelId != null) {
            stack.set(DataComponents.ITEM_MODEL, modelId);
        }
        if (rep.hasGlint()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        if (rep.getVanillaItem() == Items.PLAYER_HEAD) {
            String hash = rep.getSkullTextureHash();
            if (hash != null && !hash.isBlank()) {
                stack.set(DataComponents.PROFILE, MenuIcons.buildTexturedProfile(hash));
            }
        }
        Integer leatherColor = rep.getLeatherColor();
        if (leatherColor != null) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(leatherColor));
        }

        stack.set(DataComponents.LORE, new ItemLore(buildArmorSetPreviewLore(entry)));
        return stack;
    }

    public static List<Component> buildArmorSetPreviewLore(ArmorSetEntry entry) {
        SkyblockItem rep = entry.representativePiece();
        Rarity setRarity = entry.displayRarity();

        List<Component> lore = new ArrayList<>();
        boolean addedStats = appendCombinedArmorStats(lore, entry);
        if (addedStats) {
            lore.add(Component.empty());
        }

        boolean addedBonuses = appendSetBonuses(lore, entry, rep);
        if (addedBonuses) {
            lore.add(Component.empty());
        }

        List<Component> reqLines = collectRequirements(entry);
        if (!reqLines.isEmpty()) {
            lore.addAll(reqLines);
        }

        boolean multiPiece = entry.pieces().size() > 1;
        boolean dungeon = rep.getCategorySubtitle().toUpperCase(Locale.ROOT).contains("DUNGEON");
        String footerText = multiPiece
                ? setRarity.getDisplayName() + (dungeon ? " DUNGEON ARMOR SET" : " ARMOR SET")
                : setRarity.getDisplayName() + " " + rep.getCategorySubtitle();
        lore.add(Component.literal(footerText).setStyle(
                Style.EMPTY.withItalic(false).withColor(setRarity.getColor()).withBold(true)));

        lore.add(Component.empty());
        if (multiPiece) {
            lore.add(MenuIcons.plain("Left-Click: Give full set", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Right-Click: Pieces & options", ChatFormatting.AQUA));
        } else {
            lore.add(MenuIcons.plain("Left-Click: Give item", ChatFormatting.YELLOW));
            if (entry.dungeonMobArmor()) {
                lore.add(MenuIcons.plain("Right-Click: Customize", ChatFormatting.AQUA));
            }
        }

        return lore;
    }

    private static boolean appendCombinedArmorStats(List<Component> lore, ArmorSetEntry entry) {
        boolean any = false;
        boolean hasBoostRange = entry.dungeonMobArmor() && !entry.obtainableFloors().isEmpty();
        DungeonFloor minFloor = hasBoostRange ? entry.obtainableFloors().getFirst() : null;
        DungeonFloor maxFloor = hasBoostRange ? entry.obtainableFloors().getLast() : null;

        for (Stat stat : ItemLoreBuilder.getLoreStatOrder()) {
            if (hasBoostRange) {
                double minTotal = 0.0;
                double maxTotal = 0.0;
                for (SkyblockItem piece : entry.pieces()) {
                    minTotal += new ItemDef(piece, ItemData.builder(piece.getSkyblockId())
                            .dungeonStatBoost(1).dungeonFloor(minFloor).build())
                            .computeBaseStats().get(stat);
                    maxTotal += new ItemDef(piece, ItemData.builder(piece.getSkyblockId())
                            .dungeonStatBoost(50).dungeonFloor(maxFloor).build())
                            .computeBaseStats().get(stat);
                }
                if (Math.abs(minTotal) < 1e-6 && Math.abs(maxTotal) < 1e-6) {
                    continue;
                }
                any = true;
                String suffix = stat.isPercentage() ? "%" : "";
                String minText = MenuIcons.formatStatNumber(minTotal);
                String maxText = MenuIcons.formatStatNumber(maxTotal);
                String rangeValue = minText.equals(maxText)
                        ? "+" + minText + suffix
                        : "+" + minText + "-" + maxText + suffix;
                lore.add(MenuIcons.line(
                        MenuIcons.text(stat.getDisplayName() + ": ", ChatFormatting.GRAY),
                        MenuIcons.text(rangeValue, stat.getColor())
                ));
            } else {
                double sum = 0.0;
                for (SkyblockItem piece : entry.pieces()) {
                    sum += piece.getBaseStats().get(stat);
                }
                if (Math.abs(sum) < 1e-6) {
                    continue;
                }
                any = true;
                String suffix = stat.isPercentage() ? "%" : "";
                lore.add(MenuIcons.line(
                        MenuIcons.text(stat.getDisplayName() + ": ", ChatFormatting.GRAY),
                        MenuIcons.text("+" + MenuIcons.formatStatNumber(sum) + suffix, stat.getColor())
                ));
            }
        }

        // Sum extra display stats (e.g., Farming Fortune, Sea Creature Chance, Mining Speed, Sweep)
        Map<String, double[]> extraTotals = new LinkedHashMap<>();
        Map<String, String> extraUnits = new LinkedHashMap<>();
        Map<String, ChatFormatting> extraColors = new LinkedHashMap<>();
        for (SkyblockItem piece : entry.pieces()) {
            if (piece instanceof SimpleWearableItem wearable) {
                for (SimpleWearableItem.DisplayStat ds : wearable.getExtraDisplayStats()) {
                    extraTotals.computeIfAbsent(ds.name(), k -> new double[1])[0] += ds.value();
                    extraUnits.putIfAbsent(ds.name(), ds.unit());
                    extraColors.putIfAbsent(ds.name(), ds.color());
                }
            }
        }
        for (Map.Entry<String, double[]> dsEntry : extraTotals.entrySet()) {
            double val = dsEntry.getValue()[0];
            if (Math.abs(val) < 1e-6) {
                continue;
            }
            any = true;
            String name = dsEntry.getKey();
            String unit = extraUnits.getOrDefault(name, "");
            ChatFormatting color = extraColors.getOrDefault(name, ChatFormatting.GREEN);
            lore.add(MenuIcons.line(
                    MenuIcons.text(name + ": ", ChatFormatting.GRAY),
                    MenuIcons.text("+" + MenuIcons.formatStatNumber(val) + unit, color)
            ));
        }

        return any;
    }

    private static boolean appendSetBonuses(List<Component> lore, ArmorSetEntry entry, SkyblockItem rep) {
        List<Component> rawExtra = rep.getExtraLore(rep.createDefaultData());
        if (rawExtra.isEmpty()) {
            return false;
        }
        List<List<Component>> sections = splitSections(rawExtra);
        List<List<Component>> kept = new ArrayList<>();
        boolean multiPiece = entry.pieces().size() > 1;
        boolean lastWasFullSet = false;

        for (List<Component> section : sections) {
            if (isUnwantedPreviewSection(section)) {
                lastWasFullSet = false;
                continue;
            }
            String firstLine = section.getFirst().getString().trim();
            if (!multiPiece) {
                kept.add(section);
                continue;
            }
            if (firstLine.startsWith("Full Set Bonus:") || firstLine.startsWith("Tiered Bonus:")) {
                kept.add(section);
                lastWasFullSet = firstLine.startsWith("Full Set Bonus:");
            } else if (firstLine.startsWith("Ability:") && sectionMentionsFullSet(section)) {
                kept.add(section);
                lastWasFullSet = false;
            } else if (lastWasFullSet && isBonusContinuationSection(firstLine)) {
                kept.add(section);
            } else {
                lastWasFullSet = false;
            }
        }

        if (kept.isEmpty()) {
            return false;
        }
        for (int i = 0; i < kept.size(); i++) {
            if (i > 0) {
                lore.add(Component.empty());
            }
            lore.addAll(kept.get(i));
        }
        return true;
    }

    private static List<List<Component>> splitSections(List<Component> lines) {
        List<List<Component>> sections = new ArrayList<>();
        List<Component> current = new ArrayList<>();
        for (Component line : lines) {
            String text = line.getString().trim();
            if (text.isEmpty()) {
                if (!current.isEmpty()) {
                    sections.add(current);
                    current = new ArrayList<>();
                }
                continue;
            }
            if (!current.isEmpty() && isSectionHeader(text)) {
                sections.add(current);
                current = new ArrayList<>();
            }
            current.add(line);
        }
        if (!current.isEmpty()) {
            sections.add(current);
        }
        return sections;
    }

    private static boolean isSectionHeader(String plain) {
        return plain.startsWith("Full Set Bonus:")
                || plain.startsWith("Tiered Bonus:")
                || plain.startsWith("Piece Bonus:")
                || plain.startsWith("Ability:")
                || plain.contains("TIP!");
    }

    private static boolean isUnwantedPreviewSection(List<Component> section) {
        for (Component c : section) {
            String s = c.getString();
            String lower = s.toLowerCase(Locale.ROOT);
            if (s.contains("TIP!")
                    || lower.contains("this item can be reforged")
                    || lower.contains("right-click to view recipes")) {
                return true;
            }
        }
        return false;
    }

    private static boolean sectionMentionsFullSet(List<Component> section) {
        for (Component c : section) {
            if (c.getString().toLowerCase(Locale.ROOT).contains("full set")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBonusContinuationSection(String firstLine) {
        return firstLine.startsWith("Max ")
                || firstLine.contains("Collection:")
                || firstLine.startsWith("+");
    }

    private static List<Component> collectRequirements(ArmorSetEntry entry) {
        Map<String, Component> unique = new LinkedHashMap<>();
        for (SkyblockItem piece : entry.pieces()) {
            for (Component req : piece.getRequirementLore(piece.createDefaultData())) {
                String key = req.getString().trim();
                if (!key.isEmpty()) {
                    unique.putIfAbsent(key, req);
                }
            }
        }
        return List.copyOf(unique.values());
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

    private static String deriveSetDisplayName(List<SkyblockItem> pieces) {
        SkyblockItem first = pieces.getFirst();
        if (pieces.size() == 1) {
            return first.getDisplayName();
        }
        for (SkyblockItem piece : pieces) {
            if (piece instanceof WearableItem w && w.getSetDisplayName() != null && !w.getSetDisplayName().isBlank()) {
                return w.getSetDisplayName();
            }
        }
        String raw = first.getDisplayName();
        for (String suffix : ARMOR_PIECE_SUFFIXES) {
            if (raw.endsWith(suffix)) {
                String base = raw.substring(0, raw.length() - suffix.length());
                return base.endsWith(" Armor") ? base : base + " Armor";
            }
        }
        return raw;
    }

    /**
     * Strips noisy SkyBlock tutorial/reforge/recipe/equip hints from non-armor catalog preview lore
     * while preserving stats, abilities, requirements, and the rarity footer.
     */
    public static List<Component> sanitizeCatalogPreviewLore(List<Component> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        List<Component> cleaned = new ArrayList<>(lines.size());
        boolean skippingTipParagraph = false;
        for (Component line : lines) {
            String plain = line.getString().trim();
            if (plain.isEmpty()) {
                skippingTipParagraph = false;
                if (!cleaned.isEmpty() && !cleaned.getLast().getString().isBlank()) {
                    cleaned.add(Component.empty());
                }
                continue;
            }
            if (skippingTipParagraph) {
                continue;
            }
            if (plain.contains("TIP!")) {
                skippingTipParagraph = true;
                continue;
            }
            String lower = plain.toLowerCase(Locale.ROOT);
            if (lower.contains("this item can be reforged")
                    || lower.contains("right-click to view recipes")
                    || lower.contains("click to view recipes")
                    || lower.contains("right-click to view rarity scaling")
                    || lower.equals("right-click to equip!")) {
                continue;
            }
            cleaned.add(line);
        }
        while (!cleaned.isEmpty() && cleaned.getFirst().getString().isBlank()) {
            cleaned.removeFirst();
        }
        while (!cleaned.isEmpty() && cleaned.getLast().getString().isBlank()) {
            cleaned.removeLast();
        }
        return List.copyOf(cleaned);
    }

    public static ItemStack buildItemPreview(SkyblockItem item, UpgradeFamily family) {
        ItemStack preview = item.createItemStack();
        int previewCount = getPreviewStackCount(family);
        if (previewCount > preview.getMaxStackSize()) {
            preview.set(DataComponents.MAX_STACK_SIZE, 99);
        }
        preview.setCount(previewCount);
        ItemLore existing = preview.get(DataComponents.LORE);
        List<Component> combined = new ArrayList<>();
        if (existing != null) {
            combined.addAll(sanitizeCatalogPreviewLore(existing.lines()));
        }
        combined.addAll(buildCategoryPreviewHints(item, family));
        preview.set(DataComponents.LORE, new ItemLore(List.copyOf(combined)));
        return preview;
    }

    public static List<Component> buildItemPreviewLore(SkyblockItem item, UpgradeFamily family) {
        ItemDef def = new ItemDef(item, item.createDefaultData());
        List<Component> combined = new ArrayList<>(sanitizeCatalogPreviewLore(ItemLoreBuilder.buildLoreLines(def)));
        combined.addAll(buildCategoryPreviewHints(item, family));
        return List.copyOf(combined);
    }

    public static List<Component> buildCategoryPreviewHints(SkyblockItem item, UpgradeFamily family) {
        boolean stackable = item != null && item.isStackable();
        String leftHint = stackable ? "Left-Click: Give 1" : "Left-Click: Give item";
        if (family != null) {
            return List.of(
                    Component.empty(),
                    MenuIcons.plain(leftHint, ChatFormatting.YELLOW),
                    MenuIcons.plain("Right-Click: Choose upgraded version", ChatFormatting.LIGHT_PURPLE),
                    MenuIcons.plain("Shift-Click: Fill empty slots", ChatFormatting.GOLD)
            );
        }
        List<Component> hints = new ArrayList<>();
        hints.add(Component.empty());
        hints.add(MenuIcons.plain(leftHint, ChatFormatting.YELLOW));
        if (stackable) {
            hints.add(MenuIcons.plain("Right-Click: Give stack (x64)", ChatFormatting.AQUA));
        }
        hints.add(MenuIcons.plain("Shift-Click: Fill empty slots", ChatFormatting.GOLD));
        return List.copyOf(hints);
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
                MenuIcons.playErrorSound(player);
                player.sendSystemMessage(MenuIcons.plain("No empty inventory slots available!", ChatFormatting.RED));
            }
            return;
        }

        int count = action == ServerGui.ClickAction.RIGHT && item.isStackable() ? 64 : 1;
        ItemStack stack = createConfiguredStack(item, dungeonStatBoost, floor, count);
        ItemLoreBuilder.syncRequirementLore(stack, ProfileManager.getProfile(player));
        if (!InventoryHelper.tryGive(player, stack)) {
            return;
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
        SkyblockProfile profile = ProfileManager.getProfile(player);
        List<ItemStack> stacks = new ArrayList<>(entry.pieces().size());
        for (SkyblockItem piece : entry.pieces()) {
            ItemStack stack = createConfiguredStack(piece, dungeonStatBoost, floor, 1);
            ItemLoreBuilder.syncRequirementLore(stack, profile);
            stacks.add(stack);
        }
        if (!InventoryHelper.tryGiveAll(player, stacks)) {
            return;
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
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int countPerSlot = item.isStackable() ? 64 : 1;
        int filled = 0;
        for (int slot = 0; slot < 36; slot++) {
            if (slot == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (inv.getItem(slot).isEmpty()) {
                ItemStack stack = createConfiguredStack(item, dungeonStatBoost, floor, countPerSlot);
                ItemLoreBuilder.syncRequirementLore(stack, profile);
                inv.setItem(slot, stack);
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
