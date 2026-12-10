package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.combat.MobHealthManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * SkyBlock island mob definitions (The End & Crimson Isle) with true SkyBlock HP,
 * Defense, Damage, Combat XP rewards, and drop tables.
 */
public enum SkyblockMobType {
    ENDERMAN("enderman", "Enderman", 42, 4_500.0, 0.0, 500.0, 28.0, List.of(
            new MobDrop("ENDER_PEARL", 1, 2, 1.0, false, false),
            new MobDrop("ENCHANTED_ENDER_PEARL", 1, 1, 0.01, true, false)
    )),
    ZEALOT("zealot", "Zealot", 55, 13_000.0, 0.0, 1_250.0, 40.0, List.of(
            new MobDrop("ENDER_PEARL", 2, 3, 1.0, false, false),
            new MobDrop("ENCHANTED_ENDER_PEARL", 1, 1, 0.02, true, false),
            new MobDrop("SUMMONING_EYE", 1, 1, 1.0 / 420.0, true, true)
    )),
    ZEALOT_BRUISER("zealot_bruiser", "Zealot Bruiser", 100, 65_000.0, 0.0, 2_200.0, 65.0, List.of(
            new MobDrop("ENDER_PEARL", 3, 5, 1.0, false, false),
            new MobDrop("ENCHANTED_ENDER_PEARL", 1, 1, 0.04, true, false),
            new MobDrop("SUMMONING_EYE", 1, 1, 1.0 / 380.0, true, true)
    )),
    VOIDLING_FANATIC("voidling_fanatic", "Voidling Fanatic", 85, 750_000.0, 0.0, 3_500.0, 110.0, List.of(
            new MobDrop("ENDER_PEARL", 4, 5, 1.0, false, false),
            new MobDrop("ENCHANTED_ENDER_PEARL", 1, 1, 0.01, true, false)
    )),
    VOIDLING_EXTREMIST("voidling_extremist", "Voidling Extremist", 100, 8_000_000.0, 0.0, 7_500.0, 220.0, List.of(
            new MobDrop("ENDER_PEARL", 32, 32, 1.0, false, false),
            new MobDrop("ENCHANTED_ENDER_PEARL", 1, 1, 0.16, false, false),
            new MobDrop("SUMMONING_EYE", 1, 1, 0.0004, true, true)
    )),
    BLAZE("blaze", "Blaze", 70, 500_000.0, 0.0, 1_500.0, 90.0, List.of(
            new MobDrop("BLAZE_ROD", 1, 2, 1.0, false, false),
            new MobDrop("BLAZE_ASHES", 1, 1, 0.20, false, false)
    )),
    SMOLDERING_BLAZE("smoldering_blaze", "Smoldering Blaze", 95, 5_500_000.0, 0.0, 3_900.0, 240.0, List.of(
            new MobDrop("BLAZE_ROD", 2, 3, 1.0, false, false),
            new MobDrop("BLAZE_ASHES", 1, 1, 0.50, false, false)
    )),
    MILLENIA_AGED_BLAZE("millenia_aged_blaze", "Millennia-Aged Blaze", 110, 20_000_000.0, 0.0, 7_000.0, 450.0, List.of(
            new MobDrop("BLAZE_ROD", 32, 32, 1.0, false, false),
            new MobDrop("BLAZE_ASHES", 1, 1, 1.0, false, false)
    )),
    WITHER_SPECTRE("wither_spectre", "Wither Spectre", 70, 1_000_000.0, 0.0, 2_000.0, 120.0, List.of(
            new MobDrop("SULPHUR", 1, 1, 1.0, false, false),
            new MobDrop("SPECTRE_DUST", 1, 1, 0.20, false, false),
            new MobDrop("REDSTONE", 1, 1, 0.20, false, false)
    ));

    public record MobDrop(
            String skyblockItemId,
            int minCount,
            int maxCount,
            double baseChance,
            boolean affectedByMagicFind,
            boolean announceRare
    ) {
        public double computeEffectiveChance(double magicFind) {
            double mfMultiplier = affectedByMagicFind ? (1.0 + Math.max(0.0, magicFind) / 100.0) : 1.0;
            return Math.clamp(baseChance * mfMultiplier, 0.0, 1.0);
        }

        public int rollAmount(DoubleSupplier rng01) {
            if (minCount >= maxCount) {
                return minCount;
            }
            int span = (maxCount - minCount) + 1;
            int offset = Math.min(span - 1, Math.max(0, (int) (rng01.getAsDouble() * span)));
            return minCount + offset;
        }
    }

    public record RolledMobDrop(MobDrop drop, int amount, double effectiveChance) {
    }

    private final String id;
    private final String displayName;
    private final int level;
    private final double maxHealth;
    private final double defense;
    private final double attackDamage;
    private final double combatXp;
    private final List<MobDrop> drops;

    SkyblockMobType(
            String id,
            String displayName,
            int level,
            double maxHealth,
            double defense,
            double attackDamage,
            double combatXp,
            List<MobDrop> drops
    ) {
        this.id = id;
        this.displayName = displayName;
        this.level = level;
        this.maxHealth = maxHealth;
        this.defense = defense;
        this.attackDamage = attackDamage;
        this.combatXp = combatXp;
        this.drops = List.copyOf(drops);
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

    public List<MobDrop> getDrops() {
        return drops;
    }

    public List<RolledMobDrop> rollDrops(double magicFind, DoubleSupplier rng01) {
        if (drops.isEmpty()) {
            return List.of();
        }
        List<RolledMobDrop> rolled = new ArrayList<>();
        for (MobDrop drop : drops) {
            double effectiveChance = drop.computeEffectiveChance(magicFind);
            if (effectiveChance >= 1.0 || rng01.getAsDouble() < effectiveChance) {
                int amount = drop.rollAmount(rng01);
                if (amount > 0) {
                    rolled.add(new RolledMobDrop(drop, amount, effectiveChance));
                }
            }
        }
        return List.copyOf(rolled);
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
        MobHealthManager.SkyblockMobState state = new MobHealthManager.SkyblockMobState(
                displayName,
                levelValue(),
                maxHealth,
                defense,
                0.0,
                combatXp,
                attackDamage
        );
        state.setMobType(this);
        state.setSuppressVanillaDrops(true);
        MobHealthManager.registerMob(entity, state);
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
