package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageEngineTest {

    @Test
    void meleeFormulaMatchesModernSkyblockWithoutLegacyStrengthFifth() {
        // (5 + 200) * (1 + 300/100) * (1 + 250/100) * (1 + 100/100) * 1.5
        // = 205 * 4.0 * 3.5 * 2.0 * 1.5 = 8610.0
        double dmg = DamageEngine.calculateMeleeOrBowDamage(200.0, 300.0, 250.0, true, 100.0, 1.5);
        assertEquals(8610.0, dmg, 1e-6);

        // Non-crit drops Crit Damage factor
        double nonCrit = DamageEngine.calculateMeleeOrBowDamage(200.0, 300.0, 250.0, false, 100.0, 1.5);
        assertEquals(2460.0, nonCrit, 1e-6);
    }

    @Test
    void abilityDamageScalesWithIntelligenceAndAbilityDamageStat() {
        // 10000 * (1 + (2000/100)*0.3) * (1 + 50/100) * (1 + 100/100) * 1.0
        // = 10000 * 7.0 * 1.5 * 2.0 = 210,000.0
        double dmg = DamageEngine.calculateAbilityDamage(10_000.0, 2_000.0, 0.3, 50.0, 100.0, 1.0);
        assertEquals(210_000.0, dmg, 1e-6);
    }

    @Test
    void defenseAndTrueDefenseMitigationCurvesMatchWiki() {
        assertEquals(0.5, DamageEngine.computeDefenseReduction(100.0), 1e-6);
        assertEquals(500.0, DamageEngine.mitigateByDefense(1000.0, 100.0), 1e-6);
        assertEquals(200.0, DamageEngine.mitigateByDefense(1000.0, 400.0), 1e-6);

        // True damage ignores normal Defense and only uses True Defense
        StatBlock dummyAttacker = StatBlock.basePlayerStats();
        DamageContext trueCtx = new DamageContext(
                DamageType.TRUE_DAMAGE, 1000.0, 0.0, 0.0, 1.0, false, false, 9999.0, 100.0
        );
        DamageResult res = DamageEngine.evaluate(dummyAttacker, trueCtx, () -> 0.0, () -> 0.0);
        assertFalse(res.critical());
        assertEquals(500.0, res.finalDamage(), 1e-6);
    }

    @Test
    void ferocityRollsGuaranteedAndRemainderWithCap500() {
        assertEquals(0, DamageEngine.rollFerocityExtraHits(0.0, () -> 0.0));
        assertEquals(1, DamageEngine.rollFerocityExtraHits(50.0, () -> 0.1));
        assertEquals(0, DamageEngine.rollFerocityExtraHits(50.0, () -> 0.9));
        assertEquals(2, DamageEngine.rollFerocityExtraHits(260.0, () -> 0.7));
        assertEquals(3, DamageEngine.rollFerocityExtraHits(260.0, () -> 0.5));
        assertEquals(5, DamageEngine.rollFerocityExtraHits(999.0, () -> 0.0));
    }

    @Test
    void bonusAttackSpeedProducesAccurateInvulnerabilityTicks() {
        assertEquals(11, DamageEngine.computeInvulnerabilityTicks(-5.0));
        assertEquals(10, DamageEngine.computeInvulnerabilityTicks(0.0));
        assertEquals(10, DamageEngine.computeInvulnerabilityTicks(5.0));
        assertEquals(9, DamageEngine.computeInvulnerabilityTicks(17.0));
        assertEquals(8, DamageEngine.computeInvulnerabilityTicks(33.0));
        assertEquals(7, DamageEngine.computeInvulnerabilityTicks(53.0));
        assertEquals(6, DamageEngine.computeInvulnerabilityTicks(81.0));
        assertEquals(5, DamageEngine.computeInvulnerabilityTicks(82.0));
        assertEquals(5, DamageEngine.computeInvulnerabilityTicks(100.0));
    }

    @Test
    void evaluateCombinesCritFerocityAndDefenseMitigation() {
        StatBlock attacker = StatBlock.builder()
                .set(Stat.STRENGTH, 100.0)
                .set(Stat.CRIT_CHANCE, 100.0)
                .set(Stat.CRIT_DAMAGE, 100.0)
                .set(Stat.FEROCITY, 100.0)
                .build();
        DamageContext ctx = DamageContext.melee(95.0, 0.0, 1.0, 100.0);
        // raw = (5 + 95) * 2 * 2 = 400, mitigated by 100 def = 200
        DamageResult res = DamageEngine.evaluate(attacker, ctx, () -> 0.5, () -> 0.5);
        assertTrue(res.critical());
        assertEquals(400.0, res.rawDamage(), 1e-6);
        assertEquals(200.0, res.finalDamage(), 1e-6);
        assertEquals(1, res.ferocityExtraHits());
    }

    @Test
    void classicKnockbackSupportsSprintAndKnockbackResistance() {
        // Base ground hit along +X
        double[] base = DamageEngine.computeClassicKnockbackVelocity(
                0.0, 0.0, 0.0, 3.0, 0.0, false, 0, 0.0, true
        );
        assertEquals(0.26, base[0], 1e-6);
        assertEquals(0.28, base[1], 1e-6);
        assertEquals(0.0, base[2], 1e-6);

        // Sprint increases horizontal knockback; airborne reduces vertical lift
        double[] sprintAir = DamageEngine.computeClassicKnockbackVelocity(
                0.0, 0.0, 0.0, 0.0, 5.0, true, 0, 0.0, false
        );
        assertEquals(0.0, sprintAir[0], 1e-6);
        assertEquals(0.16, sprintAir[1], 1e-6);
        assertEquals(0.42, sprintAir[2], 1e-6);

        // Consecutive-hit velocity retention (0.40) and vertical cap (0.34)
        double[] combo = DamageEngine.computeClassicKnockbackVelocity(
                0.50, 0.40, 0.0, 1.0, 0.0, false, 0, 0.0, true
        );
        assertEquals(0.46, combo[0], 1e-6);
        assertEquals(0.34, combo[1], 1e-6);
        assertEquals(0.0, combo[2], 1e-6);

        // Knockback enchant (+0.18 per level) and partial resistance (0.5)
        double[] enchantedHalfResist = DamageEngine.computeClassicKnockbackVelocity(
                0.0, 0.0, 0.0, 1.0, 0.0, false, 1, 0.5, true
        );
        assertEquals(0.22, enchantedHalfResist[0], 1e-6);
        assertEquals(0.14, enchantedHalfResist[1], 1e-6);
        assertEquals(0.0, enchantedHalfResist[2], 1e-6);

        // Full knockback resistance preserves existing velocity
        double[] immune = DamageEngine.computeClassicKnockbackVelocity(
                0.1, -0.2, 0.3, 1.0, 1.0, true, 2, 1.0, true
        );
        assertArrayEquals(new double[]{0.1, -0.2, 0.3}, immune, 1e-6);

        // 1.8 attack speed constant eliminates 1.9+ swing cooldown
        assertTrue(PlayerVitals.COMBAT_1_8_ATTACK_SPEED >= 1024.0);
    }

    @Test
    void deadTargetChecksRejectDeadDyingAndZeroHpMobs() {
        assertTrue(DamageEngine.isTargetDead(null));
        assertTrue(DamageEngine.isDeadTargetState(true, true, false, 0.0));
        assertTrue(DamageEngine.isDeadTargetState(false, false, false, 0.0));
        assertTrue(DamageEngine.isDeadTargetState(false, true, true, 0.0));
        assertTrue(DamageEngine.isDeadTargetState(false, true, true, -5.0));

        assertFalse(DamageEngine.isDeadTargetState(false, true, false, 0.0));
        assertFalse(DamageEngine.isDeadTargetState(false, true, true, 1.0));
    }

    @Test
    void playerCombatMixinTargetMethodsExistInMinecraft() throws NoSuchMethodException {
        Method canCriticalAttack = Player.class.getDeclaredMethod("canCriticalAttack", Entity.class);
        assertEquals(boolean.class, canCriticalAttack.getReturnType());

        Method isSweepAttack = Player.class.getDeclaredMethod(
                "isSweepAttack", boolean.class, boolean.class, boolean.class
        );
        assertEquals(boolean.class, isSweepAttack.getReturnType());

        Method cannotAttack = Player.class.getDeclaredMethod("cannotAttack", Entity.class);
        assertEquals(boolean.class, cannotAttack.getReturnType());

        Method causeExtraKnockback = Player.class.getDeclaredMethod(
                "causeExtraKnockback",
                Entity.class, float.class, Vec3.class, DamageSource.class, float.class, boolean.class
        );
        assertEquals(void.class, causeExtraKnockback.getReturnType());
    }

    @Test
    void incomingDamageBreakdownFormatsNormalDefenseMitigation() {
        StatBlock defenderStats = StatBlock.builder()
                .set(Stat.HEALTH, 1200.0)
                .set(Stat.DEFENSE, 400.0)
                .build();
        PlayerVitals.State vitals = PlayerVitals.State.full(defenderStats);

        double raw = 1250.0;
        double defense = defenderStats.get(Stat.DEFENSE);
        double dr = DamageEngine.computeDefenseReduction(defense);
        double finalDmg = DamageEngine.mitigateByDefense(raw, defense);
        double hpBefore = vitals.getCurrentHealth();
        boolean lethal = vitals.applyDamage(finalDmg);

        String breakdown = DamageEngine.formatIncomingDamageBreakdown(
                "Zealot",
                false,
                raw,
                defense,
                dr,
                finalDmg,
                0.0,
                hpBefore,
                vitals.getCurrentHealth(),
                defenderStats.get(Stat.HEALTH),
                lethal
        );

        assertFalse(lethal);
        assertEquals(
                "[INCOMING:NORMAL] Zealot: raw=1250.0 def=400 dr=80.0% -> final=250.0 (hp=1200.0->950.0/1200.0)",
                breakdown
        );
    }

    @Test
    void incomingDamageBreakdownFormatsTrueDamageWithAbsorption() {
        StatBlock defenderStats = StatBlock.builder()
                .set(Stat.HEALTH, 1200.0)
                .set(Stat.TRUE_DEFENSE, 100.0)
                .build();
        PlayerVitals.State vitals = PlayerVitals.State.full(defenderStats);
        vitals.setAbsorption(200.0);

        double raw = 1000.0;
        double trueDef = defenderStats.get(Stat.TRUE_DEFENSE);
        double dr = DamageEngine.computeDefenseReduction(trueDef);
        double finalDmg = DamageEngine.mitigateByTrueDefense(raw, trueDef);
        double absBefore = vitals.getAbsorption();
        double hpBefore = vitals.getCurrentHealth();
        boolean lethal = vitals.applyDamage(finalDmg);
        double absorbed = absBefore - vitals.getAbsorption();

        String breakdown = DamageEngine.formatIncomingDamageBreakdown(
                "Inferno Demonlord",
                true,
                raw,
                trueDef,
                dr,
                finalDmg,
                absorbed,
                hpBefore,
                vitals.getCurrentHealth(),
                defenderStats.get(Stat.HEALTH),
                lethal
        );

        assertFalse(lethal);
        assertEquals(
                "[INCOMING:TRUE_DAMAGE] Inferno Demonlord: raw=1000.0 tdef=100 dr=50.0% -> final=500.0 (abs=-200.0, hp=1200.0->900.0/1200.0)",
                breakdown
        );
    }

    @Test
    void incomingDamageBreakdownFormatsLethalAndClampsInvalidInputs() {
        String lethalBreakdown = DamageEngine.formatIncomingDamageBreakdown(
                "Zealot",
                false,
                5000.0,
                100.0,
                0.5,
                2500.0,
                0.0,
                950.0,
                0.0,
                1200.0,
                true
        );
        assertEquals(
                "[INCOMING:NORMAL] Zealot: raw=5000.0 def=100 dr=50.0% -> final=2500.0 (hp=950.0->0.0/1200.0, lethal)",
                lethalBreakdown
        );

        String fallbackBreakdown = DamageEngine.formatIncomingDamageBreakdown(
                "   ",
                false,
                -10.0,
                -5.0,
                -1.0,
                -2.0,
                -3.0,
                -1.0,
                -4.0,
                0.0,
                false
        );
        assertEquals(
                "[INCOMING:NORMAL] Unknown: raw=0.0 def=0 dr=0.0% -> final=0.0 (hp=0.0->0.0/1.0)",
                fallbackBreakdown
        );
    }

    @Test
    void fallDamageScalesWithMaxHealthAndFeatherFalling() {
        // <= 3 blocks deals 0 damage
        assertEquals(0.0, DamageEngine.calculateFallDamage(3.0, 2_000.0, 0), 1e-6);

        // 4 blocks -> 1 excess block -> 5% of Max Health (100 out of 2,000)
        assertEquals(100.0, DamageEngine.calculateFallDamage(4.0, 2_000.0, 0), 1e-6);

        // 23 blocks -> 20 excess blocks -> 100% of Max Health
        assertEquals(2_000.0, DamageEngine.calculateFallDamage(23.0, 2_000.0, 0), 1e-6);

        // Feather Falling V adds +5 safe blocks (safe up to 8) and reduces damage by 25%
        assertEquals(0.0, DamageEngine.calculateFallDamage(8.0, 2_000.0, 5), 1e-6);
        // Falling 18 blocks with FF5 -> 10 excess * 5% * 2000 * 0.75 = 750
        assertEquals(750.0, DamageEngine.calculateFallDamage(18.0, 2_000.0, 5), 1e-6);

        // Feather Falling X adds +10 safe blocks (safe up to 13) and reduces damage by 50%
        assertEquals(0.0, DamageEngine.calculateFallDamage(13.0, 2_000.0, 10), 1e-6);
        // Falling 23 blocks with FF10 -> 10 excess * 5% * 2000 * 0.50 = 500
        assertEquals(500.0, DamageEngine.calculateFallDamage(23.0, 2_000.0, 10), 1e-6);
    }
}
