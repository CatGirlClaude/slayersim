package catgirlclaude.slayersim.items;

import net.minecraft.world.entity.EquipmentSlot;

/**
 * SkyBlock item categories governing reforge compatibility, enchantment applicability,
 * potato book bonuses, and equip slots.
 */
public enum ItemCategory {
    SWORD("SWORD"),
    BOW("BOW"),
    SHORTBOW("SHORTBOW"),
    HELMET("HELMET"),
    CHESTPLATE("CHESTPLATE"),
    LEGGINGS("LEGGINGS"),
    BOOTS("BOOTS"),
    NECKLACE("NECKLACE"),
    CLOAK("CLOAK"),
    BELT("BELT"),
    GLOVES("GLOVES"),
    WAND("WAND"),
    DEPLOYABLE("DEPLOYABLE"),
    ACCESSORY("ACCESSORY"),
    POWER_STONE("POWER STONE"),
    PET_ITEM("PET ITEM"),
    MATERIAL("MATERIAL"),
    MISC("ITEM");

    private final String displayName;

    ItemCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isMeleeWeapon() {
        return this == SWORD;
    }

    public boolean isBow() {
        return this == BOW || this == SHORTBOW;
    }

    public boolean isWeapon() {
        return isMeleeWeapon() || isBow() || this == WAND;
    }

    public boolean isArmor() {
        return this == HELMET || this == CHESTPLATE || this == LEGGINGS || this == BOOTS;
    }

    public boolean isEquipment() {
        return this == NECKLACE || this == CLOAK || this == BELT || this == GLOVES;
    }

    public boolean isWearable() {
        return isArmor() || isEquipment();
    }

    public EquipmentSlot toVanillaArmorSlot() {
        return switch (this) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
            default -> null;
        };
    }
}
