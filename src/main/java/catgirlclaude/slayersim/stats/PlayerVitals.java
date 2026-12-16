package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.pets.PetCombatHooks;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime player vitals (Health, Absorption, Mana, Overflow Mana) and SkyBlock-accurate
 * regeneration formulas, plus synchronization with vanilla hearts and movement speed.
 */
public final class PlayerVitals {

    public static final double COMBAT_1_8_ATTACK_SPEED = 1024.0;
    public static final long HURT_INVULNERABILITY_TICKS = 10L;

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private PlayerVitals() {
    }

    // -------------------------------------------------------------------------
    // Pure wiki-verified formulas
    // -------------------------------------------------------------------------

    /**
     * Base Mana pool is 100 plus total Intelligence (1:1 scaling), always floored to an integer.
     */
    public static int computeMaxMana(double intelligence) {
        return (int) Math.floor(100.0 + Math.max(0.0, intelligence));
    }

    /**
     * Natural Health Regeneration every 2 seconds (40 ticks):
     * {@code ((MaxHealth / 100) + 1.5) * (HealthRegen / 100) * (Vitality / 100) * healMultiplier}.
     */
    public static double computeNaturalHealthRegen(
            double maxHealth,
            double healthRegenStat,
            double vitalityStat,
            double healMultiplier
    ) {
        double baseRegen = (maxHealth / 100.0 + 1.5) * (Math.max(0.0, healthRegenStat) / 100.0);
        return computeHealingAmount(baseRegen, vitalityStat, healMultiplier);
    }

    /**
     * Natural Mana Regeneration every 1 second (20 ticks): 2% of Max Mana, always floored to an integer.
     */
    public static int computeNaturalManaRegen(double maxMana) {
        return computeNaturalManaRegen((int) Math.floor(Math.max(0.0, maxMana)), 1.0);
    }

    /**
     * Natural Mana Regeneration every 1 second (20 ticks): 2% of Max Mana scaled by {@code multiplier},
     * always floored to an integer.
     */
    public static int computeNaturalManaRegen(int maxMana, double multiplier) {
        return computeNaturalManaRegen(maxMana, multiplier, 0.0);
    }

    /**
     * Natural Mana Regeneration every 1 second (20 ticks): 2% of Max Mana scaled by {@code multiplier}
     * plus {@code flatBonusPerSecond} (e.g., Mana VIII potion), floored to an integer.
     */
    public static int computeNaturalManaRegen(int maxMana, double multiplier, double flatBonusPerSecond) {
        return (int) Math.floor(Math.max(0, maxMana) * 0.02 * Math.max(0.0, multiplier)
                + Math.max(0.0, flatBonusPerSecond));
    }

    /**
     * Incoming self-healing scaled by Vitality ({@code base = 100}) and boss debuffs
     * such as Voidgloom's Broken Heart Radiation ({@code healMultiplier}).
     */
    public static double computeHealingAmount(double baseHeal, double vitalityStat, double healMultiplier) {
        if (baseHeal <= 0.0) {
            return 0.0;
        }
        return baseHeal * (Math.max(0.0, vitalityStat) / 100.0) * Math.max(0.0, healMultiplier);
    }

    /**
     * Converts SkyBlock Speed (base 100, default cap 400) to vanilla {@code MOVEMENT_SPEED}.
     */
    public static double computeVanillaSpeed(double skyblockSpeed) {
        return 0.1 * (Math.max(0.0, skyblockSpeed) / 100.0);
    }

    /**
     * Hypixel SkyBlock stepped vanilla heart bar scaling (20 to 40 vanilla half-hearts).
     */
    public static float computeVanillaMaxHearts(double skyblockMaxHealth) {
        if (skyblockMaxHealth < 125.0) return 20.0f;
        if (skyblockMaxHealth < 165.0) return 22.0f;
        if (skyblockMaxHealth < 230.0) return 24.0f;
        if (skyblockMaxHealth < 300.0) return 26.0f;
        if (skyblockMaxHealth < 400.0) return 28.0f;
        if (skyblockMaxHealth < 500.0) return 30.0f;
        if (skyblockMaxHealth < 650.0) return 32.0f;
        if (skyblockMaxHealth < 800.0) return 34.0f;
        if (skyblockMaxHealth < 1000.0) return 36.0f;
        if (skyblockMaxHealth < 1250.0) return 38.0f;
        return 40.0f;
    }

    /**
     * Maps SkyBlock health to integer vanilla half-hearts in {@code [1, vanillaMaxHearts]},
     * matching the client HUD's {@code ceil(health)} quantization without fractional float drift.
     */
    public static float computeVanillaVisualHealth(double currentHealth, double maxHealth, float vanillaMaxHearts) {
        double safeMax = Math.max(1.0, maxHealth);
        float safeVanillaMax = Math.max(1.0f, vanillaMaxHearts);
        if (currentHealth >= safeMax) {
            return safeVanillaMax;
        }
        if (currentHealth <= 0.0) {
            return 1.0f;
        }
        int halfHearts = (int) Math.ceil(((currentHealth * safeVanillaMax) / safeMax) - 1e-9);
        return (float) Math.clamp(halfHearts, 1, (int) safeVanillaMax);
    }

