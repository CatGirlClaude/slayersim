package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.WeaponItem;
import catgirlclaude.slayersim.logging.SlayerSimLogger;
import catgirlclaude.slayersim.mobs.SkyblockMobType;
import catgirlclaude.slayersim.pets.PetCombatHooks;
import catgirlclaude.slayersim.slayer.SlayerBossController;
import catgirlclaude.slayersim.slayer.SlayerQuestManager;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.SkyblockPotionEffect;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.world.DropDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Single combat calculation and execution gate for SlayerSim.
 *
 * <p>All formulas match modern Hypixel SkyBlock (no legacy {@code Strength / 5} term).</p>
 */
public final class DamageEngine {

    public static final double KNOCKBACK_HORIZONTAL_RETENTION = 0.40;
    public static final double KNOCKBACK_VERTICAL_RETENTION = 0.40;
    public static final double KNOCKBACK_BASE_HORIZONTAL = 0.26;
    public static final double KNOCKBACK_SPRINT_HORIZONTAL = 0.16;
    public static final double KNOCKBACK_ENCHANT_HORIZONTAL = 0.18;
    public static final double KNOCKBACK_GROUND_VERTICAL = 0.28;
    public static final double KNOCKBACK_AIR_VERTICAL = 0.16;
    public static final double KNOCKBACK_MAX_VERTICAL = 0.34;

    private static final ThreadLocal<Boolean> BYPASS_MIXIN = ThreadLocal.withInitial(() -> false);
    private static final List<QueuedFerocityHit> FEROCITY_QUEUE = new LinkedList<>();

    private record QueuedFerocityHit(
            UUID attackerId,
            UUID targetId,
            ServerLevel level,
            DamageContext context,
            long executeAtTick
    ) {
    }

    private DamageEngine() {
    }

    public static boolean isBypassingMixin() {
        return Boolean.TRUE.equals(BYPASS_MIXIN.get());
    }

    public static void withMixinBypass(Runnable action) {
        boolean previous = isBypassingMixin();
        BYPASS_MIXIN.set(true);
        try {
            action.run();
        } finally {
            BYPASS_MIXIN.set(previous);
        }
    }

    // -------------------------------------------------------------------------
    // Pure wiki-verified formulas (deterministic, unit-tested)
    // -------------------------------------------------------------------------

    /**
     * Modern Hypixel SkyBlock Melee / Bow damage formula:
     * {@code (5 + WeaponDamage) * (1 + Strength / 100) * (isCrit ? (1 + CritDamage / 100) : 1) * (1 + Additive% / 100) * Multiplicative}.
     */
    public static double calculateMeleeOrBowDamage(
            double weaponDamage,
            double strength,
            double critDamage,
            boolean isCrit,
            double additiveBonusPercent,
            double multiplicativeMultiplier
    ) {
        double base = 5.0 + Math.max(0.0, weaponDamage);
        double strMult = 1.0 + Math.max(0.0, strength) / 100.0;
        double critMult = isCrit ? (1.0 + Math.max(0.0, critDamage) / 100.0) : 1.0;
        double additiveMult = 1.0 + additiveBonusPercent / 100.0;
        return Math.max(0.0, base * strMult * critMult * additiveMult * multiplicativeMultiplier);
    }

    /**
     * Hypixel SkyBlock Magic Ability damage formula:
     * {@code BaseAbilityDamage * (1 + (Intelligence / 100) * AbilityScaling) * (1 + AbilityDamageStat / 100) * (1 + Additive% / 100) * Multiplicative}.
     */
    public static double calculateAbilityDamage(
            double baseAbilityDamage,
            double intelligence,
            double abilityScaling,
            double abilityDamageStat,
            double additiveBonusPercent,
            double multiplicativeMultiplier
    ) {
        double intMult = 1.0 + (Math.max(0.0, intelligence) / 100.0) * Math.max(0.0, abilityScaling);
        double adMult = 1.0 + Math.max(0.0, abilityDamageStat) / 100.0;
        double additiveMult = 1.0 + additiveBonusPercent / 100.0;
        return Math.max(0.0, baseAbilityDamage * intMult * adMult * additiveMult * multiplicativeMultiplier);
    }

    public static double computeDefenseReduction(double defense) {
        double d = Math.max(0.0, defense);
        return d / (d + 100.0);
    }

    public static double mitigateByDefense(double damage, double defense) {
        return Math.max(0.0, damage) * (100.0 / (Math.max(0.0, defense) + 100.0));
    }

    public static double mitigateByTrueDefense(double damage, double trueDefense) {
        return Math.max(0.0, damage) * (100.0 / (Math.max(0.0, trueDefense) + 100.0));
    }

    /**
     * Hypixel SkyBlock Fall Damage formula:
     * Safe height is {@code 3 + featherFallingLevel} blocks; each excess block deals
     * {@code 5% of MaxHealth}, reduced by {@code 5% per Feather Falling level}.
     */
    public static double calculateFallDamage(
            double fallDistanceBlocks,
            double maxHealth,
            int featherFallingLevel
    ) {
        int safeLevel = Math.max(0, featherFallingLevel);
        double excessBlocks = fallDistanceBlocks - (3.0 + safeLevel);
        return calculateFallDamageFromExcess(excessBlocks, maxHealth, safeLevel);
    }

