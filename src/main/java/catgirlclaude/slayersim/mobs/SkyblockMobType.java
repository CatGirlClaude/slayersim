package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.combat.MobHealthManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * SkyBlock island mob definitions (The End & Crimson Isle) with true SkyBlock HP,
 * Defense, Damage, and Combat XP rewards.
 */
public enum SkyblockMobType {
    ENDERMAN("enderman", "Enderman", 42, 4_500.0, 0.0, 500.0, 28.0),
    ZEALOT("zealot", "Zealot", 55, 13_000.0, 0.0, 1_250.0, 40.0),
    ZEALOT_BRUISER("zealot_bruiser", "Zealot Bruiser", 100, 65_000.0, 0.0, 2_200.0, 65.0),
    VOIDLING_FANATIC("voidling_fanatic", "Voidling Fanatic", 85, 750_000.0, 0.0, 3_500.0, 110.0),
    VOIDLING_EXTREMIST("voidling_extremist", "Voidling Extremist", 100, 8_000_000.0, 0.0, 7_500.0, 220.0),
    BLAZE("blaze", "Blaze", 70, 500_000.0, 0.0, 1_500.0, 90.0),
    SMOLDERING_BLAZE("smoldering_blaze", "Smoldering Blaze", 95, 5_500_000.0, 0.0, 3_900.0, 240.0),
    MILLENIA_AGED_BLAZE("millenia_aged_blaze", "Millennia-Aged Blaze", 110, 20_000_000.0, 0.0, 7_000.0, 450.0),
    WITHER_SPECTRE("wither_spectre", "Wither Spectre", 70, 1_000_000.0, 0.0, 2_000.0, 120.0);

    private final String id;
    private final String displayName;
    private final int level;
    private final double maxHealth;
    private final double defense;
    private final double attackDamage;
    private final double combatXp;

    SkyblockMobType(
            String id,
            String displayName,
            int level,
            double maxHealth,
            double defense,
            double attackDamage,
            double combatXp
    ) {
        this.id = id;
        this.displayName = displayName;
        this.level = level;
        this.maxHealth = maxHealth;
        this.defense = defense;
        this.attackDamage = attackDamage;
        this.combatXp = combatXp;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getLevel() {
        return level;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getDefense() {
        return defense;
    }

    public double getAttackDamage() {
        return attackDamage;
    }

    public double getCombatXp() {
        return combatXp;
    }

    /**
     * Resolved lazily so unit tests can inspect {@link SkyblockMobType} without triggering
     * Minecraft entity registry bootstrap.
     */
    public EntityType<? extends LivingEntity> getEntityType() {
        return switch (this) {
            case ENDERMAN, ZEALOT, ZEALOT_BRUISER, VOIDLING_FANATIC, VOIDLING_EXTREMIST -> EntityTypes.ENDERMAN;
            case BLAZE, SMOLDERING_BLAZE, MILLENIA_AGED_BLAZE -> EntityTypes.BLAZE;
            case WITHER_SPECTRE -> EntityTypes.WITHER_SKELETON;
        };
    }

    public LivingEntity spawn(ServerLevel level, double x, double y, double z) {
        LivingEntity entity = getEntityType().create(level, EntitySpawnReason.SPAWNER);
        if (entity == null) {
            return null;
        }
        entity.setPos(x, y, z);
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        MobHealthManager.registerMob(entity, new MobHealthManager.SkyblockMobState(
                displayName,
                levelValue(),
                maxHealth,
                defense,
                0.0,
                combatXp,
                attackDamage
        ));
        if (!level.addFreshEntity(entity)) {
            MobHealthManager.remove(entity.getUUID());
            return null;
        }
        return entity;
    }

    private int levelValue() {
        return level;
    }

    public static SkyblockMobType fromId(String id) {
        if (id == null) {
            return null;
        }
        for (SkyblockMobType type : values()) {
            if (type.id.equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
