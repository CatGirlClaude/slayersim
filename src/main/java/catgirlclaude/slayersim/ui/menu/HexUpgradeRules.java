package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;

/**
 * Pure cost and permission rules for {@link HexGui} upgrades, supporting both normal
 * SkyBlock coin costs and Free-Hex sandbox mode.
 *
 * <p>Basic reforges cost a flat {@value Reforge#BASIC_REFORGE_COIN_COST} Coins regardless of
 * item rarity, while Reforge Stone application fees scale strictly by the Reforge Stone's
 * rarity ({@link Reforge#getApplyCostForStoneRarity(Rarity)}).</p>
 */
public final class HexUpgradeRules {

    public enum HexAction {
        REFORGE(Reforge.BASIC_REFORGE_COIN_COST),
        ENCHANT(10_000.0),
        POTATO_BOOK(50_000.0),
        RECOMBOBULATE(5_000_000.0),
        ART_OF_WAR(5_000_000.0),
        GEMSTONE(100_000.0),
        MAX_OUT(0.0);

        private final double coinCost;

        HexAction(double coinCost) {
            this.coinCost = coinCost;
        }

        public double coinCost() {
            return coinCost;
        }
    }

    private HexUpgradeRules() {
    }

    public static double getCost(SkyblockProfile profile, HexAction action) {
        if (profile.isFreeHexMode()) {
            return 0.0;
        }
        return action.coinCost();
    }

    public static boolean canApply(SkyblockProfile profile, HexAction action) {
        if (action == HexAction.MAX_OUT) {
            return profile.isFreeHexMode();
        }
        return profile.isFreeHexMode() || profile.getPurse() >= action.coinCost();
    }

    public static boolean tryCharge(SkyblockProfile profile, HexAction action) {
        if (!canApply(profile, action)) {
            return false;
        }
        if (!profile.isFreeHexMode()) {
            profile.setPurse(profile.getPurse() - action.coinCost());
        }
        return true;
    }

    public static double getBasicReforgeCost(SkyblockProfile profile) {
        return getCost(profile, HexAction.REFORGE);
    }

    public static boolean canApplyBasicReforge(SkyblockProfile profile) {
        return canApply(profile, HexAction.REFORGE);
    }

    public static boolean tryChargeBasicReforge(SkyblockProfile profile) {
        return tryCharge(profile, HexAction.REFORGE);
    }

    /**
     * Returns the coin application fee for a Reforge Stone of the given {@code stoneRarity},
     * never scaling by target item rarity.
     */
    public static double getReforgeStoneApplyCost(SkyblockProfile profile, Rarity stoneRarity) {
        if (profile != null && profile.isFreeHexMode()) {
            return 0.0;
        }
        return Reforge.getApplyCostForStoneRarity(stoneRarity);
    }

    public static double getReforgeStoneApplyCost(SkyblockProfile profile, Reforge reforge) {
        if (profile != null && profile.isFreeHexMode()) {
            return 0.0;
        }
        if (reforge == null || !reforge.isReforgeStone()) {
            return Reforge.BASIC_REFORGE_COIN_COST;
        }
        return Reforge.getApplyCostForStoneRarity(reforge.getStoneRarity());
    }

    public static double getReforgeStoneBazaarCost(SkyblockProfile profile, Reforge reforge) {
        if ((profile != null && profile.isFreeHexMode()) || reforge == null || !reforge.isReforgeStone()) {
            return 0.0;
        }
        return reforge.getBazaarReferencePrice();
    }

    public static double getReforgeStoneTotalCost(
            SkyblockProfile profile,
            Reforge reforge,
            boolean hasStoneInInventory
    ) {
        if (profile != null && profile.isFreeHexMode()) {
            return 0.0;
        }
        double applyCost = getReforgeStoneApplyCost(profile, reforge);
        double bazaarCost = hasStoneInInventory ? 0.0 : getReforgeStoneBazaarCost(profile, reforge);
        return applyCost + bazaarCost;
    }

    public static boolean canApplyReforgeStone(
            SkyblockProfile profile,
            Reforge reforge,
            boolean hasStoneInInventory
    ) {
        if (profile == null || reforge == null) {
            return false;
        }
        if (profile.isFreeHexMode()) {
            return true;
        }
        return profile.getPurse() >= getReforgeStoneTotalCost(profile, reforge, hasStoneInInventory);
    }

    public static boolean tryChargeReforgeStone(
            SkyblockProfile profile,
            Reforge reforge,
            boolean hasStoneInInventory
    ) {
        if (!canApplyReforgeStone(profile, reforge, hasStoneInInventory)) {
            return false;
        }
        if (!profile.isFreeHexMode()) {
            double total = getReforgeStoneTotalCost(profile, reforge, hasStoneInInventory);
            profile.setPurse(profile.getPurse() - total);
        }
        return true;
    }
}
