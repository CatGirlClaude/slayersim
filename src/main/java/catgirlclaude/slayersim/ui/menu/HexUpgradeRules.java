package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.SkyblockProfile;

/**
 * Pure cost and permission rules for {@link HexGui} upgrades, supporting both normal
 * SkyBlock coin costs and Free-Hex sandbox mode.
 */
public final class HexUpgradeRules {

    public enum HexAction {
        REFORGE(5_000.0),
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
}
