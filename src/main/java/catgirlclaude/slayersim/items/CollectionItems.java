package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.Slayersim;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads all SkyBlock collection items, crafting materials, and NPC sell prices from
 * {@code data/slayersim/collection_items.json}.
 */
public final class CollectionItems {

    private static final String RESOURCE_PATH = "/data/slayersim/collection_items.json";

    private CollectionItems() {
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
                String subtitle = getOptString(obj, "categorySubtitle", "");
                boolean glint = obj.has("glint") && obj.get("glint").getAsBoolean();
                String skull = getOptString(obj, "skullTexture", null);
                String modelStr = getOptString(obj, "itemModel", null);
                Identifier itemModel = (modelStr != null && !modelStr.isBlank()) ? Identifier.tryParse(modelStr) : null;
                boolean stackable = !obj.has("stackable") || obj.get("stackable").getAsBoolean();

                List<Component> lore = new ArrayList<>();
                if (obj.has("lore") && obj.get("lore").isJsonArray()) {
                    for (JsonElement lineEl : obj.getAsJsonArray("lore")) {
                        lore.add(parseLegacyLine(lineEl.getAsString()));
                    }
                }

                if (obj.has("npcSellPrice") && obj.get("npcSellPrice").isJsonPrimitive()) {
                    NpcPriceRegistry.put(id, obj.get("npcSellPrice").getAsDouble());
                }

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
                        lore,
                        stackable
                ));
                registered++;
            }
            Slayersim.LOGGER.info("Registered {} SkyBlock collection/crafting items.", registered);
        } catch (Exception e) {
            Slayersim.LOGGER.error("Failed to load {}", RESOURCE_PATH, e);
        }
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
