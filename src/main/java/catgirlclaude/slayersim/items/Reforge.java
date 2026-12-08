package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Hypixel SkyBlock item reforges (Basic Blacksmith reforges and Reforge Stones)
 * keyed by {@code (Reforge, ItemCategory, Rarity)}, with SkyBlock 0.27.2 apply costs
 * determined by the Reforge Stone's rarity (or flat 500 Coins for basic reforges).
 */
public enum Reforge {
    // -------------------------------------------------------------------------
    // Melee Weapon Reforge Stones (first 7 match reference/guis/393_the_hex_reforges.md order)
    // -------------------------------------------------------------------------
    WITHERED("withered", "Withered", true, ItemCategory::isMeleeWeapon),
    FABLED("fabled", "Fabled", true, ItemCategory::isMeleeWeapon),
    BULKY("bulky", "Bulky", true, ItemCategory::isMeleeWeapon),
    WARPED("warped", "Warped", true, ItemCategory::isMeleeWeapon),
    DIRTY("dirty", "Dirty", true, ItemCategory::isMeleeWeapon),
    SUSPICIOUS("suspicious", "Suspicious", true, ItemCategory::isMeleeWeapon),
    FANGED("fanged", "Fanged", true, ItemCategory::isMeleeWeapon),
    COLDFUSED("coldfused", "Coldfused", true, ItemCategory::isMeleeWeapon),
    GILDED("gilded", "Gilded", true, ItemCategory::isMeleeWeapon),
    JERRYS("jerrys", "Jerry's", true, ItemCategory::isMeleeWeapon),

    // -------------------------------------------------------------------------
    // Melee Weapon Basic Reforges
    // -------------------------------------------------------------------------
    GENTLE("gentle", "Gentle", false, ItemCategory::isMeleeWeapon),
    ODD("odd", "Odd", false, ItemCategory::isMeleeWeapon),
    FAST("fast", "Fast", false, ItemCategory::isMeleeWeapon),
    FAIR("fair", "Fair", false, ItemCategory::isMeleeWeapon),
    EPIC("epic", "Epic", false, ItemCategory::isMeleeWeapon),
    SHARP("sharp", "Sharp", false, ItemCategory::isMeleeWeapon),
    HEROIC("heroic", "Heroic", false, ItemCategory::isMeleeWeapon),
    SPICY("spicy", "Spicy", false, ItemCategory::isMeleeWeapon),
    LEGENDARY("legendary", "Legendary", false, ItemCategory::isMeleeWeapon),

    // -------------------------------------------------------------------------
    // Bow Reforge Stones
    // -------------------------------------------------------------------------
    SPIRITUAL("spiritual", "Spiritual", true, ItemCategory::isBow),
    PRECISE("precise", "Precise", true, ItemCategory::isBow),
    HEADSTRONG("headstrong", "Headstrong", true, ItemCategory::isBow),

    // -------------------------------------------------------------------------
    // Bow Basic Reforges
    // -------------------------------------------------------------------------
    AWKWARD("awkward", "Awkward", false, ItemCategory::isBow),
    DEADLY("deadly", "Deadly", false, ItemCategory::isBow),
    FINE("fine", "Fine", false, ItemCategory::isBow),
    GRAND("grand", "Grand", false, ItemCategory::isBow),
    HASTY("hasty", "Hasty", false, ItemCategory::isBow),
    NEAT("neat", "Neat", false, ItemCategory::isBow),
    RAPID("rapid", "Rapid", false, ItemCategory::isBow),
    RICH("rich", "Rich", false, ItemCategory::isBow),
    UNREAL("unreal", "Unreal", false, ItemCategory::isBow),

    // -------------------------------------------------------------------------
    // Armor Reforge Stones
    // -------------------------------------------------------------------------
    ANCIENT("ancient", "Ancient", true, ItemCategory::isArmor),
    RENOWNED("renowned", "Renowned", true, ItemCategory::isArmor),
    NECROTIC("necrotic", "Necrotic", true, ItemCategory::isArmor),
    LOVING("loving", "Loving", true, cat -> cat == ItemCategory.CHESTPLATE),
    GIANT("giant", "Giant", true, ItemCategory::isArmor),
    PERFECT("perfect", "Perfect", true, ItemCategory::isArmor),
    REINFORCED("reinforced", "Reinforced", true, ItemCategory::isArmor),
    SPIKED("spiked", "Spiked", true, ItemCategory::isArmor),
    EMPOWERED("empowered", "Empowered", true, ItemCategory::isArmor),
    UNDEAD("undead", "Undead", true, ItemCategory::isArmor),
    CUBIC("cubic", "Cubic", true, ItemCategory::isArmor),
    HYPER("hyper", "Hyper", true, ItemCategory::isArmor),
    RIDICULOUS("ridiculous", "Ridiculous", true, cat -> cat == ItemCategory.HELMET),
    CANDIED("candied", "Candied", true, ItemCategory::isArmor),
    SUBMERGED("submerged", "Submerged", true, ItemCategory::isArmor),
    FESTIVE("festive", "Festive", true, ItemCategory::isArmor),
    SUNNY("sunny", "Sunny", true, ItemCategory::isArmor),
    GREATER_SPOOK("greater_spook", "Greater Spook", true, cat -> cat.isArmor() || cat.isEquipment()),

