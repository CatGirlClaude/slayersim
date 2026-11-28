package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.StatBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Resolves a {@link SkyblockItem} definition together with an {@link ItemData} instance
 * across strictly separated definition axes:
 * <ol>
 *     <li>Base item stats</li>
 *     <li>Reforge stats (evaluated at {@link #effectiveRarity()})</li>
 *     <li>Enchantment flat stats</li>
 *     <li>Potato Books &amp; The Art of War upgrades</li>
 *     <li>Socketed Gemstones (evaluated at {@link #effectiveRarity()})</li>
 *     <li>Item-specific extra/passive stats (e.g., Final Destination kills)</li>
 * </ol>
 */
public record ItemDef(SkyblockItem item, ItemData data) {

    public Rarity effectiveRarity() {
        Rarity base = item.getBaseRarity();
        return data.recombobulated() ? base.next() : base;
    }

    public Reforge getReforge() {
        return Reforge.fromId(data.reforge());
    }

    public List<GemstoneSlot> resolvedGemstoneSlots() {
        List<GemstoneSlot.GemstoneSlotType> slotTypes = item.getGemstoneSlotTypes();
        if (slotTypes.isEmpty()) {
            return List.of();
        }
        List<GemstoneSlot> resolved = new ArrayList<>(slotTypes.size());
        for (int i = 0; i < slotTypes.size(); i++) {
            GemstoneSlot.GemstoneSlotType slotType = slotTypes.get(i);
            final int index = i;
            ItemData.AppliedGemstone applied = data.gemstones().stream()
                    .filter(g -> g.slotIndex() == index)
                    .findFirst()
                    .orElse(null);
            if (applied != null && slotType.accepts(applied.type())) {
                resolved.add(new GemstoneSlot(slotType, applied.type(), applied.quality()));
            } else {
                resolved.add(GemstoneSlot.empty(slotType));
            }
        }
        return resolved;
    }

    public StatBlock computeBaseStats() {
        return item.getBaseStats();
    }

    public StatBlock computeReforgeStats() {
        Reforge reforge = getReforge();
        if (reforge == null || !reforge.isApplicableTo(item.getCategory())) {
            return StatBlock.empty();
        }
        return reforge.getStats(effectiveRarity());
    }

    public StatBlock computeEnchantStats() {
        if (data.enchants().isEmpty()) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        for (Map.Entry<String, Integer> entry : data.enchants().entrySet()) {
            Enchant enchant = Enchant.fromId(entry.getKey());
            if (enchant != null) {
                builder.addAll(enchant.getFlatStats(entry.getValue()));
            }
        }
        return builder.build();
    }

    public StatBlock computeUpgradeStats() {
        StatBlock hpb = Upgrade.computePotatoBookStats(item.getCategory(), data.potatoBooks());
        StatBlock aow = Upgrade.computeArtOfWarStats(item.getCategory(), data.artOfWar());
        return hpb.add(aow);
    }

    public StatBlock computeGemstoneStats() {
        return Upgrade.computeGemstoneStats(resolvedGemstoneSlots(), effectiveRarity());
    }

    public StatBlock computeExtraStats() {
        return item.getExtraStats(data);
    }

    public StatBlock computeTotalStats() {
        return computeBaseStats()
                .add(computeReforgeStats())
                .add(computeEnchantStats())
                .add(computeUpgradeStats())
                .add(computeGemstoneStats())
                .add(computeExtraStats());
    }

    public double getManaCostMultiplier() {
        int ultWiseLevel = data.getEnchantLevel(Enchant.ULTIMATE_WISE);
        return Enchant.getUltimateWiseManaMultiplier(ultWiseLevel);
    }
}
