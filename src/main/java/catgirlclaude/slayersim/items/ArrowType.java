package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * SkyBlock Quiver arrow types sold by Jax in the Hub.
 */
public enum ArrowType {
    FLINT("flint_arrow", "Flint Arrow", Rarity.COMMON, 1.0, 0.0, 320.0, null, 0,
            "Standard archery arrows.", "item/uncategorized/flint_arrow", List.of(), null, List.of()),
    REINFORCED_IRON("reinforced_iron_arrow", "Reinforced Iron Arrow", Rarity.COMMON, 5.0, 0.0, 1_000.0, "ENCHANTED_IRON", 1,
            "Sturdier iron arrows.", "item/uncategorized/reinforced_iron_arrow", List.of(), null, List.of()),
    GOLD_TIPPED("gold_tipped_arrow", "Gold-tipped Arrow", Rarity.COMMON, 10.0, 0.0, 2_500.0, "ENCHANTED_GOLD", 1,
            "Gold-tipped arrows.", "item/uncategorized/gold_tipped_arrow", List.of(), null, List.of()),
    REDSTONE_TIPPED("redstone_tipped_arrow", "Redstone-tipped Arrow", Rarity.UNCOMMON, 15.0, 0.0, 5_000.0, "ENCHANTED_REDSTONE", 1,
            "Redstone-tipped arrows.", "item/uncategorized/redstone_tipped_arrow", List.of(), null, List.of()),
    EMERALD_TIPPED("emerald_tipped_arrow", "Emerald-tipped Arrow", Rarity.UNCOMMON, 20.0, 0.0, 10_000.0, "ENCHANTED_EMERALD", 1,
            "Emerald-tipped arrows.", "item/uncategorized/emerald_tipped_arrow", List.of(), null, List.of()),
    BOUNCY("bouncy_arrow", "Bouncy Arrow", Rarity.RARE, 5.0, 0.0, 15_000.0, "ENCHANTED_SLIME_BALL", 2,
            "50% chance to bounce to nearby mobs.",
            "item/uncategorized/bouncy_arrow",
            List.of(),
            "Bouncy!",
            List.of(
                    line(txt("Arrows have a ", ChatFormatting.GRAY), txt("50% ", ChatFormatting.YELLOW), txt("chance to", ChatFormatting.GRAY)),
                    line(txt("bounce to another target.", ChatFormatting.GRAY)),
                    line(txt("Bounces up to ", ChatFormatting.GRAY), txt("4 ", ChatFormatting.RED), txt("targets, each", ChatFormatting.GRAY)),
                    line(txt("bounce dealing ", ChatFormatting.GRAY), txt("15% ", ChatFormatting.RED), txt("less damage.", ChatFormatting.GRAY))
            )),
    ICY("icy_arrow", "Icy Arrow", Rarity.RARE, 24.0, 0.0, 20_000.0, "ENCHANTED_ICE", 2,
            "Applies Slowness I for 3s on hit.",
            "item/uncategorized/icy_arrow",
            List.of(),
            "Muscle Freeze",
            List.of(
                    line(txt("Applies ", ChatFormatting.GRAY), txt("Slowness I ", ChatFormatting.AQUA), txt("for ", ChatFormatting.GRAY), txt("3s ", ChatFormatting.GREEN), txt("to targets.", ChatFormatting.GRAY))
            )),
    ARMORSHRED("armorshred_arrow", "Armorshred Arrow", Rarity.RARE, 5.0, 0.0, 25_000.0, "ENCHANTED_SAND", 2,
            "Ignores 5% of the target's Defense.",
            "item/uncategorized/armorshred_arrow",
            List.of(),
            "Defense Reduction",
            List.of(
                    line(txt("Hits ignore ", ChatFormatting.GRAY), txt("5% ", ChatFormatting.GREEN), txt("of target's ", ChatFormatting.GRAY), txt(SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN), txt(".", ChatFormatting.GRAY))
            )),
    EXPLOSIVE("explosive_arrow", "Explosive Arrow", Rarity.RARE, 3.0, 0.0, 30_000.0, "ENCHANTED_GUNPOWDER", 2,
            "Explodes on impact within 2.5 blocks.",
            "item/uncategorized/explosive_arrow",
            List.of(),
            "Explosive",
            List.of(
                    line(txt("This arrow explodes after ", ChatFormatting.GRAY), txt("2s ", ChatFormatting.GREEN), txt("or on", ChatFormatting.GRAY)),
                    line(txt("impact.", ChatFormatting.GRAY)),
                    Component.empty(),
                    line(txt("The explosion deals the arrow's", ChatFormatting.GRAY)),
                    line(txt("damage split to mobs within ", ChatFormatting.GRAY), txt("2.5 ", ChatFormatting.YELLOW), txt("blocks.", ChatFormatting.GRAY))
            )),
    GLUE("glue_arrow", "Glue Arrow", Rarity.RARE, 15.0, 0.0, 20_000.0, "ENCHANTED_STRING", 2,
            "Prevents victims from walking for 1.5s when hit.",
            "item/uncategorized/glue_arrow",
            List.of(),
            "Stuck in goo",
            List.of(
                    line(txt("Prevents victims from walking for", ChatFormatting.GRAY)),
                    line(txt("1.5s ", ChatFormatting.DARK_GREEN), txt("when hit.", ChatFormatting.GRAY)),
                    line(txt("6s cooldown per victim", ChatFormatting.DARK_GRAY))
            )),
    NANSORB("nansorb_arrow", "Nansorb Arrow", Rarity.RARE, 5.0, 0.0, 35_000.0, "ENCHANTED_CACTUS_GREEN", 8,
            "Piercing hits deal +7.5% more damage per target.",
            "item/uncategorized/nansorb_arrow",
            List.of(
                    line(txt("Replaces the damage reduction from", ChatFormatting.GRAY)),
                    line(txt("the ", ChatFormatting.GRAY), txt("Piercing ", ChatFormatting.BLUE), txt("enchant to ", ChatFormatting.GRAY), txt("Skewer", ChatFormatting.GOLD), txt(".", ChatFormatting.GRAY))
            ),
            "Skewer",
            List.of(
                    line(txt("Hits through ", ChatFormatting.GRAY), txt("Piercing ", ChatFormatting.BLUE), txt("deal ", ChatFormatting.GRAY), txt("+7.5%", ChatFormatting.RED)),
                    line(txt("damage than the previous one, up to", ChatFormatting.GRAY)),
                    line(txt("5 ", ChatFormatting.YELLOW), txt("victims.", ChatFormatting.GRAY))
            )),
    MAGMA("magma_arrow", "Magma Arrow", Rarity.EPIC, 40.0, 10.0, 50_000.0, null, 0,
            "+40 Damage & +10% Crit Chance when shot.", "item/slayer/blaze/arrows/magma_arrow", List.of(), null, List.of());

