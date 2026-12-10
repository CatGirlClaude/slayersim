package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.mobs.SkyblockMobType;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks true SkyBlock Health, Defense, True Defense, Combat XP reward, and
 * attack-speed invulnerability frames for living mobs (without being capped at vanilla's 1024 HP).
 */
public final class MobHealthManager {

    private static final Map<UUID, SkyblockMobState> MOBS = new ConcurrentHashMap<>();

    private MobHealthManager() {
    }

    public static SkyblockMobState registerMob(LivingEntity entity, SkyblockMobState state) {
        MOBS.put(entity.getUUID(), state);
        syncVisuals(entity, state);
        return state;
    }

    public static SkyblockMobState getState(UUID entityId) {
        return MOBS.get(entityId);
    }

    public static SkyblockMobState getOrCreateDefault(LivingEntity entity) {
        return MOBS.computeIfAbsent(entity.getUUID(), id -> {
            double maxHp = Math.max(10.0, entity.getMaxHealth() * 5.0);
            AttributeInstance atkAttr = entity.getAttribute(Attributes.ATTACK_DAMAGE);
            double dmg = atkAttr != null ? Math.max(10.0, atkAttr.getValue() * 5.0) : 20.0;
            String name = entity.getType().getDescription().getString();
            SkyblockMobState created = new SkyblockMobState(name, 1, maxHp, 0.0, 0.0, 10.0, dmg);
            syncVisuals(entity, created);
            return created;
        });
    }

    /**
     * Applies SkyBlock damage to the entity.
     *
     * @return {@code true} if the mob's SkyBlock HP dropped to 0 or below
     */
    public static boolean applyDamage(LivingEntity entity, double damage) {
        if (entity == null || entity.isDeadOrDying() || !entity.isAlive()) {
            return false;
        }
        SkyblockMobState state = getOrCreateDefault(entity);
        if (state.getCurrentHealth() <= 0.0) {
            return false;
        }
        state.setCurrentHealth(Math.max(0.0, state.getCurrentHealth() - Math.max(0.0, damage)));
        syncVisuals(entity, state);
        return state.getCurrentHealth() <= 0.0;
    }

    public static void syncVisuals(LivingEntity entity, SkyblockMobState state) {
        double ratio = state.getMaxHealth() > 0.0
                ? Math.clamp(state.getCurrentHealth() / state.getMaxHealth(), 0.0, 1.0)
                : 0.0;
        if (state.getCurrentHealth() > 0.0 && !entity.isDeadOrDying() && entity.isAlive()) {
            float vanillaMax = entity.getMaxHealth();
            float visualHp = Math.max(1.0f, (float) (ratio * vanillaMax));
            entity.setHealth(Math.min(vanillaMax, visualHp));
        }

        ChatFormatting hpColor = ratio > 0.5 ? ChatFormatting.GREEN : ChatFormatting.YELLOW;
        Component nameplate = Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("Lv" + state.getLevel()).withStyle(ChatFormatting.GRAY))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(state.getDisplayName() + " ").withStyle(ChatFormatting.RED))
                .append(Component.literal(formatCompact(state.getCurrentHealth())).withStyle(hpColor))
                .append(Component.literal("/").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(formatCompact(state.getMaxHealth())).withStyle(ChatFormatting.GREEN))
                .append(Component.literal(SkyblockIcons.HEALTH).withStyle(ChatFormatting.RED));
        entity.setCustomName(nameplate);
        entity.setCustomNameVisible(true);
    }

    public static void finishKill(LivingEntity entity, ServerLevel level) {
        MOBS.remove(entity.getUUID());
        entity.kill(level);
    }

    public static void remove(UUID entityId) {
        MOBS.remove(entityId);
    }

    public static void clear() {
        MOBS.clear();
    }

    public static String formatCompact(double value) {
        double rounded = Math.ceil(Math.max(0.0, value));
        if (rounded >= 1_000_000_000.0) {
            return String.format(Locale.ROOT, "%.2fB", rounded / 1_000_000_000.0);
        }
        if (rounded >= 1_000_000.0) {
            return String.format(Locale.ROOT, "%.1fM", rounded / 1_000_000.0);
        }
        if (rounded >= 10_000.0) {
            return String.format(Locale.ROOT, "%.1fk", rounded / 1_000.0);
        }
        return String.format(Locale.ROOT, "%,.0f", rounded);
    }

    public static final class SkyblockMobState {
        private final String displayName;
        private final int level;
        private final double maxHealth;
        private double currentHealth;
        private double defense;
        private double trueDefense;
        private final double combatXp;
        private double attackDamage;
        private long invulnerableUntilTick;
        private SkyblockMobType mobType;
        private boolean suppressVanillaDrops;

        public SkyblockMobState(
                String displayName,
                int level,
                double maxHealth,
                double defense,
                double trueDefense,
                double combatXp,
                double attackDamage
        ) {
            this.displayName = displayName;
            this.level = Math.max(1, level);
            this.maxHealth = Math.max(1.0, maxHealth);
            this.currentHealth = this.maxHealth;
            this.defense = Math.max(0.0, defense);
            this.trueDefense = Math.max(0.0, trueDefense);
            this.combatXp = Math.max(0.0, combatXp);
            this.attackDamage = Math.max(0.0, attackDamage);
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

        public double getCurrentHealth() {
            return currentHealth;
        }

        public void setCurrentHealth(double currentHealth) {
            this.currentHealth = Math.clamp(currentHealth, 0.0, maxHealth);
        }

        public double getDefense() {
            return defense;
        }

        public void setDefense(double defense) {
            this.defense = Math.max(0.0, defense);
        }

        public double getTrueDefense() {
            return trueDefense;
        }

        public void setTrueDefense(double trueDefense) {
            this.trueDefense = Math.max(0.0, trueDefense);
        }

        public double getCombatXp() {
            return combatXp;
        }

        public double getAttackDamage() {
            return attackDamage;
        }

        public void setAttackDamage(double attackDamage) {
            this.attackDamage = Math.max(0.0, attackDamage);
        }

        public long getInvulnerableUntilTick() {
            return invulnerableUntilTick;
        }

        public void setInvulnerableUntilTick(long invulnerableUntilTick) {
            this.invulnerableUntilTick = invulnerableUntilTick;
        }

        public SkyblockMobType getMobType() {
            return mobType;
        }

        public void setMobType(SkyblockMobType mobType) {
            this.mobType = mobType;
        }

        public boolean shouldSuppressVanillaDrops() {
            return suppressVanillaDrops;
        }

        public void setSuppressVanillaDrops(boolean suppressVanillaDrops) {
            this.suppressVanillaDrops = suppressVanillaDrops;
        }
    }
}