    // -------------------------------------------------------------------------
    // Live per-player state management
    // -------------------------------------------------------------------------

    public static State getOrCreate(ServerPlayer player, StatBlock stats) {
        return STATES.computeIfAbsent(player.getUUID(), id -> State.full(stats));
    }

    public static boolean isInvulnerable(ServerPlayer player, long currentTick) {
        State state = STATES.get(player.getUUID());
        return state != null && state.isInvulnerable(currentTick);
    }

    public static void remove(UUID playerId) {
        STATES.remove(playerId);
    }

    public static void clearAll() {
        STATES.clear();
    }

    public static void tick(ServerPlayer player, StatBlock stats) {
        State state = getOrCreate(player, stats);
        double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));
        int maxMana = computeMaxMana(stats.get(Stat.INTELLIGENCE));

        state.clampToMax(maxHp, maxMana);
        state.tickCounter++;

        // Mana regenerates every 20 ticks (1s)
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (state.tickCounter % 20 == 0) {
            double manaMult = PetCombatHooks.getManaRegenMultiplier(profile);
            double flatManaBonus = PlayerBuffManager.getBonusManaRegenPerSecond(profile);
            state.restoreMana(computeNaturalManaRegen(maxMana, manaMult, flatManaBonus), maxMana);
        }

        // Health regenerates every 40 ticks (2s)
        if (state.tickCounter % 40 == 0 && state.currentHealth < maxHp) {
            double regen = computeNaturalHealthRegen(
                    maxHp,
                    stats.get(Stat.HEALTH_REGEN),
                    stats.get(Stat.VITALITY),
                    state.healMultiplier
            );
            state.currentHealth = Math.min(maxHp, state.currentHealth + regen);
        }

        // Ensure vanilla natural regen stays off so FoodData/Peaceful regen never fights SkyBlock regen
        if (player.level() instanceof ServerLevel level
                && Boolean.TRUE.equals(level.getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION))) {
            level.getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, level.getServer());
        }

        // Keep hunger full so sprinting always works and starvation never interferes
        // (vanilla food/peaceful natural regen is disabled via GameRules.NATURAL_HEALTH_REGENERATION = false)
        if (player.getFoodData().getFoodLevel() != 20) {
            player.getFoodData().setFoodLevel(20);
        }
        if (player.getFoodData().getSaturationLevel() < 5.0f) {
            player.getFoodData().setSaturation(5.0f);
        }

        // Sync vanilla heart bar proportionally (integer half-hearts, never 0 while alive)
        syncVisualHealth(player, state, stats);

        // Sync movement speed
        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        double vanillaSpeed = computeVanillaSpeed(stats.get(Stat.SPEED));
        if (speedAttr != null && Math.abs(speedAttr.getBaseValue() - vanillaSpeed) > 1e-5) {
            speedAttr.setBaseValue(vanillaSpeed);
        }

        // Neutralize 1.9+ attack cooldown for classic 1.8-style SkyBlock combat feel
        AttributeInstance attackSpeedAttr = player.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeedAttr != null && Math.abs(attackSpeedAttr.getBaseValue() - COMBAT_1_8_ATTACK_SPEED) > 0.01) {
            attackSpeedAttr.setBaseValue(COMBAT_1_8_ATTACK_SPEED);
        }

        // Sync pet knockback immunity (Dwarf Turtle Shelmet / Hephaestus Shelmet)
        AttributeInstance kbAttr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        double targetKb = PetCombatHooks.hasKnockbackImmunity(profile) ? 1.0 : 0.0;
        if (kbAttr != null && Math.abs(kbAttr.getBaseValue() - targetKb) > 0.01) {
            kbAttr.setBaseValue(targetKb);
        }

        // Sync Phoenix Magic Bird flight on Private Island for survival/adventure players
        if (!player.isCreative() && !player.isSpectator()) {
            boolean allowFlight = IslandId.fromDimension(player.level().dimension()) == IslandId.PRIVATE_ISLAND
                    && PetCombatHooks.hasPrivateIslandFlight(profile);
            if (player.getAbilities().mayfly != allowFlight) {
                player.getAbilities().mayfly = allowFlight;
                if (!allowFlight && player.getAbilities().flying) {
                    player.getAbilities().flying = false;
                }
                player.onUpdateAbilities();
            }
        }
    }

    /**
     * Synchronizes vanilla heart bar proportionally to SkyBlock health.
     */
    public static void syncVisualHealth(ServerPlayer player, State state, StatBlock stats) {
        double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));
        float vanillaMax = computeVanillaMaxHearts(maxHp);
        AttributeInstance maxHpAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null && Math.abs(maxHpAttr.getBaseValue() - vanillaMax) > 0.01) {
            maxHpAttr.setBaseValue(vanillaMax);
        }
        float targetHp = computeVanillaVisualHealth(state.currentHealth, maxHp, vanillaMax);
        if (Math.abs(player.getHealth() - targetHp) > 0.001f) {
            player.setHealth(targetHp);
        }
    }

    public static final class State {
        private double currentHealth;
        private double absorption;
        private int currentMana;
        private int overflowMana;
        private double healMultiplier = 1.0;
        private int tickCounter = 0;
        private long invulnerableUntilTick = 0L;
        private long damageInvulnerableUntilTick = 0L;

        private State(double currentHealth, int currentMana) {
            this.currentHealth = currentHealth;
            this.currentMana = Math.max(0, currentMana);
        }

        public static State full(StatBlock stats) {
            return new State(
                    Math.max(1.0, stats.get(Stat.HEALTH)),
                    computeMaxMana(stats.get(Stat.INTELLIGENCE))
            );
        }

        public double getCurrentHealth() {
            return currentHealth;
        }

        public double getAbsorption() {
            return absorption;
        }

        public void setAbsorption(double absorption) {
            this.absorption = Math.max(0.0, absorption);
        }

        public int getCurrentMana() {
            return currentMana;
        }

        public int getOverflowMana() {
            return overflowMana;
        }

        public void setOverflowMana(double overflowMana) {
            this.overflowMana = (int) Math.floor(Math.max(0.0, overflowMana));
        }

        public void setOverflowMana(int overflowMana) {
            this.overflowMana = Math.max(0, overflowMana);
        }

        public double getHealMultiplier() {
            return healMultiplier;
        }

        public void setHealMultiplier(double healMultiplier) {
            this.healMultiplier = Math.max(0.0, healMultiplier);
        }

        public long getInvulnerableUntilTick() {
            return invulnerableUntilTick;
        }

        public void grantInvulnerability(long currentTick, long durationTicks) {
            if (durationTicks > 0L) {
                this.invulnerableUntilTick = Math.max(this.invulnerableUntilTick, currentTick + durationTicks);
            }
        }

        public boolean isInvulnerable(long currentTick) {
            return currentTick < this.invulnerableUntilTick;
        }

        public long getDamageInvulnerableUntilTick() {
            return damageInvulnerableUntilTick;
        }

        public void grantDamageInvulnerability(long currentTick, long durationTicks) {
            if (durationTicks > 0L) {
                this.damageInvulnerableUntilTick = Math.max(this.damageInvulnerableUntilTick, currentTick + durationTicks);
            }
        }

        public boolean isDamageInvulnerable(long currentTick) {
            return currentTick < this.damageInvulnerableUntilTick;
        }

        public void clampToMax(double maxHp, int maxMana) {
            if (currentHealth > maxHp) {
                currentHealth = maxHp;
            }
            int safeMaxMana = Math.max(0, maxMana);
            if (currentMana > safeMaxMana) {
                currentMana = safeMaxMana;
            }
        }

        public void resetToFull(StatBlock stats) {
            this.currentHealth = Math.max(1.0, stats.get(Stat.HEALTH));
            this.absorption = 0.0;
            this.currentMana = computeMaxMana(stats.get(Stat.INTELLIGENCE));
            this.healMultiplier = 1.0;
        }

        /**
         * Applies incoming SkyBlock damage (absorption first, then health).
         *
         * @return {@code true} if health dropped to 0 or below (lethal)
         */
        public boolean applyDamage(double amount) {
            if (amount <= 0.0) {
                return false;
            }
            double remaining = amount;
            if (absorption > 0.0) {
                double absorbed = Math.min(absorption, remaining);
                absorption -= absorbed;
                remaining -= absorbed;
            }
            currentHealth = Math.max(0.0, currentHealth - remaining);
            return currentHealth <= 0.0;
        }

        public double heal(double baseAmount, StatBlock stats) {
            double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));
            double actual = computeHealingAmount(baseAmount, stats.get(Stat.VITALITY), healMultiplier);
            double before = currentHealth;
            currentHealth = Math.min(maxHp, currentHealth + actual);
            return currentHealth - before;
        }

        /**
         * Attempts to spend {@code cost} mana (floored to {@code int}) from regular mana first,
         * then overflow mana.
         */
        public boolean consumeMana(double cost) {
            int intCost = (int) Math.floor(Math.max(0.0, cost));
            if (intCost <= 0) {
                return true;
            }
            if ((long) currentMana + (long) overflowMana < intCost) {
                return false;
            }
            if (currentMana >= intCost) {
                currentMana -= intCost;
                return true;
            }
            int remainder = intCost - currentMana;
            currentMana = 0;
            overflowMana -= remainder;
            return true;
        }

        public void restoreMana(double amount, int maxMana) {
            int intAmount = (int) Math.floor(Math.max(0.0, amount));
            if (intAmount > 0) {
                this.currentMana = Math.min(Math.max(0, maxMana), this.currentMana + intAmount);
            }
        }

        public boolean consumeSoulflow(SkyblockProfile profile, int cost) {
            if (cost <= 0) {
                return true;
            }
            if (profile.getSoulflow() < cost) {
                return false;
            }
            profile.setSoulflow(profile.getSoulflow() - cost);
            return true;
        }
    }
}