    private final String id;
    private final String displayName;
    private final Rarity rarity;
    private final double bonusDamage;
    private final double bonusCritChance;
    private final double stackPrice64;
    private final String costItemId;
    private final int costItemAmountPer64;
    private final String passiveDescription;
    private final Identifier itemModelId;
    private final List<Component> prePassiveLoreLines;
    private final String passiveName;
    private final List<Component> passiveLoreLines;

    ArrowType(
            String id,
            String displayName,
            Rarity rarity,
            double bonusDamage,
            double bonusCritChance,
            double stackPrice64,
            String costItemId,
            int costItemAmountPer64,
            String passiveDescription,
            String itemModelPath,
            List<Component> prePassiveLoreLines,
            String passiveName,
            List<Component> passiveLoreLines
    ) {
        this.id = id;
        this.displayName = displayName;
        this.rarity = rarity;
        this.bonusDamage = bonusDamage;
        this.bonusCritChance = bonusCritChance;
        this.stackPrice64 = stackPrice64;
        this.costItemId = costItemId;
        this.costItemAmountPer64 = costItemAmountPer64;
        this.passiveDescription = passiveDescription;
        this.itemModelId = Identifier.fromNamespaceAndPath("hypixel_skyblock", itemModelPath);
        this.prePassiveLoreLines = prePassiveLoreLines;
        this.passiveName = passiveName;
        this.passiveLoreLines = passiveLoreLines;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public double getBonusDamage() {
        return bonusDamage;
    }

    public double getBonusCritChance() {
        return bonusCritChance;
    }

    public double getStackPrice64() {
        return stackPrice64;
    }

    public double getPricePerArrow() {
        return stackPrice64 / 64.0;
    }

    public String getCostItemId() {
        return costItemId;
    }

    public int getCostItemAmountPer64() {
        return costItemAmountPer64;
    }

    public boolean usesItemCost() {
        return costItemId != null && costItemAmountPer64 > 0;
    }

    public int getRequiredItemsForArrows(int arrowCount) {
        if (!usesItemCost() || arrowCount <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(arrowCount * (double) costItemAmountPer64 / 64.0));
    }

    public String getPassiveDescription() {
        return passiveDescription;
    }

    public Identifier getItemModelId() {
        return itemModelId;
    }

    public List<Component> getPrePassiveLoreLines() {
        return prePassiveLoreLines;
    }

    public String getPassiveName() {
        return passiveName;
    }

    public List<Component> getPassiveLoreLines() {
        return passiveLoreLines;
    }

    public static ArrowType fromId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (ArrowType type : values()) {
            if (type.id.equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }

    private static MutableComponent txt(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }

    private static Component line(MutableComponent... parts) {
        MutableComponent combined = Component.empty().setStyle(Style.EMPTY.withItalic(false));
        for (MutableComponent part : parts) {
            combined.append(part);
        }
        return combined;
    }
}