    // -------------------------------------------------------------------------
    // Armor Basic Reforges
    // -------------------------------------------------------------------------
    CLEAN("clean", "Clean", false, ItemCategory::isArmor),
    FIERCE("fierce", "Fierce", false, ItemCategory::isArmor),
    HEAVY("heavy", "Heavy", false, ItemCategory::isArmor),
    LIGHT("light", "Light", false, ItemCategory::isArmor),
    MYTHIC("mythic", "Mythic", false, ItemCategory::isArmor),
    PURE("pure", "Pure", false, ItemCategory::isArmor),
    SMART("smart", "Smart", false, ItemCategory::isArmor),
    TITANIC("titanic", "Titanic", false, ItemCategory::isArmor),
    WISE("wise", "Wise", false, ItemCategory::isArmor),

    // -------------------------------------------------------------------------
    // Equipment Reforge Stones
    // -------------------------------------------------------------------------
    STRENGTHENED("strengthened", "Strengthened", true, ItemCategory::isEquipment),
    WAXED("waxed", "Waxed", true, ItemCategory::isEquipment),
    FORTIFIED("fortified", "Fortified", true, ItemCategory::isEquipment),
    GLISTENING("glistening", "Glistening", true, ItemCategory::isEquipment),
    BLOOD_SOAKED("blood_soaked", "Blood-Soaked", true, cat -> cat == ItemCategory.CLOAK),
    BLOODSHOT("bloodshot", "Bloodshot", true, cat -> cat == ItemCategory.BELT),
    BLAZING("blazing", "Blazing", true, ItemCategory::isEquipment),
    BLOOMING("blooming", "Blooming", true, ItemCategory::isEquipment),
    ROOTED("rooted", "Rooted", true, ItemCategory::isEquipment),
    LUNAR("lunar", "Lunar", true, ItemCategory::isEquipment),

    // -------------------------------------------------------------------------
    // Equipment Basic Reforges
    // -------------------------------------------------------------------------
    ASTUTE("astute", "Astute", false, ItemCategory::isEquipment),
    BLENDED("blended", "Blended", false, ItemCategory::isEquipment),
    BRILLIANT("brilliant", "Brilliant", false, ItemCategory::isEquipment),
    COLOSSAL("colossal", "Colossal", false, ItemCategory::isEquipment),
    HEFTY("hefty", "Hefty", false, ItemCategory::isEquipment),
    HONORED("honored", "Honored", false, ItemCategory::isEquipment),
    MENACING("menacing", "Menacing", false, ItemCategory::isEquipment),
    SOFT("soft", "Soft", false, ItemCategory::isEquipment),
    STAINED("stained", "Stained", false, ItemCategory::isEquipment);

    /**
     * Flat coin fee for rolling a random basic reforge (SkyBlock 0.27.2).
     */
    public static final double BASIC_REFORGE_COIN_COST = 500.0;

    private static final String RESOURCE_PATH = "/data/slayersim/reforges.json";

    private final String id;
    private final String displayName;
    private final boolean reforgeStone;
    private final Predicate<ItemCategory> applicablePredicate;

    private Map<Rarity, StatBlock> statsByRarity = Map.of();
    private int requiredMiningLevel;
    private String stoneItemId;
    private String stoneDisplayName;
    private Rarity stoneRarity;
    private Identifier stoneItemModelId;
    private boolean stoneGlint;
    private List<Component> stoneFlavorLines = List.of();
    private String bonusTitle;
    private List<Component> bonusLoreLines = List.of();
    private List<String> rawStoneItemLore = List.of();
    private Set<String> allowedItemIds = Set.of();
    private double bazaarReferencePrice;

    static {
        loadDefinitions();
    }

