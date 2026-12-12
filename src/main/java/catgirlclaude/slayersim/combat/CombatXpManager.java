package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.pets.PetXpManager;
import catgirlclaude.slayersim.stats.SkillLevelUpNotifier;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ActionBarManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * SkyBlock Combat Skill progression (Levels 0–60), XP scaling via Combat Wisdom,
 * and passive stat/damage bonuses.
 */
public final class CombatXpManager {

    public static final int MAX_LEVEL = 60;

    /**
     * XP required per level step (index 0 = Level 0 -> 1, index 59 = Level 59 -> 60).
     */
    private static final double[] LEVEL_XP_DELTAS = {
            50, 125, 200, 300, 500, 750, 1000, 1500, 2000, 3500,
            5000, 7500, 10000, 15000, 20000, 30000, 50000, 75000, 100000, 200000,
            300000, 400000, 500000, 600000, 700000, 800000, 900000, 1000000, 1100000, 1200000,
            1300000, 1400000, 1500000, 1600000, 1700000, 1800000, 1900000, 2000000, 2100000, 2200000,
            2300000, 2400000, 2500000, 2600000, 2750000, 2900000, 3100000, 3400000, 3700000, 4000000,
            4300000, 4600000, 4900000, 5200000, 5500000, 5800000, 6100000, 6400000, 6700000, 7000000
    };

    private static final double[] CUMULATIVE_XP = buildCumulativeTable();

    private CombatXpManager() {
    }

    private static double[] buildCumulativeTable() {
        double[] table = new double[MAX_LEVEL + 1];
        double total = 0.0;
        for (int i = 0; i < MAX_LEVEL; i++) {
            total += LEVEL_XP_DELTAS[i];
            table[i + 1] = total;
        }
        return table;
    }

    public static int getLevelForXp(double totalXp) {
        double clamped = Math.max(0.0, totalXp);
        int level = 0;
        for (int i = 1; i <= MAX_LEVEL; i++) {
            if (clamped >= CUMULATIVE_XP[i]) {
                level = i;
            } else {
                break;
            }
        }
        return level;
    }

    public static double getXpForLevel(int level) {
        int clamped = Math.clamp(level, 0, MAX_LEVEL);
        return CUMULATIVE_XP[clamped];
    }

    /**
     * Warrior additive damage bonus against mobs: +4% per level (1–50), +1% per level (51–60),
     * up to +210% at Combat 60.
     */
    public static double getCombatDamageBonusPercent(int level) {
        int clamped = Math.clamp(level, 0, MAX_LEVEL);
        if (clamped <= 50) {
            return clamped * 4.0;
        }
        return 200.0 + (clamped - 50);
    }

    /**
     * Passive Crit Chance bonus from Combat Skill: +0.5% per level (up to +30% at Combat 60).
     */
    public static double getCombatCritChanceBonus(int level) {
        return Math.clamp(level, 0, MAX_LEVEL) * 0.5;
    }

    public static double computeScaledXp(double baseXp, double combatWisdom) {
        if (baseXp <= 0.0) {
            return 0.0;
        }
        return baseXp * (1.0 + Math.max(0.0, combatWisdom) / 100.0);
    }

    public static double awardCombatXp(ServerPlayer player, double baseXp) {
        return awardCombatXp(player, baseXp, 0.0);
    }

    public static double awardCombatXp(ServerPlayer player, double baseXp, double extraCombatWisdom) {
        if (player == null || baseXp <= 0.0) {
            return 0.0;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        double wisdom = StatPipeline.getStats(player).get(Stat.COMBAT_WISDOM) + Math.max(0.0, extraCombatWisdom);
        double gained = computeScaledXp(baseXp, wisdom);

        int oldLevel = getLevelForXp(profile.getCombatXp());
        profile.addCombatXp(gained);
        int newLevel = getLevelForXp(profile.getCombatXp());

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.35f, 1.45f
        );
        ActionBarManager.showSkillXpNotice(player, SkillType.COMBAT, gained, profile.getCombatXp());

        if (newLevel > oldLevel) {
            SkillLevelUpNotifier.onSkillLevelUp(player, profile, SkillType.COMBAT, oldLevel, newLevel);
        }
        PetXpManager.awardPetXp(player, SkillType.COMBAT, gained);
        return gained;
    }
}
