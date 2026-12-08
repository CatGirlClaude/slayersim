package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers every {@link Reforge} stone item not already present in {@code collection_items.json}
 * so all 41 supported Reforge Stones exist in {@link ItemRegistry}, appear in Centauri's Upgrades
 * catalog, and can be held, inspected, or consumed in The Hex.
 */
final class ReforgeStoneItems {

    private ReforgeStoneItems() {
    }

    static void registerMissing() {
        int added = 0;
        for (Reforge reforge : Reforge.values()) {
            if (!reforge.isReforgeStone()) {
                continue;
            }
            String stoneId = reforge.getStoneItemId();
            if (stoneId == null || stoneId.isBlank() || ItemRegistry.get(stoneId) != null) {
                continue;
            }
            List<Component> extraLore = new ArrayList<>();
            List<Component> requirementLore = new ArrayList<>();
            List<String> rawRequirementLines = new ArrayList<>();

            for (String rawLine : reforge.getRawStoneItemLore()) {
                String plain = CollectionItems.stripLegacyCodes(rawLine).trim();
                if (isRequirementLine(plain)) {
                    rawRequirementLines.add(rawLine);
                    requirementLore.add(CollectionItems.parseLegacyLine(rawLine));
                } else {
                    extraLore.add(CollectionItems.parseLegacyLine(rawLine));
                }
            }
            trimEdgeBlankLines(extraLore);

            List<ItemRequirement> requirements = ItemRequirement.parseLoreLines(rawRequirementLines);
            if (requirements.isEmpty() && reforge.getApplyRequirement() != null) {
                requirements = List.of(reforge.getApplyRequirement());
            }

            ItemRegistry.register(new SimpleSkyblockItem(
                    stoneId,
                    reforge.getStoneDisplayName(),
                    Items.PAPER,
                    reforge.getStoneRarity(),
                    ItemCategory.MISC,
                    "REFORGE STONE",
                    reforge.hasStoneGlint(),
                    null,
                    reforge.getStoneItemModelId(),
                    StatBlock.empty(),
                    List.of(),
                    extraLore,
                    requirementLore,
                    requirements,
                    true
            ));
            added++;
        }
        Slayersim.LOGGER.info("Registered {} additional Reforge Stone items.", added);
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
}
