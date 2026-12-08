package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads all SkyBlock collection items, crafting materials, and NPC sell prices from
 * {@code data/slayersim/collection_items.json}.
 */
public final class CollectionItems {

    private static final String RESOURCE_PATH = "/data/slayersim/collection_items.json";
    private static final Pattern STAT_LINE_PATTERN = Pattern.compile(
            "^([A-Za-z ]+):\\s*([+-]?[0-9,]+(?:\\.[0-9]+)?)(%|s)?$"
    );
    private static final Pattern VALUE_COLOR_PATTERN = Pattern.compile(":\\s*(?:§([0-9a-fA-F]))?[+-]?[0-9]");
    private static final Map<String, Stat> STAT_BY_NAME = buildStatLookup();

    private CollectionItems() {
    }

    private static Map<String, Stat> buildStatLookup() {
        Map<String, Stat> map = new HashMap<>();
        for (Stat stat : Stat.values()) {
            map.put(stat.getDisplayName().toLowerCase(Locale.ROOT), stat);
        }
        return Map.copyOf(map);
    }

    public static void registerAll() {
        try (InputStream stream = CollectionItems.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream == null) {
                Slayersim.LOGGER.error("Missing bundled resource: {}", RESOURCE_PATH);
                return;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();

            if (root.has("npcPrices") && root.get("npcPrices").isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("npcPrices").entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        NpcPriceRegistry.put(entry.getKey(), entry.getValue().getAsDouble());
                    }
                }
            }

