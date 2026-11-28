package catgirlclaude.slayersim.items;

/**
 * SkyBlock Quiver arrow types sold by Jax in the Hub.
 */
public enum ArrowType {
    FLINT("flint_arrow", "Flint Arrow", Rarity.COMMON, 1.0, 0.0, 320.0,
            "Standard archery arrows."),
    REINFORCED_IRON("reinforced_iron_arrow", "Reinforced Iron Arrow", Rarity.COMMON, 5.0, 0.0, 1_000.0,
            "Sturdier iron arrows."),
    GOLD_TIPPED("gold_tipped_arrow", "Gold-tipped Arrow", Rarity.COMMON, 10.0, 0.0, 2_500.0,
            "Gold-tipped arrows."),
    REDSTONE_TIPPED("redstone_tipped_arrow", "Redstone-tipped Arrow", Rarity.UNCOMMON, 15.0, 0.0, 5_000.0,
            "Redstone-tipped arrows."),
    EMERALD_TIPPED("emerald_tipped_arrow", "Emerald-tipped Arrow", Rarity.UNCOMMON, 20.0, 0.0, 10_000.0,
            "Emerald-tipped arrows."),
    BOUNCY("bouncy_arrow", "Bouncy Arrow", Rarity.RARE, 5.0, 0.0, 15_000.0,
            "50% chance to bounce to nearby mobs."),
    ICY("icy_arrow", "Icy Arrow", Rarity.RARE, 24.0, 0.0, 20_000.0,
            "Applies Slowness I for 3s on hit."),
    ARMORSHRED("armorshred_arrow", "Armorshred Arrow", Rarity.RARE, 5.0, 0.0, 25_000.0,
            "Ignores 5% of the target's Defense."),
    EXPLOSIVE("explosive_arrow", "Explosive Arrow", Rarity.RARE, 3.0, 0.0, 30_000.0,
            "Explodes on impact within 2.5 blocks."),
    MAGMA("magma_arrow", "Magma Arrow", Rarity.EPIC, 40.0, 10.0, 50_000.0,
            "+40 Damage & +10% Crit Chance when shot.");

    private final String id;
    private final String displayName;
    private final Rarity rarity;
    private final double bonusDamage;
    private final double bonusCritChance;
    private final double stackPrice64;
    private final String passiveDescription;

    ArrowType(
            String id,
            String displayName,
            Rarity rarity,
            double bonusDamage,
            double bonusCritChance,
            double stackPrice64,
            String passiveDescription
    ) {
        this.id = id;
        this.displayName = displayName;
        this.rarity = rarity;
        this.bonusDamage = bonusDamage;
        this.bonusCritChance = bonusCritChance;
        this.stackPrice64 = stackPrice64;
        this.passiveDescription = passiveDescription;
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

    public String getPassiveDescription() {
        return passiveDescription;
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
}