    Reforge(
            String id,
            String displayName,
            boolean reforgeStone,
            Predicate<ItemCategory> applicablePredicate
    ) {
        this.id = id;
        this.displayName = displayName;
        this.reforgeStone = reforgeStone;
        this.applicablePredicate = applicablePredicate;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isReforgeStone() {
        return reforgeStone;
    }

    public boolean isBasicReforge() {
        return !reforgeStone;
    }

    public int getRequiredMiningLevel() {
        return requiredMiningLevel;
    }

    /**
     * Mining Skill requirement enforced strictly when applying this reforge (e.g., via The Hex),
     * never when using an already-reforged item.
     */
    public ItemRequirement getApplyRequirement() {
        return requiredMiningLevel > 0 ? ItemRequirement.skill(SkillType.MINING, requiredMiningLevel) : null;
    }

    public boolean canBeAppliedBy(SkyblockProfile profile) {
        ItemRequirement req = getApplyRequirement();
        return req == null || req.isMet(profile);
    }

    public String getStoneItemId() {
        return stoneItemId;
    }

    public String getStoneDisplayName() {
        return stoneDisplayName;
    }

    public Rarity getStoneRarity() {
        return stoneRarity;
    }

    public Identifier getStoneItemModelId() {
        return stoneItemModelId;
    }

    public boolean hasStoneGlint() {
        return stoneGlint;
    }

    public List<Component> getStoneFlavorLines() {
        return stoneFlavorLines;
    }

    public String getBonusTitle() {
        return bonusTitle != null && !bonusTitle.isBlank() ? bonusTitle : displayName + " Bonus";
    }

    public List<Component> getBonusLoreLines() {
        return bonusLoreLines;
    }

    public String getBonusDescription() {
        if (bonusLoreLines.isEmpty()) {
            return null;
        }
        return bonusLoreLines.stream()
                .map(Component::getString)
                .collect(Collectors.joining(" "));
    }

    public List<String> getRawStoneItemLore() {
        return rawStoneItemLore;
    }

    public Set<String> getAllowedItemIds() {
        return allowedItemIds;
    }

    public double getBazaarReferencePrice() {
        return bazaarReferencePrice;
    }

    /**
     * Coin cost to apply a Reforge Stone based strictly on the stone's rarity (SkyBlock 0.27.2),
     * never the rarity of the target item.
     */
    public static double getApplyCostForStoneRarity(Rarity stoneRarity) {
        if (stoneRarity == null) {
            return 5_000.0;
        }
        return switch (stoneRarity) {
            case COMMON -> 5_000.0;
            case UNCOMMON -> 25_000.0;
            case RARE -> 100_000.0;
            case EPIC -> 250_000.0;
            case LEGENDARY -> 500_000.0;
            case MYTHIC -> 1_000_000.0;
            case DIVINE, SPECIAL, VERY_SPECIAL -> 2_000_000.0;
        };
    }

    /**
     * Returns the coin application fee for this reforge: stone-rarity scaled for Reforge Stones,
     * or {@link #BASIC_REFORGE_COIN_COST} (500 Coins) for Basic Reforges.
     */
    public double getApplyCoinCost() {
        if (!reforgeStone) {
            return BASIC_REFORGE_COIN_COST;
        }
        return getApplyCostForStoneRarity(stoneRarity);
    }

    public boolean isApplicableTo(ItemCategory category) {
        return category != null && applicablePredicate.test(category);
    }

    /**
     * Checks both category compatibility and item-ID restrictions (e.g., Warped on AOTE/AOTV,
     * Coldfused on Blaze daggers, Gilded on Midas items, Greater Spook on Great Spook gear).
     */
    public boolean isApplicableTo(SkyblockItem item) {
        if (item == null || !isApplicableTo(item.getCategory())) {
            return false;
        }
        if (allowedItemIds.isEmpty()) {
            return true;
        }
        String itemId = item.getSkyblockId();
        return itemId != null && allowedItemIds.contains(itemId.toUpperCase(Locale.ROOT));
    }

    public StatBlock getStats(Rarity effectiveRarity) {
        if (effectiveRarity == null) {
            return StatBlock.empty();
        }
        Rarity lookup = effectiveRarity.ordinal() >= Rarity.DIVINE.ordinal() ? Rarity.DIVINE : effectiveRarity;
        StatBlock direct = statsByRarity.get(lookup);
        if (direct != null) {
            return direct;
        }
        if (lookup == Rarity.DIVINE) {
            StatBlock mythic = statsByRarity.get(Rarity.MYTHIC);
            if (mythic != null) {
                return mythic;
            }
        }
        return StatBlock.empty();
    }

    public static Reforge fromId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (Reforge reforge : values()) {
            if (reforge.id.equalsIgnoreCase(id) || reforge.name().equalsIgnoreCase(id)) {
                return reforge;
            }
        }
        return null;
    }

    public static Reforge fromStoneItemId(String stoneItemId) {
        if (stoneItemId == null || stoneItemId.isEmpty()) {
            return null;
        }
        for (Reforge reforge : values()) {
            if (reforge.stoneItemId != null && reforge.stoneItemId.equalsIgnoreCase(stoneItemId)) {
                return reforge;
            }
        }
        return null;
    }

