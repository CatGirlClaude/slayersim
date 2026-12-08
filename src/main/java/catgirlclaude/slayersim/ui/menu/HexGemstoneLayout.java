package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Upgrade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Pure slot-placement, state-resolution, coin-cost, and lore helpers for
 * The Hex gemstone selection screens ({@link HexGui}).
 */
public final class HexGemstoneLayout {

    public static final int[] QUALITY_SLOTS = {21, 22, 23, 24, 25};

    private static final List<GemstoneType> CANONICAL_TYPE_ORDER = List.of(
            GemstoneType.RUBY,
            GemstoneType.AMETHYST,
            GemstoneType.SAPPHIRE,
            GemstoneType.JASPER,
            GemstoneType.ONYX,
            GemstoneType.OPAL
    );

    public enum QualitySlotState {
        APPLIED,
        BLOCKED_BY_OTHER,
        AVAILABLE
    }

    private HexGemstoneLayout() {
    }

    public static int[] slotPositions(int slotCount) {
        if (slotCount <= 0) {
            return new int[0];
        }
        return switch (slotCount) {
            case 1 -> new int[]{23};
            case 2 -> new int[]{22, 24};
            case 3 -> new int[]{22, 23, 24};
            case 4 -> new int[]{21, 22, 24, 25};
            case 5 -> new int[]{21, 22, 23, 24, 25};
            default -> Arrays.copyOf(HexEnchantLayout.GRID_SLOTS, Math.min(slotCount, HexEnchantLayout.GRID_SLOTS.length));
        };
    }

    public static int[] typePositions(int typeCount) {
        if (typeCount <= 0) {
            return new int[0];
        }
        return switch (typeCount) {
            case 1 -> new int[]{23};
            case 2 -> new int[]{22, 24};
            case 3 -> new int[]{22, 23, 24};
            case 4 -> new int[]{21, 22, 24, 25};
            case 5 -> new int[]{21, 22, 23, 24, 25};
            case 6 -> new int[]{22, 23, 24, 31, 32, 33};
            default -> Arrays.copyOf(HexEnchantLayout.GRID_SLOTS, Math.min(typeCount, HexEnchantLayout.GRID_SLOTS.length));
        };
    }

    public static List<GemstoneType> acceptedTypes(GemstoneSlot.GemstoneSlotType slotType) {
        if (slotType == null) {
            return List.of();
        }
        List<GemstoneType> accepted = new ArrayList<>();
        for (GemstoneType type : CANONICAL_TYPE_ORDER) {
            if (slotType.accepts(type)) {
                accepted.add(type);
            }
        }
        return List.copyOf(accepted);
    }

    public static String gemstoneItemId(GemstoneType type, GemstoneQuality quality) {
        if (type == null || quality == null) {
            return null;
        }
        return quality.itemId(type);
    }

    public static QualitySlotState resolveQualityState(
            ItemData.AppliedGemstone current,
            GemstoneType viewType,
            GemstoneQuality quality
    ) {
        if (current == null) {
            return QualitySlotState.AVAILABLE;
        }
        if (current.type() == viewType && current.quality() == quality) {
            return QualitySlotState.APPLIED;
        }
        return QualitySlotState.BLOCKED_BY_OTHER;
    }

    public static double removalCoinCost(SkyblockProfile profile, GemstoneQuality quality) {
        if (quality == null || (profile != null && profile.isFreeHexMode())) {
            return 0.0;
        }
        return quality.getRemovalCoinCost();
    }

    public static boolean canRemove(SkyblockProfile profile, GemstoneQuality quality) {
        if (profile == null || quality == null) {
            return false;
        }
        return profile.isFreeHexMode() || profile.getPurse() >= removalCoinCost(profile, quality);
    }

    public static boolean tryChargeRemoval(SkyblockProfile profile, GemstoneQuality quality) {
        if (!canRemove(profile, quality)) {
            return false;
        }
        if (!profile.isFreeHexMode()) {
            profile.setPurse(profile.getPurse() - removalCoinCost(profile, quality));
        }
        return true;
    }

    public static double bazaarCoinCost(SkyblockProfile profile, GemstoneQuality quality) {
        if (quality == null || (profile != null && profile.isFreeHexMode())) {
            return 0.0;
        }
        return quality.getBazaarCoinCost();
    }

    public static boolean canBuyFromBazaar(SkyblockProfile profile, GemstoneQuality quality) {
        if (profile == null || quality == null) {
            return false;
        }
        return profile.isFreeHexMode() || profile.getPurse() >= bazaarCoinCost(profile, quality);
    }

    public static boolean tryChargeBazaar(SkyblockProfile profile, GemstoneQuality quality) {
        if (!canBuyFromBazaar(profile, quality)) {
            return false;
        }
        if (!profile.isFreeHexMode()) {
            profile.setPurse(profile.getPurse() - bazaarCoinCost(profile, quality));
        }
        return true;
    }

    public static String formatCoins(double coins) {
        if (Math.abs(coins - 1.0) < 1e-6) {
            return "1 Coin";
        }
        return String.format(Locale.ROOT, "%,.0f Coins", coins);
    }

    public static List<Component> buildGrantsLines(
            GemstoneType type,
            GemstoneQuality quality,
            Rarity effectiveRarity,
            boolean applied
    ) {
        double val = Upgrade.getGemstoneStatValue(type, quality, effectiveRarity);
        String statText = "+" + MenuIcons.formatStatNumber(val) + type.getStat().getIcon() + " " + type.getStat().getDisplayName();
        ChatFormatting statColor = type.getStat().getColor();
        if (applied) {
            return List.of(MenuIcons.line(
                    MenuIcons.text("Grants ", ChatFormatting.GRAY),
                    MenuIcons.text(statText, statColor),
                    MenuIcons.text(".", ChatFormatting.GRAY)
            ));
        }
        if (("Grants " + statText + " when applied.").length() >= 38) {
            return List.of(
                    MenuIcons.line(
                            MenuIcons.text("Grants ", ChatFormatting.GRAY),
                            MenuIcons.text(statText, statColor),
                            MenuIcons.text(" when", ChatFormatting.GRAY)
                    ),
                    MenuIcons.plain("applied.", ChatFormatting.GRAY)
            );
        }
        return List.of(MenuIcons.line(
                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                MenuIcons.text(statText, statColor),
                MenuIcons.text(" when applied.", ChatFormatting.GRAY)
        ));
    }

    public static List<Component> buildBlockedWarningLines(ItemData.AppliedGemstone current) {
        if (current == null) {
            return List.of();
        }
        ChatFormatting qColor = current.quality().getColor();
        String curIcon = current.type().getStat().getIcon();
        String curQuality = current.quality().getDisplayName();
        String curType = current.type().getDisplayName();
        return List.of(
                MenuIcons.line(
                        MenuIcons.text("This slot currently has a ", ChatFormatting.RED),
                        MenuIcons.text(curIcon + " " + curQuality, qColor)
                ),
                MenuIcons.line(
                        MenuIcons.text(curType + " Gemstone ", qColor),
                        MenuIcons.text("applied! You must", ChatFormatting.RED)
                ),
                MenuIcons.plain("remove it before applying this", ChatFormatting.RED),
                MenuIcons.plain("Gemstone!", ChatFormatting.RED)
        );
    }
}