    /**
     * Computes Hypixel SkyBlock Fall Damage from excess fall blocks beyond safe fall height.
     */
    public static double calculateFallDamageFromExcess(
            double excessBlocks,
            double maxHealth,
            int featherFallingLevel
    ) {
        if (excessBlocks <= 0.0 || maxHealth <= 0.0) {
            return 0.0;
        }
        double reduction = Math.min(1.0, 0.05 * Math.max(0, featherFallingLevel));
        return maxHealth * 0.05 * excessBlocks * (1.0 - reduction);
    }

    /**
     * Returns {@code true} when a {@link DamageSource} represents True Damage (environmental hazards,
     * fire, lava, wither, drowning, suffocation, cactus, freezing, etc.).
     */
    public static boolean isEnvironmentalTrueDamage(DamageSource source) {
        if (source == null) {
            return false;
        }
        return source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypes.LAVA)
                || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.WITHER_SKULL)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.FREEZE)
                || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.CRAMMING);
    }

    /**
     * Ferocity extra strike roll: 1 guaranteed extra hit per 100 Ferocity,
     * plus remainder % chance for +1 hit (natural cap 500 Ferocity -> 5 extra hits).
     */
    public static int rollFerocityExtraHits(double ferocity, DoubleSupplier random01) {
        double clamped = Math.clamp(ferocity, 0.0, 500.0);
        int guaranteed = (int) (clamped / 100.0);
        double remainderPercent = clamped % 100.0;
        if (remainderPercent > 0.0 && random01.getAsDouble() * 100.0 < remainderPercent) {
            return guaranteed + 1;
        }
        return guaranteed;
    }

    /**
     * Invulnerability ticks granted to a mob after a hit based on Bonus Attack Speed:
     * 10 ticks at 0 AS down to 5 ticks at 82–100 AS.
     */
    public static int computeInvulnerabilityTicks(double bonusAttackSpeed) {
        double clamped = Math.clamp(bonusAttackSpeed, -50.0, 100.0);
        return Math.max(1, (int) Math.round(10.0 / (1.0 + clamped / 100.0)));
    }

    /**
     * Computes classic 1.8 / Hypixel-style knockback velocity for a melee hit.
     *
     * @return 3-element array {@code {vx, vy, vz}}
     */
    public static double[] computeClassicKnockbackVelocity(
            double currentVx,
            double currentVy,
            double currentVz,
            double dirX,
            double dirZ,
            boolean sprinting,
            int knockbackEnchantLevel,
            double targetKnockbackResistance,
            boolean targetOnGround
    ) {
        double resist = Math.clamp(targetKnockbackResistance, 0.0, 1.0);
        if (resist >= 1.0) {
            return new double[]{currentVx, currentVy, currentVz};
        }
        double len = Math.hypot(dirX, dirZ);
        if (len < 1e-6) {
            return new double[]{currentVx, currentVy, currentVz};
        }
        double nx = dirX / len;
        double nz = dirZ / len;

        double horiz = (KNOCKBACK_BASE_HORIZONTAL
                + (sprinting ? KNOCKBACK_SPRINT_HORIZONTAL : 0.0)
                + Math.max(0, knockbackEnchantLevel) * KNOCKBACK_ENCHANT_HORIZONTAL) * (1.0 - resist);
        double vx = currentVx * KNOCKBACK_HORIZONTAL_RETENTION + nx * horiz;
        double vz = currentVz * KNOCKBACK_HORIZONTAL_RETENTION + nz * horiz;
        double baseUp = targetOnGround ? KNOCKBACK_GROUND_VERTICAL : KNOCKBACK_AIR_VERTICAL;
        double vy = Math.min(KNOCKBACK_MAX_VERTICAL, currentVy * KNOCKBACK_VERTICAL_RETENTION + baseUp * (1.0 - resist));
        return new double[]{vx, vy, vz};
    }

    public static DamageResult evaluate(
            StatBlock attackerStats,
            DamageContext ctx,
            DoubleSupplier critRoll01,
            DoubleSupplier ferocityRoll01
    ) {
        boolean isCrit = ctx.canCrit() && (critRoll01.getAsDouble() * 100.0 < attackerStats.get(Stat.CRIT_CHANCE));

        double raw = switch (ctx.type()) {
            case MELEE, BOW, FEROCITY -> calculateMeleeOrBowDamage(
                    ctx.baseDamage(),
                    attackerStats.get(Stat.STRENGTH),
                    attackerStats.get(Stat.CRIT_DAMAGE),
                    isCrit,
                    ctx.additiveBonusPercent(),
                    ctx.multiplicativeMultiplier()
            );
            case ABILITY -> calculateAbilityDamage(
                    ctx.baseDamage(),
                    attackerStats.get(Stat.INTELLIGENCE),
                    ctx.abilityScaling(),
                    attackerStats.get(Stat.ABILITY_DAMAGE),
                    ctx.additiveBonusPercent(),
                    ctx.multiplicativeMultiplier()
            );
            case TRUE_DAMAGE -> Math.max(0.0, ctx.baseDamage());
        };

        double mitigated;
        double reduction;
        if (ctx.type() == DamageType.TRUE_DAMAGE) {
            reduction = computeDefenseReduction(ctx.targetTrueDefense());
            mitigated = mitigateByTrueDefense(raw, ctx.targetTrueDefense());
        } else {
            reduction = computeDefenseReduction(ctx.targetDefense());
            mitigated = mitigateByDefense(raw, ctx.targetDefense());
        }

        int extraHits = ctx.allowFerocity()
                ? rollFerocityExtraHits(attackerStats.get(Stat.FEROCITY), ferocityRoll01)
                : 0;

        String breakdown = String.format(
                Locale.ROOT,
                "[%s] base=%.1f str=%.0f cd=%.0f crit=%s add=%.0f%% mult=%.2fx -> raw=%.1f, dr=%.1f%% -> final=%.1f (fero=%d)",
                ctx.type(),
                ctx.baseDamage(),
                attackerStats.get(Stat.STRENGTH),
                attackerStats.get(Stat.CRIT_DAMAGE),
                isCrit,
                ctx.additiveBonusPercent(),
                ctx.multiplicativeMultiplier(),
                raw,
                reduction * 100.0,
                mitigated,
                extraHits
        );

        return new DamageResult(ctx.type(), raw, mitigated, isCrit, extraHits, reduction, breakdown);
    }

    /**
     * Formats a single-line verbose breakdown of enemy-dealt (entity-to-player) damage.
     */
    public static String formatIncomingDamageBreakdown(
            String attackerName,
            boolean isTrueDamage,
            double rawDamage,
            double defenseStat,
            double mitigationFraction,
            double finalDamage,
            double absorbed,
            double hpBefore,
            double hpAfter,
            double maxHp,
            boolean lethal
    ) {
        String safeName = (attackerName == null || attackerName.isBlank()) ? "Unknown" : attackerName;
        double safeRaw = Math.max(0.0, rawDamage);
        double safeDef = Math.max(0.0, defenseStat);
        double safeReduction = Math.clamp(mitigationFraction, 0.0, 1.0);
        double safeFinal = Math.max(0.0, finalDamage);
        double safeAbsorbed = Math.max(0.0, absorbed);
        double safeHpBefore = Math.max(0.0, hpBefore);
        double safeHpAfter = Math.max(0.0, hpAfter);
        double safeMaxHp = Math.max(1.0, maxHp);

        String typeLabel = isTrueDamage ? "TRUE_DAMAGE" : "NORMAL";
        String defLabel = isTrueDamage ? "tdef" : "def";

        StringBuilder vitalsDetail = new StringBuilder();
        if (safeAbsorbed > 0.0) {
            vitalsDetail.append(String.format(Locale.ROOT, "abs=-%.1f, ", safeAbsorbed));
        }
        vitalsDetail.append(String.format(Locale.ROOT, "hp=%.1f->%.1f/%.1f", safeHpBefore, safeHpAfter, safeMaxHp));
        if (lethal) {
            vitalsDetail.append(", lethal");
        }

        return String.format(
                Locale.ROOT,
                "[INCOMING:%s] %s: raw=%.1f %s=%.0f dr=%.1f%% -> final=%.1f (%s)",
                typeLabel,
                safeName,
                safeRaw,
                defLabel,
                safeDef,
                safeReduction * 100.0,
                safeFinal,
                vitalsDetail
        );
    }

    // -------------------------------------------------------------------------
    // Live Server Combat Gate
    // -------------------------------------------------------------------------

    public static boolean isTargetDead(LivingEntity target) {
        if (target == null) {
            return true;
        }
        MobHealthManager.SkyblockMobState state = MobHealthManager.getState(target.getUUID());
        return isDeadTargetState(
                target.isDeadOrDying(),
                target.isAlive(),
                state != null,
                state != null ? state.getCurrentHealth() : 0.0
        );
    }

    static boolean isDeadTargetState(
            boolean deadOrDying,
            boolean alive,
            boolean hasSkyblockState,
            double skyblockCurrentHealth
    ) {
        return deadOrDying || !alive || (hasSkyblockState && skyblockCurrentHealth <= 0.0);
    }

    /**
     * Handles a player melee hit intercepted from vanilla {@code LivingEntity.hurtServer}.
     */
    public static boolean handleVanillaMeleeAttack(
            ServerPlayer attacker,
            LivingEntity target,
            float vanillaAmount
    ) {
        if (ShortbowManager.isShortbow(attacker.getItemInHand(InteractionHand.MAIN_HAND))) {
            return false;
        }
        if (!(target.level() instanceof ServerLevel level) || isTargetDead(target)) {
            return false;
        }
        MobHealthManager.SkyblockMobState mobState = MobHealthManager.getOrCreateDefault(target);
        long now = level.getServer().getTickCount();
        if (now < mobState.getInvulnerableUntilTick()) {
            return false;
        }

        SkyblockProfile profile = ProfileManager.getProfile(attacker);
        StatBlock stats = StatPipeline.getStats(attacker);
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());

        ItemDef heldDef = ItemRegistry.resolve(attacker.getItemInHand(InteractionHand.MAIN_HAND));
        ItemRequirement unmetHeldReq = heldDef != null ? heldDef.firstUnmetRequirement(profile) : null;
        boolean heldUsable = heldDef == null || unmetHeldReq == null;
        if (unmetHeldReq != null) {
            ItemRequirement.notifyCannotUse(attacker, unmetHeldReq);
        }

        double weaponDamage = !heldUsable
                ? 0.0
                : (stats.get(Stat.DAMAGE) > 0.0 ? stats.get(Stat.DAMAGE) : Math.max(0.0, vanillaAmount));

        double additiveBonus = CombatXpManager.getCombatDamageBonusPercent(combatLevel)
                + PetCombatHooks.getAdditiveDamageBonus(attacker, target, profile);
        if (heldDef != null && heldUsable) {
            ItemData data = heldDef.data();
            if (heldDef.item() instanceof WeaponItem weaponItem) {
                additiveBonus += weaponItem.getBonusAdditiveDamagePercent(attacker, target, data);
            }
            additiveBonus += computeMeleeEnchantBonusPercent(stats, mobState, target, data);
            if (heldDef.getReforge() == Reforge.FABLED && ThreadLocalRandom.current().nextDouble() < 0.25) {
                additiveBonus += ThreadLocalRandom.current().nextDouble(0.0, 15.0);
            }
        }

        DamageContext ctx = DamageContext.melee(
                weaponDamage,
                additiveBonus,
                1.0,
                mobState.getDefense()
        );

        mobState.setInvulnerableUntilTick(now + computeInvulnerabilityTicks(stats.get(Stat.BONUS_ATTACK_SPEED)));
        DamageResult result = applyPlayerHitToMob(attacker, target, level, stats, profile, mobState, ctx);
        if (result == null) {
            return false;
        }
        PetCombatHooks.onPlayerMeleeHit(attacker, target, profile, stats, now);
        if (heldDef != null && heldUsable) {
            ItemData data = heldDef.data();
            if (heldDef.item() instanceof WeaponItem weaponItem) {
                weaponItem.onMeleeHit(attacker, target, data, result);
            }
            PlayerVitals.State vitals = PlayerVitals.getOrCreate(attacker, stats);
            int syphonLvl = data.getEnchantLevel(Enchant.SYPHON);
            if (syphonLvl > 0 && result.critical()) {
                double heal = Enchant.SYPHON.getSyphonHealAmount(syphonLvl, stats.get(Stat.HEALTH), stats.get(Stat.CRIT_DAMAGE));
                vitals.heal(heal, stats);
            }
            int manaStealLvl = data.getEnchantLevel(Enchant.MANA_STEAL);
            if (manaStealLvl > 0) {
                int maxMana = PlayerVitals.computeMaxMana(stats.get(Stat.INTELLIGENCE));
                double restored = Enchant.MANA_STEAL.getManaStealRestore(manaStealLvl, maxMana);
                vitals.restoreMana(restored, maxMana);
            }
        }
        return true;
    }

    /**
     * Evaluates and applies a SkyBlock bow/shortbow hit with arrow stats, bow enchants,
     * Overload mega-crits, and Armorshred defense reduction.
     */
    public static DamageResult handleBowHit(
            ServerPlayer shooter,
            LivingEntity target,
            ItemDef bowDef,
            ArrowType arrowType,
            double distanceBlocks,
            double damageScale
    ) {
        if (!(target.level() instanceof ServerLevel level) || isTargetDead(target)) {
            return null;
        }
        MobHealthManager.SkyblockMobState mobState = MobHealthManager.getOrCreateDefault(target);
        SkyblockProfile profile = ProfileManager.getProfile(shooter);
        StatBlock stats = StatPipeline.getStats(shooter);
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());

        boolean bowUsable = bowDef == null || bowDef.meetsRequirements(profile);
        double weaponDamage = (bowUsable ? stats.get(Stat.DAMAGE) : 0.0)
                + (arrowType != null ? arrowType.getBonusDamage() : 0.0);
        double extraCritChance = arrowType != null ? arrowType.getBonusCritChance() : 0.0;
        StatBlock effectiveStats = extraCritChance > 0.0
                ? stats.with(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE) + extraCritChance)
                : stats;

        double additiveBonus = CombatXpManager.getCombatDamageBonusPercent(combatLevel)
                + PetCombatHooks.getAdditiveDamageBonus(shooter, target, profile)
                + PlayerBuffManager.getBowDamageBonusPercent(profile);
        double multiplicative = Math.max(0.0, damageScale);
        if (bowDef != null && bowUsable) {
            ItemData data = bowDef.data();
            additiveBonus += Enchant.POWER.getPowerBonusPercent(data.getEnchantLevel(Enchant.POWER));
            additiveBonus += Enchant.SNIPE.getSnipeBonusPercent(data.getEnchantLevel(Enchant.SNIPE), distanceBlocks);
            if (target instanceof Creeper || target instanceof Slime || target instanceof MagmaCube) {
                additiveBonus += Enchant.CUBISM.getCubismBonusPercent(data.getEnchantLevel(Enchant.CUBISM));
            }
            int overloadLvl = data.getEnchantLevel(Enchant.OVERLOAD);
            double excessCrit = effectiveStats.get(Stat.CRIT_CHANCE) - 100.0;
            if (overloadLvl > 0 && excessCrit > 0.0
                    && ThreadLocalRandom.current().nextDouble() * 100.0 < excessCrit) {
                multiplicative *= Enchant.OVERLOAD.getOverloadMegaCritMultiplier(overloadLvl);
            }
        }

        double effectiveDefense = mobState.getDefense();
        if (arrowType == ArrowType.ARMORSHRED) {
            effectiveDefense *= 0.95;
        }

        DamageContext ctx = DamageContext.bow(
                weaponDamage,
                additiveBonus,
                multiplicative,
                true,
                effectiveDefense
        );

        DamageResult result = applyPlayerHitToMob(shooter, target, level, effectiveStats, profile, mobState, ctx);
        if (result == null) {
            return null;
        }
        level.playSound(
                null,
                shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.ARROW_HIT_PLAYER,
                SoundSource.PLAYERS,
                0.5f, 1.2f
        );
        return result;
    }

    private static double computeMeleeEnchantBonusPercent(
            StatBlock stats,
            MobHealthManager.SkyblockMobState mobState,
            LivingEntity target,
            ItemData data
    ) {
        double bonus = 0.0;
        bonus += Enchant.SHARPNESS.getSharpnessBonusPercent(data.getEnchantLevel(Enchant.SHARPNESS));
        if (target.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) {
            bonus += Enchant.SMITE.getSmiteBonusPercent(data.getEnchantLevel(Enchant.SMITE));
        }
        if (target instanceof EnderMan) {
            bonus += Enchant.ENDER_SLAYER.getEnderSlayerBonusPercent(data.getEnchantLevel(Enchant.ENDER_SLAYER));
        }
        if (target instanceof Blaze) {
            bonus += Enchant.SMOLDERING.getSmolderingBonusPercent(data.getEnchantLevel(Enchant.SMOLDERING));
        }
        bonus += Enchant.GIANT_KILLER.getGiantKillerBonusPercent(
                data.getEnchantLevel(Enchant.GIANT_KILLER),
                stats.get(Stat.HEALTH),
                mobState.getCurrentHealth()
        );
        bonus += Enchant.PROSECUTE.getProsecuteBonusPercent(
                data.getEnchantLevel(Enchant.PROSECUTE),
                mobState.getCurrentHealth(),
                mobState.getMaxHealth()
        );
        bonus += Enchant.EXECUTE.getExecuteBonusPercent(
                data.getEnchantLevel(Enchant.EXECUTE),
                mobState.getCurrentHealth(),
                mobState.getMaxHealth()
        );
        return bonus;
    }

    public static DamageResult applyPlayerHitToMob(
            ServerPlayer attacker,
            LivingEntity target,
            ServerLevel level,
            StatBlock stats,
            SkyblockProfile profile,
            MobHealthManager.SkyblockMobState mobState,
            DamageContext ctx
    ) {
        if (isTargetDead(target)) {
            return null;
        }

        SlayerBossController.HitInterceptResult intercept =
                SlayerQuestManager.interceptBossHit(attacker, target, level, stats, profile, ctx);
        if (intercept.consumed()) {
            return null;
        }
        StatBlock effectiveStats = intercept.effectiveStats();
        DamageContext effectiveCtx = intercept.effectiveContext();

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        DamageResult result = evaluate(effectiveStats, effectiveCtx, rng::nextDouble, rng::nextDouble);

        DamageNumbers.spawn(target, result);
        broadcastHurtAnimation(level, target);

        if (profile.isVerboseCombat()) {
            attacker.sendSystemMessage(Component.literal(result.breakdown()).withStyle(ChatFormatting.DARK_GRAY));
        }

        boolean killed = MobHealthManager.applyDamage(target, result.finalDamage());
        if (effectiveCtx.type() == DamageType.MELEE) {
            level.playSound(
                    null,
                    target.getX(), target.getY(), target.getZ(),
                    result.critical() ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS,
                    0.85f, 1.0f
            );
            if (result.critical()) {
                level.sendParticles(
                        ParticleTypes.CRIT,
                        target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        8, 0.25, 0.25, 0.25, 0.15
                );
            }
        }
        if (killed) {
            Vec3 deathOrigin = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
            target.setLastHurtByPlayer(attacker, 100);
            DropDelivery.withMobDeathDropContext(
                    attacker,
                    target,
                    mobState.shouldSuppressVanillaDrops(),
                    () -> withMixinBypass(() -> MobHealthManager.finishKill(target, level))
            );
            if (mobState.getMobType() != null) {
                double magicFind = effectiveStats.get(Stat.MAGIC_FIND);
                double collectionDropMult = PetCombatHooks.getCollectionDropMultiplier(profile);
                List<SkyblockMobType.RolledMobDrop> rolledDrops =
                        mobState.getMobType().rollDrops(magicFind, rng::nextDouble);
                for (SkyblockMobType.RolledMobDrop rolled : rolledDrops) {
                    SkyblockItem dropItem = ItemRegistry.get(rolled.drop().skyblockItemId());
                    if (dropItem == null) {
                        continue;
                    }
                    int amount = rolled.amount();
                    if (collectionDropMult > 1.0 && !rolled.drop().announceRare()) {
                        double bonusChance = collectionDropMult - 1.0;
                        if (rng.nextDouble() < bonusChance) {
                            amount += 1;
                        }
                    }
                    DropDelivery.deliverMobDrop(level, deathOrigin, attacker, dropItem, amount, true);
                    if (rolled.drop().announceRare()) {
                        String mfStr = String.format(Locale.ROOT, "(+%.0f%% %s Magic Find)",
                                magicFind, SkyblockIcons.MAGIC_FIND);
                        attacker.sendSystemMessage(MenuIcons.line(
                                MenuIcons.bold("RARE DROP! ", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text(dropItem.getDisplayName() + " ", dropItem.getBaseRarity().getColor()),
                                MenuIcons.text(mfStr, ChatFormatting.AQUA)
                        ));
                    }
                }
            }
            double extraPetWisdom = PetCombatHooks.getBonusCombatWisdomForMob(profile, target);
            double gainedXp = CombatXpManager.awardCombatXp(attacker, mobState.getCombatXp(), extraPetWisdom);
            PetCombatHooks.onMobKilled(attacker, target, profile);
            SlayerQuestManager.onMobKilled(attacker, target, mobState, gainedXp);
            SlayerSimLogger.verbose(SlayerSimLogger.Category.COMBAT,
                    attacker.getName().getString() + " defeated " + mobState.getDisplayName()
                            + " for " + String.format(Locale.ROOT, "%.0f", result.finalDamage()) + " damage");
            return result;
        }
        SlayerQuestManager.onBossDamaged(attacker, target, result.finalDamage(), mobState);
        provokeMobOnHit(attacker, target);
        if (effectiveCtx.type() == DamageType.MELEE) {
            applyClassicMeleeKnockback(attacker, target);
        }

        if (result.ferocityExtraHits() > 0) {
            queueFerocityHits(attacker, target, level, effectiveCtx, result.ferocityExtraHits(), level.getServer().getTickCount());
        }
        return result;
    }

    public static void queueFerocityHits(
            ServerPlayer attacker,
            LivingEntity target,
            ServerLevel level,
            DamageContext ctx,
            int extraHits,
            long baseTick
    ) {
        if (extraHits <= 0) {
            return;
        }
        DamageContext feroCtx = new DamageContext(
                DamageType.FEROCITY,
                ctx.baseDamage(),
                0.0,
                ctx.additiveBonusPercent(),
                ctx.multiplicativeMultiplier(),
                ctx.canCrit(),
                false,
                ctx.targetDefense(),
                ctx.targetTrueDefense()
        );
        for (int i = 1; i <= extraHits; i++) {
            FEROCITY_QUEUE.add(new QueuedFerocityHit(
                    attacker.getUUID(),
                    target.getUUID(),
                    level,
                    feroCtx,
                    baseTick + i * 5L
            ));
        }
    }

    /**
     * Handles incoming damage targeting a player, mitigating with Defense or True Defense,
     * applying SkyBlock Fall Damage, and enforcing 10-tick hurt invulnerability frames.
     */
    public static boolean handleIncomingPlayerDamage(
            ServerPlayer target,
            DamageSource source,
            float vanillaAmount,
            boolean isTrueDamage
    ) {
        if (!(target.level() instanceof ServerLevel level)) {
            return false;
        }
        long now = level.getServer().getTickCount();
        StatBlock stats = StatPipeline.getStats(target);
        SkyblockProfile profile = ProfileManager.getProfile(target);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(target, stats);

        if (source.is(DamageTypeTags.IS_FIRE)
                && (target.hasEffect(MobEffects.FIRE_RESISTANCE)
                        || PlayerBuffManager.hasActiveEffect(profile, SkyblockPotionEffect.FIRE_RESISTANCE))) {
            if (target.isOnFire()) {
                target.clearFire();
            }
            return false;
        }
        if (source.is(DamageTypes.DROWN)
                && PlayerBuffManager.hasActiveEffect(profile, SkyblockPotionEffect.WATER_BREATHING)) {
            return false;
        }

        if (!source.is(DamageTypeTags.BYPASSES_COOLDOWN)
                && (vitals.isInvulnerable(now) || vitals.isDamageInvulnerable(now) || target.invulnerableTime > 10)) {
            return false;
        }

        if (source.is(DamageTypeTags.IS_FALL)) {
            int ffLevel = getBootsFeatherFallingLevel(target, level);
            double excessBlocks = Math.max(0.0, vanillaAmount - ffLevel);
            if (excessBlocks <= 0.0) {
                return false;
            }
            double fallDamage = calculateFallDamageFromExcess(excessBlocks, stats.get(Stat.HEALTH), ffLevel);
            if (fallDamage <= 0.0) {
                return false;
            }
            double absBefore = vitals.getAbsorption();
            double hpBefore = vitals.getCurrentHealth();
            boolean lethal = vitals.applyDamage(fallDamage);
            double absorbed = Math.max(0.0, absBefore - vitals.getAbsorption());

            vitals.grantDamageInvulnerability(now, PlayerVitals.HURT_INVULNERABILITY_TICKS);
            target.invulnerableTime = 20;
            PlayerVitals.syncVisualHealth(target, vitals, stats);

            if (profile.isVerboseCombat() || SlayerSimLogger.isEnabled(SlayerSimLogger.Category.COMBAT, true)) {
                String breakdown = formatIncomingDamageBreakdown(
                        "Fall",
                        true,
                        fallDamage,
                        0.0,
                        0.0,
                        fallDamage,
                        absorbed,
                        hpBefore,
                        vitals.getCurrentHealth(),
                        Math.max(1.0, stats.get(Stat.HEALTH)),
                        lethal
                );
                if (profile.isVerboseCombat()) {
                    target.sendSystemMessage(Component.literal(breakdown).withStyle(ChatFormatting.DARK_GRAY));
                }
                SlayerSimLogger.verbose(SlayerSimLogger.Category.COMBAT,
                        target.getName().getString() + " " + breakdown);
            }

            level.broadcastDamageEvent(target, source);
            broadcastHurtAnimation(level, target);

            if (lethal && !PetCombatHooks.tryTriggerPhoenixRekindle(target, profile, stats, vitals, now)) {
                PlayerDeathHandler.handleDeath(target, null);
            }
            return true;
        }

        double rawDamage = Math.max(0.0, vanillaAmount * 5.0);
        Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        if (attacker instanceof LivingEntity livingAttacker) {
            MobHealthManager.SkyblockMobState mobState = MobHealthManager.getState(livingAttacker.getUUID());
            if (mobState != null) {
                rawDamage = mobState.getAttackDamage();
            }
        }
        boolean applied = handleMobAttackPlayer(attacker, target, level, rawDamage, isTrueDamage, source);
        if (applied) {
            vitals.grantDamageInvulnerability(now, PlayerVitals.HURT_INVULNERABILITY_TICKS);
            target.invulnerableTime = 20;
            PlayerVitals.syncVisualHealth(target, vitals, stats);
        }
        return applied;
    }

    private static int getBootsFeatherFallingLevel(ServerPlayer player, ServerLevel level) {
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (boots.isEmpty()) {
            return 0;
        }
        int sbLevel = 0;
        ItemDef def = ItemRegistry.resolve(boots);
        if (def != null) {
            sbLevel = def.data().getEnchantLevel(Enchant.FEATHER_FALLING);
        }
        int vanillaLevel = 0;
        var enchHolder = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.FEATHER_FALLING);
        if (enchHolder.isPresent()) {
            vanillaLevel = EnchantmentHelper.getItemEnchantmentLevel(enchHolder.get(), boots);
        }
        return Math.max(sbLevel, vanillaLevel);
    }

    public static boolean handleMobAttackPlayer(
            Entity attacker,
            ServerPlayer target,
            ServerLevel level,
            double rawDamage,
            boolean isTrueDamage
    ) {
        return handleMobAttackPlayer(attacker, target, level, rawDamage, isTrueDamage, null);
    }

    private static boolean handleMobAttackPlayer(
            Entity attacker,
            ServerPlayer target,
            ServerLevel level,
            double rawDamage,
            boolean isTrueDamage,
            DamageSource damageSource
    ) {
        long now = level.getServer().getTickCount();
        if (PlayerVitals.isInvulnerable(target, now)) {
            return false;
        }
        StatBlock stats = StatPipeline.getStats(target);
        SkyblockProfile targetProfile = ProfileManager.getProfile(target);
        if (attacker != null && !isTrueDamage) {
            double dodgeChance = PlayerBuffManager.computeDodgeChance(targetProfile);
            if (dodgeChance > 0.0 && ThreadLocalRandom.current().nextDouble() < dodgeChance) {
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35f, 1.6f);
                return false;
            }
        }
        double clampedRaw = Math.max(0.0, rawDamage)
                * PetCombatHooks.getIncomingDamageMultiplier(target, attacker, targetProfile);
        double defenseStat = isTrueDamage ? stats.get(Stat.TRUE_DEFENSE) : stats.get(Stat.DEFENSE);
        double reduction = computeDefenseReduction(defenseStat);
        double mitigated = isTrueDamage
                ? mitigateByTrueDefense(clampedRaw, defenseStat)
                : mitigateByDefense(clampedRaw, defenseStat);

        PlayerVitals.State vitals = PlayerVitals.getOrCreate(target, stats);
        double absBefore = vitals.getAbsorption();
        double hpBefore = vitals.getCurrentHealth();
        boolean lethal = vitals.applyDamage(mitigated);
        double absorbed = Math.max(0.0, absBefore - vitals.getAbsorption());
        double hpAfter = vitals.getCurrentHealth();
        double maxHp = Math.max(1.0, stats.get(Stat.HEALTH));

        if (attacker != null || damageSource != null) {
            SkyblockProfile profile = ProfileManager.getProfile(target);
            if (profile.isVerboseCombat() || SlayerSimLogger.isEnabled(SlayerSimLogger.Category.COMBAT, true)) {
                String attackerName = attacker != null
                        ? PlayerDeathHandler.resolveKillerName(attacker)
                        : damageSource.getMsgId();
                String breakdown = formatIncomingDamageBreakdown(
                        attackerName,
                        isTrueDamage,
                        clampedRaw,
                        defenseStat,
                        reduction,
                        mitigated,
                        absorbed,
                        hpBefore,
                        hpAfter,
                        maxHp,
                        lethal
                );
                if (profile.isVerboseCombat()) {
                    target.sendSystemMessage(Component.literal(breakdown).withStyle(ChatFormatting.DARK_GRAY));
                }
                SlayerSimLogger.verbose(SlayerSimLogger.Category.COMBAT,
                        target.getName().getString() + " " + breakdown);
            }
        }

        if (damageSource != null) {
            level.broadcastDamageEvent(target, damageSource);
        } else {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        broadcastHurtAnimation(level, target);

        if (lethal) {
            if (!PetCombatHooks.tryTriggerPhoenixRekindle(target, targetProfile, stats, vitals, now)) {
                PlayerDeathHandler.handleDeath(target, attacker);
            }
        }
        return true;
    }

    public static void tickFerocityQueue(MinecraftServer server) {
        if (FEROCITY_QUEUE.isEmpty()) {
            return;
        }
        long now = server.getTickCount();
        Iterator<QueuedFerocityHit> it = FEROCITY_QUEUE.iterator();
        while (it.hasNext()) {
            QueuedFerocityHit hit = it.next();
            if (now < hit.executeAtTick()) {
                continue;
            }
            it.remove();

            ServerPlayer attacker = server.getPlayerList().getPlayer(hit.attackerId());
            Entity targetEntity = hit.level().getEntity(hit.targetId());
            if (attacker == null || !(targetEntity instanceof LivingEntity target) || isTargetDead(target)) {
                continue;
            }
            MobHealthManager.SkyblockMobState mobState = MobHealthManager.getState(target.getUUID());
            if (mobState == null || mobState.getCurrentHealth() <= 0.0) {
                continue;
            }

            StatBlock stats = StatPipeline.getStats(attacker);
            SkyblockProfile profile = ProfileManager.getProfile(attacker);
            hit.level().sendParticles(
                    ParticleTypes.SWEEP_ATTACK,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    1, 0.2, 0.2, 0.2, 0.0
            );
            hit.level().playSound(
                    null,
                    target.getX(), target.getY(), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT,
                    SoundSource.PLAYERS,
                    0.7f, 1.35f
            );
            applyPlayerHitToMob(attacker, target, hit.level(), stats, profile, mobState, hit.context());
        }
    }

    public static void clearFerocityQueue() {
        FEROCITY_QUEUE.clear();
    }

    private static void provokeMobOnHit(ServerPlayer attacker, LivingEntity target) {
        if (attacker == null || target == null || attacker.isCreative() || attacker.isSpectator() || !target.isAlive()) {
            return;
        }
        target.setLastHurtByMob(attacker);
        target.setLastHurtByPlayer(attacker, 100);
        if (target instanceof Mob mob) {
            if (mob instanceof NeutralMob neutralMob) {
                neutralMob.setPersistentAngerTarget(EntityReference.of(attacker));
                neutralMob.startPersistentAngerTimer();
            }
            if (mob.getTarget() == null || mob instanceof EnderMan) {
                mob.setTarget(attacker);
            }
        }
    }

    private static void applyClassicMeleeKnockback(ServerPlayer attacker, LivingEntity target) {
        double dx = target.getX() - attacker.getX();
        double dz = target.getZ() - attacker.getZ();
        if (Math.hypot(dx, dz) < 1e-6) {
            Vec3 look = attacker.getLookAngle();
            dx = look.x;
            dz = look.z;
        }
        double kbResist = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 current = target.getDeltaMovement();
        double[] next = computeClassicKnockbackVelocity(
                current.x, current.y, current.z,
                dx, dz,
                attacker.isSprinting(),
                0,
                kbResist,
                target.onGround()
        );
        target.setDeltaMovement(next[0], next[1], next[2]);
        target.hurtMarked = true;
        target.needsSync = true;
    }

    private static void broadcastHurtAnimation(ServerLevel level, LivingEntity entity) {
        ClientboundHurtAnimationPacket packet = new ClientboundHurtAnimationPacket(entity);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(entity) <= 4096.0) {
                viewer.connection.send(packet);
            }
        }
    }
}