    private static void loadDefinitions() {
        try (InputStream stream = Reforge.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream == null) {
                Slayersim.LOGGER.error("Missing bundled resource: {}", RESOURCE_PATH);
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            if (!root.has("reforges") || !root.get("reforges").isJsonArray()) {
                return;
            }
            Map<String, Reforge> byEnumName = new HashMap<>();
            for (Reforge r : values()) {
                byEnumName.put(r.name(), r);
            }
            for (JsonElement elem : root.getAsJsonArray("reforges")) {
                if (!elem.isJsonObject()) {
                    continue;
                }
                JsonObject obj = elem.getAsJsonObject();
                String enumName = obj.get("enumName").getAsString();
                Reforge target = byEnumName.get(enumName);
                if (target == null) {
                    continue;
                }
                target.applyJson(obj);
            }
        } catch (Exception e) {
            Slayersim.LOGGER.error("Failed to load {}", RESOURCE_PATH, e);
        }
    }

    private void applyJson(JsonObject obj) {
        if (obj.has("stats") && obj.get("stats").isJsonObject()) {
            EnumMap<Rarity, StatBlock> parsedStats = new EnumMap<>(Rarity.class);
            JsonObject statsObj = obj.getAsJsonObject("stats");
            for (Map.Entry<String, JsonElement> rarityEntry : statsObj.entrySet()) {
                Rarity rarity = Rarity.fromName(rarityEntry.getKey());
                if (rarity == null || !rarityEntry.getValue().isJsonObject()) {
                    continue;
                }
                StatBlock.Builder builder = StatBlock.builder();
                for (Map.Entry<String, JsonElement> statEntry : rarityEntry.getValue().getAsJsonObject().entrySet()) {
                    try {
                        Stat stat = Stat.valueOf(statEntry.getKey());
                        builder.set(stat, statEntry.getValue().getAsDouble());
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                parsedStats.put(rarity, builder.build());
            }
            this.statsByRarity = Map.copyOf(parsedStats);
        }

        if (!reforgeStone) {
            return;
        }

        this.stoneItemId = optString(obj, "stoneItemId", null);
        this.stoneDisplayName = optString(obj, "stoneDisplayName", displayName);
        String rarityRaw = optString(obj, "stoneRarity", "COMMON");
        Rarity parsedStoneRarity = Rarity.fromName(rarityRaw);
        this.stoneRarity = parsedStoneRarity != null ? parsedStoneRarity : Rarity.COMMON;

        String modelRaw = optString(obj, "stoneItemModel", null);
        this.stoneItemModelId = (modelRaw != null && !modelRaw.isBlank()) ? Identifier.tryParse(modelRaw) : null;
        this.stoneGlint = obj.has("stoneGlint") && obj.get("stoneGlint").getAsBoolean();
        this.requiredMiningLevel = obj.has("requiredMiningLevel") ? obj.get("requiredMiningLevel").getAsInt() : 0;

        this.stoneFlavorLines = parseLoreArray(obj, "flavorLines");

        String rawBonusTitle = optString(obj, "bonusTitle", null);
        this.bonusTitle = rawBonusTitle != null
                ? CollectionItems.stripLegacyCodes(rawBonusTitle).trim()
                : null;
        this.bonusLoreLines = parseLoreArray(obj, "bonusLoreLines");

        if (obj.has("stoneItemLore") && obj.get("stoneItemLore").isJsonArray()) {
            List<String> raw = new ArrayList<>();
            for (JsonElement line : obj.getAsJsonArray("stoneItemLore")) {
                raw.add(line.getAsString());
            }
            this.rawStoneItemLore = List.copyOf(raw);
        }

        if (obj.has("allowedItemIds") && obj.get("allowedItemIds").isJsonArray()) {
            Set<String> allowed = new HashSet<>();
            for (JsonElement idEl : obj.getAsJsonArray("allowedItemIds")) {
                String val = idEl.getAsString().trim().toUpperCase(Locale.ROOT);
                if (!val.isEmpty()) {
                    allowed.add(val);
                }
            }
            this.allowedItemIds = Set.copyOf(allowed);
        }

        this.bazaarReferencePrice = obj.has("bazaarPrice") ? obj.get("bazaarPrice").getAsDouble() : 100_000.0;
    }

    private static List<Component> parseLoreArray(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) {
            return List.of();
        }
        JsonArray arr = obj.getAsJsonArray(key);
        List<Component> lines = new ArrayList<>(arr.size());
        for (JsonElement el : arr) {
            lines.add(CollectionItems.parseLegacyLine(el.getAsString()));
        }
        return List.copyOf(lines);
    }

    private static String optString(JsonObject obj, String key, String fallback) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return fallback;
        }
        return obj.get(key).getAsString();
    }
}