            if (!root.has("items") || !root.get("items").isJsonArray()) {
                return;
            }
            JsonArray items = root.getAsJsonArray("items");
            int registered = 0;
            for (JsonElement elem : items) {
                if (!elem.isJsonObject()) {
                    continue;
                }
                JsonObject obj = elem.getAsJsonObject();
                String id = obj.get("id").getAsString().toUpperCase(Locale.ROOT);
                if ("INK_SACK-2".equals(id) || ItemRegistry.get(id) != null) {
                    continue;
                }
                String displayName = obj.get("displayName").getAsString();
                String vanillaIdStr = obj.get("vanillaItem").getAsString();
                Item vanillaItem = resolveVanillaItem(vanillaIdStr);
                if (vanillaItem == Items.AIR) {
                    SlayerSimLogWarn(id, vanillaIdStr);
                    vanillaItem = Items.PAPER;
                }

                Rarity rarity = parseRarity(getOptString(obj, "rarity", "COMMON"));
                ItemCategory category = parseCategory(getOptString(obj, "category", "MATERIAL"));
                String subtitle = normalizeCategorySubtitle(rarity, getOptString(obj, "categorySubtitle", ""));
                boolean glint = obj.has("glint") && obj.get("glint").getAsBoolean();
                String skull = getOptString(obj, "skullTexture", null);
                String modelStr = getOptString(obj, "itemModel", null);
                Identifier itemModel = (modelStr != null && !modelStr.isBlank()) ? Identifier.tryParse(modelStr) : null;
                boolean stackable = !obj.has("stackable") || obj.get("stackable").getAsBoolean();
                Integer leatherColor = obj.has("leatherColor") && obj.get("leatherColor").isJsonPrimitive()
                        ? obj.get("leatherColor").getAsInt()
                        : null;
                String setId = getOptString(obj, "setId", null);
                String setDisplayName = getOptString(obj, "setDisplayName", null);

                List<String> rawLore = new ArrayList<>();
                if (obj.has("lore") && obj.get("lore").isJsonArray()) {
                    for (JsonElement lineEl : obj.getAsJsonArray("lore")) {
                        rawLore.add(lineEl.getAsString());
                    }
                }

                if (obj.has("npcSellPrice") && obj.get("npcSellPrice").isJsonPrimitive()) {
                    NpcPriceRegistry.put(id, obj.get("npcSellPrice").getAsDouble());
                }

                if (category.isWearable()) {
                    ItemRegistry.register(buildWearable(
                            id, displayName, vanillaItem, rarity, category, subtitle, glint,
                            skull, itemModel, leatherColor, setId, setDisplayName, rawLore, stackable
                    ));
                } else {
                    boolean parseLeadingStats = category.isWeapon()
                            || category == ItemCategory.ACCESSORY
                            || category == ItemCategory.DEPLOYABLE;
                    ParsedLore parsed = parseItemLore(rawLore, parseLeadingStats);
                    ItemRegistry.register(new SimpleSkyblockItem(
                            id,
                            displayName,
                            vanillaItem,
                            rarity,
                            category,
                            subtitle,
                            glint,
                            skull,
                            itemModel,
                            parsed.baseStats(),
                            parsed.statBlockExtras(),
                            parsed.extraLore(),
                            parsed.requirementLore(),
                            parsed.requirements(),
                            stackable
                    ));
                }
                registered++;
            }
            Slayersim.LOGGER.info("Registered {} SkyBlock collection/crafting items.", registered);
        } catch (Exception e) {
            Slayersim.LOGGER.error("Failed to load {}", RESOURCE_PATH, e);
        }
    }

    private record ParsedLore(
            StatBlock baseStats,
            List<SimpleWearableItem.DisplayStat> extraDisplayStats,
            List<Component> statBlockExtras,
            List<Component> extraLore,
            List<Component> requirementLore,
            List<ItemRequirement> requirements
    ) {
    }

    private static SimpleWearableItem buildWearable(
            String id,
            String displayName,
            Item vanillaItem,
            Rarity rarity,
            ItemCategory category,
            String subtitle,
            boolean glint,
            String skull,
            Identifier itemModel,
            Integer leatherColor,
            String setId,
            String setDisplayName,
            List<String> rawLore,
            boolean stackable
    ) {
        ParsedLore parsed = parseItemLore(rawLore, true);
        return new SimpleWearableItem(
                id,
                displayName,
                vanillaItem,
                rarity,
                category,
                subtitle,
                glint,
                skull,
                itemModel,
                leatherColor,
                setId,
                setDisplayName,
                parsed.baseStats(),
                parsed.extraDisplayStats(),
                parsed.statBlockExtras(),
                parsed.extraLore(),
                parsed.requirementLore(),
                parsed.requirements(),
                stackable
        );
    }

    private static ParsedLore parseItemLore(List<String> rawLore, boolean parseLeadingStats) {
        StatBlock.Builder baseStats = StatBlock.builder();
        List<SimpleWearableItem.DisplayStat> extraDisplayStats = new ArrayList<>();
        List<Component> statBlockExtras = new ArrayList<>();
        List<Component> extraLore = new ArrayList<>();
        List<Component> requirementLore = new ArrayList<>();
        List<String> rawRequirementLines = new ArrayList<>();

        int index = 0;
        if (parseLeadingStats) {
            while (index < rawLore.size()) {
                String raw = rawLore.get(index);
                String plain = stripLegacyCodes(raw).trim();
                if (plain.isEmpty()) {
                    index++;
                    break;
                }
                if (plain.startsWith("Gemstones:")) {
                    statBlockExtras.add(parseLegacyLine(raw));
                    index++;
                    if (index < rawLore.size()) {
                        String nextRaw = rawLore.get(index);
                        String nextPlain = stripLegacyCodes(nextRaw).trim();
                        if (nextPlain.startsWith("[")) {
                            statBlockExtras.add(parseLegacyLine(nextRaw));
                            index++;
                        }
                    }
                    continue;
                }
                Matcher matcher = STAT_LINE_PATTERN.matcher(plain);
                if (matcher.matches()) {
                    String statName = matcher.group(1).trim();
                    double value = Double.parseDouble(matcher.group(2).replace(",", ""));
                    String unit = matcher.group(3) != null ? matcher.group(3) : "";
                    Stat stat = STAT_BY_NAME.get(statName.toLowerCase(Locale.ROOT));
                    if (stat != null) {
                        baseStats.add(stat, value);
                    } else {
                        ChatFormatting valueColor = extractValueColor(raw);
                        extraDisplayStats.add(new SimpleWearableItem.DisplayStat(statName, value, unit, valueColor));
                        statBlockExtras.add(parseLegacyLine(raw));
                    }
                    index++;
                    continue;
                }
                break;
            }
        }

        for (int i = index; i < rawLore.size(); i++) {
            String raw = rawLore.get(i);
            String plain = stripLegacyCodes(raw).trim();
            if (isRequirementLine(plain)) {
                rawRequirementLines.add(raw);
                requirementLore.add(parseLegacyLine(raw));
                if (plain.endsWith(":")) {
                    while (i + 1 < rawLore.size()) {
                        String nextRaw = rawLore.get(i + 1);
                        String nextPlain = stripLegacyCodes(nextRaw).trim();
                        if (nextPlain.isEmpty()) {
                            break;
                        }
                        rawRequirementLines.add(nextRaw);
                        requirementLore.add(parseLegacyLine(nextRaw));
                        i++;
                    }
                }
            } else {
                extraLore.add(parseLegacyLine(raw));
            }
        }
        trimEdgeBlankLines(extraLore);

        return new ParsedLore(
                baseStats.build(),
                extraDisplayStats,
                statBlockExtras,
                extraLore,
                requirementLore,
                ItemRequirement.parseLoreLines(rawRequirementLines)
        );
    }

    private static String normalizeCategorySubtitle(Rarity rarity, String rawSubtitle) {
        if (rawSubtitle == null) {
            return "";
        }
        String trimmed = rawSubtitle.trim();
        String prefix = rarity.getDisplayName() + " ";
        if (trimmed.startsWith(prefix)) {
            return trimmed.substring(prefix.length());
        }
        return trimmed;
    }

    private static boolean isRequirementLine(String plain) {
        return plain.startsWith(SkyblockIcons.HEART_EXCLAMATION + " Requires")
                || plain.startsWith(SkyblockIcons.SKULL + " Requires")
                || plain.startsWith("Requires ");
    }

    private static void trimEdgeBlankLines(List<Component> lines) {
        while (!lines.isEmpty() && lines.getFirst().getString().isBlank()) {
            lines.removeFirst();
        }
        while (!lines.isEmpty() && lines.getLast().getString().isBlank()) {
            lines.removeLast();
        }
    }

    private static ChatFormatting extractValueColor(String raw) {
        Matcher matcher = VALUE_COLOR_PATTERN.matcher(raw.replace('&', '§'));
        if (matcher.find() && matcher.group(1) != null) {
            ChatFormatting fmt = ChatFormatting.getByCode(Character.toLowerCase(matcher.group(1).charAt(0)));
            if (fmt != null && fmt.ordinal() <= ChatFormatting.WHITE.ordinal()) {
                return fmt;
            }
        }
        return ChatFormatting.GREEN;
    }

    public static String stripLegacyCodes(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c == '§' || c == '&') && i + 1 < raw.length()) {
                i++;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void SlayerSimLogWarn(String id, String vanillaIdStr) {
        Slayersim.LOGGER.warn("Unknown vanilla item '{}' for SkyBlock item '{}', falling back to minecraft:paper",
                vanillaIdStr, id);
    }

    public static Item resolveVanillaItem(String idStr) {
        if (idStr == null || idStr.isBlank()) {
            return Items.AIR;
        }
        Identifier id = Identifier.tryParse(idStr.trim());
        if (id == null) {
            return Items.AIR;
        }
        return BuiltInRegistries.ITEM.getValue(id);
    }

    private static String getOptString(JsonObject obj, String key, String def) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return def;
        }
        return obj.get(key).getAsString();
    }

    private static Rarity parseRarity(String raw) {
        try {
            return Rarity.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return Rarity.COMMON;
        }
    }

    private static ItemCategory parseCategory(String raw) {
        try {
            return ItemCategory.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return ItemCategory.MATERIAL;
        }
    }

    public static Component parseLegacyLine(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        MutableComponent out = Component.empty().setStyle(Style.EMPTY.withItalic(false));
        Style current = Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY);
        StringBuilder buf = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c == '§' || c == '&') && i + 1 < raw.length()) {
                if (!buf.isEmpty()) {
                    out.append(Component.literal(buf.toString()).setStyle(current));
                    buf.setLength(0);
                }
                char code = Character.toLowerCase(raw.charAt(++i));
                ChatFormatting fmt = ChatFormatting.getByCode(code);
                if (fmt != null) {
                    if (fmt == ChatFormatting.RESET) {
                        current = Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY);
                    } else if (fmt.ordinal() <= ChatFormatting.WHITE.ordinal()) {
                        current = Style.EMPTY.withItalic(false).withColor(fmt);
                    } else {
                        current = applyFormatting(current, fmt);
                    }
                }
            } else {
                buf.append(c);
            }
        }
        if (!buf.isEmpty()) {
            out.append(Component.literal(buf.toString()).setStyle(current));
        }
        return out;
    }

    private static Style applyFormatting(Style base, ChatFormatting fmt) {
        return switch (fmt) {
            case BOLD -> base.withBold(true);
            case ITALIC -> base.withItalic(true);
            case UNDERLINE -> base.withUnderlined(true);
            case STRIKETHROUGH -> base.withStrikethrough(true);
            case OBFUSCATED -> base.withObfuscated(true);
            default -> base;
        };
    }
}
