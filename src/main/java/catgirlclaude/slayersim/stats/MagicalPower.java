package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Hypixel SkyBlock Magical Power (MP), Accessory deduplication, Thaumaturgy Stats Multiplier,
 * and Tuning Point calculations.
 */
public final class MagicalPower {

    /**
     * Represents an accessory in the bag with its upgrade family key and effective rarity
     * (after Recombobulator 3000). Only the highest rarity per family grants Magical Power.
     */
    public record AccessoryEntry(String familyKey, Rarity effectiveRarity) {
    }

    private MagicalPower() {
    }

    /**
     * Magical Power granted by a single unique accessory of the given effective rarity.
     */
    public static int mpForRarity(Rarity rarity) {
        if (rarity == null) {
            return 0;
        }
        return switch (rarity) {
            case COMMON, SPECIAL -> 3;
            case UNCOMMON, VERY_SPECIAL -> 5;
            case RARE -> 8;
            case EPIC -> 12;
            case LEGENDARY -> 16;
            case MYTHIC, DIVINE -> 22;
        };
    }

    /**
     * Sums Magical Power across accessories, deduplicating by upgrade family so only the
     * highest-rarity accessory in each upgrade line counts.
     */
    public static int computeAccessoryBagMp(Collection<AccessoryEntry> accessories) {
        if (accessories == null || accessories.isEmpty()) {
            return 0;
        }
        Map<String, Rarity> bestByFamily = new HashMap<>();
        for (AccessoryEntry entry : accessories) {
            if (entry == null || entry.familyKey() == null || entry.effectiveRarity() == null) {
                continue;
            }
            bestByFamily.merge(entry.familyKey(), entry.effectiveRarity(),
                    (a, b) -> mpForRarity(b) > mpForRarity(a) ? b : a);
        }
        int total = 0;
        for (Rarity rarity : bestByFamily.values()) {
            total += mpForRarity(rarity);
        }
        return total;
    }

    /**
     * Hypixel SkyBlock Thaumaturgy logarithmic Stats Multiplier formula:
     * {@code 29.97 * (ln(0.0019 * MP + 1))^1.2}.
     */
    public static double computeStatsMultiplier(int magicalPower) {
        if (magicalPower <= 0) {
            return 0.0;
        }
        double inner = Math.log(0.0019 * magicalPower + 1.0);
        return 29.97 * Math.pow(inner, 1.2);
    }

    /**
     * Per-stat scaling coefficient applied to Power Stone base power weights.
     */
    public static double statMultiplierFor(Stat stat) {
        return switch (stat) {
            case HEALTH -> 1.4;
            case DEFENSE, STRENGTH, CRIT_DAMAGE -> 1.0;
            case SPEED -> 0.5;
            case INTELLIGENCE -> 1.5;
            case CRIT_CHANCE -> 0.4;
            case BONUS_ATTACK_SPEED -> 0.3;
            case TRUE_DEFENSE -> 0.27;
            default -> 1.0;
        };
    }

    public static int getMaxTuningPoints(int magicalPower) {
        return Math.max(0, magicalPower) / 10;
    }

    /**
     * Computes stats granted by allocated Tuning Points, safely clamping total spent points
     * to {@code maxTuningPoints}.
     */
    public static StatBlock computeTuningStats(Map<String, Integer> allocated, int maxTuningPoints) {
        if (allocated == null || allocated.isEmpty() || maxTuningPoints <= 0) {
            return StatBlock.empty();
        }
        StatBlock.Builder builder = StatBlock.builder();
        int remaining = maxTuningPoints;
        for (TuningStat tuningStat : TuningStat.values()) {
            if (remaining <= 0) {
                break;
            }
            int requested = Math.max(0, allocated.getOrDefault(tuningStat.getId(), 0));
            int applied = Math.min(requested, remaining);
            if (applied > 0) {
                builder.add(tuningStat.getStat(), applied * tuningStat.getPerPoint());
                remaining -= applied;
            }
        }
        return builder.build();
    }

    /**
     * Resolves a player's effective Magical Power (sandbox override if configured, otherwise
     * computed from stored accessories).
     */
    public static int computeEffectiveMp(AccessoryBag bag) {
        if (bag == null) {
            return 0;
        }
        if (bag.getSandboxMagicalPowerOverride().isPresent()) {
            return Math.max(0, bag.getSandboxMagicalPowerOverride().get());
        }
        return 0;
    }

    /**
     * Computes the full Thaumaturgy contribution (Power Stone + Unique Bonus + Tuning Points).
     */
    public static StatBlock computeTotalThaumaturgyStats(AccessoryBag bag) {
        return computeTotalThaumaturgyStats(bag, null);
    }

    /**
     * Computes the full Thaumaturgy contribution (Power Stone + Unique Bonus + Tuning Points),
     * gating the selected {@link PowerStone} behind its Combat Skill requirement when {@code profile != null}.
     */
    public static StatBlock computeTotalThaumaturgyStats(AccessoryBag bag, SkyblockProfile profile) {
        if (bag == null) {
            return StatBlock.empty();
        }
        int mp = computeEffectiveMp(bag);
        PowerStone stone = PowerStone.fromId(bag.getSelectedPowerStone());
        StatBlock powerStats = (profile == null || stone.meetsRequirement(profile))
                ? stone.computeStats(mp)
                : StatBlock.empty();
        StatBlock tuningStats = computeTuningStats(bag.getTuningPoints(), getMaxTuningPoints(mp));
        return powerStats.add(tuningStats);
    }

    /**
     * Contributes Thaumaturgy stats split into Power Stone ({@link StatModifierCategory#THAUMATURGIST_POWER})
     * and individual Tuning stats ({@link StatModifierCategory#TUNING_POINTS}).
     */
    public static void contributeThaumaturgyToPipeline(
            AccessoryBag bag,
            SkyblockProfile profile,
            StatPipeline.Accumulator acc
    ) {
        if (bag == null || acc == null) {
            return;
        }
        int mp = computeEffectiveMp(bag);
        PowerStone stone = PowerStone.fromId(bag.getSelectedPowerStone());
        if (profile == null || stone.meetsRequirement(profile)) {
            StatBlock powerStats = stone.computeStats(mp);
            acc.addBlock(powerStats, "Power: " + stone.getDisplayName(), StatModifierCategory.THAUMATURGIST_POWER);
        }
        int maxPoints = getMaxTuningPoints(mp);
        Map<String, Integer> allocated = bag.getTuningPoints();
        if (allocated == null || allocated.isEmpty() || maxPoints <= 0) {
            return;
        }
        int remaining = maxPoints;
        for (TuningStat tuningStat : TuningStat.values()) {
            if (remaining <= 0) {
                break;
            }
            int requested = Math.max(0, allocated.getOrDefault(tuningStat.getId(), 0));
            int applied = Math.min(requested, remaining);
            if (applied > 0) {
                acc.addFlat(
                        tuningStat.getStat(),
                        applied * tuningStat.getPerPoint(),
                        tuningStat.getStat().getDisplayName() + " Tuning",
                        StatModifierCategory.TUNING_POINTS
                );
                remaining -= applied;
            }
        }
    }
}
