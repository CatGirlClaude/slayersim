package catgirlclaude.slayersim.collection;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Map;

/**
 * Immutable definition of a SkyBlock Collection (regular or boss) and its milestone tiers.
 */
public record CollectionDef(
        String id,
        CollectionCategory category,
        String displayName,
        Item iconItem,
        String skullTexture,
        Identifier itemModel,
        Map<String, Long> itemWeights,
        List<String> upgradeFamilyIds,
        List<CollectionTier> tiers
) {
    public CollectionDef {
        itemWeights = itemWeights == null ? Map.of() : Map.copyOf(itemWeights);
        upgradeFamilyIds = upgradeFamilyIds == null ? List.of() : List.copyOf(upgradeFamilyIds);
        tiers = tiers == null ? List.of() : List.copyOf(tiers);
    }

    public int getMaxTier() {
        return tiers.isEmpty() ? 0 : tiers.getLast().tier();
    }

    public long getMaxAmountRequired() {
        return tiers.isEmpty() ? 0L : tiers.getLast().amountRequired();
    }

    public int getTierForAmount(long amount) {
        int reached = 0;
        for (CollectionTier t : tiers) {
            if (amount >= t.amountRequired()) {
                reached = t.tier();
            } else {
                break;
            }
        }
        return reached;
    }

    public CollectionTier getTier(int tierNum) {
        for (CollectionTier t : tiers) {
            if (t.tier() == tierNum) {
                return t;
            }
        }
        return null;
    }

    public CollectionTier getNextTier(long amount) {
        for (CollectionTier t : tiers) {
            if (amount < t.amountRequired()) {
                return t;
            }
        }
        return null;
    }

    public boolean isMaxed(long amount) {
        return !tiers.isEmpty() && amount >= getMaxAmountRequired();
    }

    public int getUnlockedSkyblockXp(long amount) {
        int xp = 0;
        for (CollectionTier t : tiers) {
            if (amount >= t.amountRequired()) {
                xp += Math.max(0, t.skyblockXp());
            } else {
                break;
            }
        }
        return xp;
    }
}
