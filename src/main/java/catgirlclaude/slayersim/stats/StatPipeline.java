package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.pets.PetStatCalculator;
import catgirlclaude.slayersim.slayer.SlayerRewards;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Single stat aggregation pipeline for players.
 *
 * <p>Computes each stat as:
 * {@code (base + sum(flat)) * (1 + sum(additive%) / 100) * product(multiplicative)},
 * then clamps to the stat's valid bounds and caches the resulting {@link StatBlock}
 * per player for {@link #CACHE_TTL_TICKS} ticks.</p>
 */
public final class StatPipeline {

    public static final long CACHE_TTL_TICKS = 4L;

    private record CachedStats(StatBlock stats, long computedTick) {
    }

    private static final List<StatSource> SOURCES = new CopyOnWriteArrayList<>();
    private static final Map<UUID, CachedStats> CACHE = new ConcurrentHashMap<>();

    static {
        // Built-in skill, Slayer, SkyBlock Level, & Thaumaturgy stat source: all 13 Skills + Slayers + SkyBlock Level + MP/Tunings.
        registerSource((player, profile, acc) -> {
            contributeSkillStats(profile, acc);
            contributeSlayerStats(profile, acc);
            contributeSkyblockLevelStats(profile, acc);
            StatBlock thaumaturgy = MagicalPower.computeTotalThaumaturgyStats(profile.getAccessoryBag(), profile);
            acc.addBlock(thaumaturgy, "Thaumaturgy");
        });

        // Held SkyBlock weapon/tool + worn armor + Renowned/Loving + active player buffs
        registerSource((player, profile, acc) -> {
            ItemStack mainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
            ItemDef heldDef = ItemRegistry.resolve(mainHand);

            List<ItemDef> armorDefs = new ArrayList<>(4);
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                armorDefs.add(ItemRegistry.resolve(player.getItemBySlot(slot)));
            }

            EquipmentStorage eqStorage = profile.getEquipmentStorage();
            List<ItemDef> equipmentDefs = new ArrayList<>(EquipmentStorage.EQUIPMENT_SLOTS);
            for (EquipmentStorage.EquipmentSlotType eqType : EquipmentStorage.EquipmentSlotType.values()) {
                equipmentDefs.add(ItemRegistry.resolve(eqStorage.getEquipment(eqType)));
            }

            contributeItemStats(profile, heldDef, armorDefs, equipmentDefs, acc);

            long tick = player.level().getServer().getTickCount();
            PlayerBuffManager.contributeToStats(player.getUUID(), tick, acc);
            PlayerBuffManager.contributeGodPotionStats(profile, acc);
            PetStatCalculator.contributeActivePetToPipeline(player, profile, acc);
        });
    }

    /**
     * Contributes passive stat rewards across all 13 skills to {@code acc}.
     */
    public static void contributeSkillStats(SkyblockProfile profile, Accumulator acc) {
        if (profile == null || acc == null) {
            return;
        }
        for (SkillType skill : SkillType.values()) {
            int level = profile.getSkillLevel(skill);
            if (level > 0) {
                acc.addBlock(SkillRewards.computeSkillStats(skill, level), skill.getDisplayName() + " Skill");
            }
        }
    }

    /**
     * Contributes permanent passive stats from Slayer levels and Global Combat Wisdom Buff.
     */
    public static void contributeSlayerStats(SkyblockProfile profile, Accumulator acc) {
        if (profile == null || acc == null) {
            return;
        }
        StatBlock slayerStats = SlayerRewards.computePermanentSlayerStats(profile);
        acc.addBlock(slayerStats, "Slayer Rewards");
        int globalWisdom = SlayerRewards.computeGlobalCombatWisdom(profile.getSlayerStorage());
        if (globalWisdom > 0) {
            acc.addFlat(Stat.COMBAT_WISDOM, globalWisdom, "Global Combat Wisdom Buff");
        }
    }

    /**
     * Contributes permanent passive Health & Strength rewards from the player's SkyBlock Level.
     */
    public static void contributeSkyblockLevelStats(SkyblockProfile profile, Accumulator acc) {
        if (profile == null || acc == null) {
            return;
        }
        int sbLevel = SkyblockLevelRewards.computeSkyblockLevel(profile);
        if (sbLevel > 0) {
            acc.addBlock(SkyblockLevelRewards.computeStats(sbLevel), "SkyBlock Level");
        }
    }

    /**
     * Contributes stats and reforge bonuses for held weapon/tool, worn armor, and equipment,
     * omitting any item whose {@link catgirlclaude.slayersim.items.ItemRequirement}s are unmet.
     * Reforge apply-only Mining Skill requirements do not restrict using already-reforged items.
     */
    public static void contributeItemStats(
            SkyblockProfile profile,
            ItemDef heldDef,
            List<ItemDef> armorDefs,
            List<ItemDef> equipmentDefs,
            Accumulator acc
    ) {
        int cataLevel = profile != null ? profile.getSkillLevel(SkillType.DUNGEONEERING) : 0;

        if (heldDef != null
                && !heldDef.item().getCategory().isArmor()
                && heldDef.meetsRequirements(profile)) {
            acc.addBlock(heldDef.computeTotalStats(), "Held:" + heldDef.item().getSkyblockId());
            Reforge heldReforge = heldDef.getReforge();
            if (heldReforge == Reforge.WITHERED && cataLevel > 0) {
                acc.addFlat(Stat.STRENGTH, cataLevel, "Reforge:Withered");
            } else if (heldReforge == Reforge.COLDFUSED && hasActiveWispPet(profile)) {
                acc.addFlat(Stat.STRENGTH, 75.0, "Reforge:Coldfused");
                acc.addFlat(Stat.CRIT_DAMAGE, 55.0, "Reforge:Coldfused");
            }
        }

        int renownedPieces = 0;
        if (armorDefs != null) {
            for (ItemDef armorDef : armorDefs) {
                if (armorDef != null
                        && armorDef.item().getCategory().isArmor()
                        && armorDef.meetsRequirements(profile)) {
                    acc.addBlock(armorDef.computeTotalStats(), "Armor:" + armorDef.item().getSkyblockId());
                    Reforge reforge = armorDef.getReforge();
                    if (reforge == Reforge.RENOWNED) {
                        renownedPieces++;
                    } else if (reforge == Reforge.LOVING) {
                        acc.addFlat(Stat.ABILITY_DAMAGE, 5.0, "Reforge:Loving");
                    } else if (reforge == Reforge.ANCIENT && cataLevel > 0) {
                        acc.addFlat(Stat.CRIT_DAMAGE, cataLevel, "Reforge:Ancient");
                    } else if (reforge == Reforge.PERFECT) {
                        acc.addAdditivePercent(Stat.DEFENSE, 2.0, "Reforge:Perfect");
                    }
                }
            }
        }

        if (equipmentDefs != null) {
            for (ItemDef eqDef : equipmentDefs) {
                if (eqDef != null && eqDef.meetsRequirements(profile)) {
                    acc.addBlock(eqDef.computeTotalStats(), "Equipment:" + eqDef.item().getSkyblockId());
                    if (eqDef.getReforge() == Reforge.RENOWNED) {
                        renownedPieces++;
                    }
                }
            }
        }

        if (renownedPieces > 0) {
            double factor = Math.pow(1.01, renownedPieces);
            for (Stat stat : Stat.values()) {
                acc.addMultiplicative(stat, factor, "Reforge:Renowned");
            }
        }
    }

    private static boolean hasActiveWispPet(SkyblockProfile profile) {
        if (profile == null || profile.getPetStorage() == null) {
            return false;
        }
        return profile.getPetStorage().getActivePet()
                .map(pet -> pet.petTypeId().toLowerCase(Locale.ROOT).contains("wisp"))
                .orElse(false);
    }

    private StatPipeline() {
    }

    public static void registerSource(StatSource source) {
        SOURCES.add(source);
    }

    public record StatEntry(
            Stat stat,
            double base,
            double flat,
            double additivePercent,
            double multiplicative,
            double preClamp,
            double finalValue,
            List<StatModifier> modifiers
    ) {
    }

    public record DetailedStats(
            StatBlock stats,
            Map<Stat, StatEntry> entries,
            double speedCapBonus
    ) {
        public StatEntry entry(Stat stat) {
            return entries.get(stat);
        }
    }

    public static StatBlock getStats(ServerPlayer player) {
        long tick = player.level().getServer().getTickCount();
        CachedStats cached = CACHE.get(player.getUUID());
        if (cached != null && (tick - cached.computedTick()) < CACHE_TTL_TICKS) {
            return cached.stats();
        }
        DetailedStats detailed = computeDetailed(player);
        CACHE.put(player.getUUID(), new CachedStats(detailed.stats(), tick));
        return detailed.stats();
    }

    public static DetailedStats computeDetailed(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        Accumulator acc = new Accumulator();
        for (StatSource source : SOURCES) {
            source.contribute(player, profile, acc);
        }
        return computeDetailed(StatBlock.basePlayerStats(), acc.getModifiers(), acc.getSpeedCapBonus());
    }

    public static void invalidate(UUID playerId) {
        CACHE.remove(playerId);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    /**
     * Pure deterministic stat computation suitable for unit testing without a server.
     */
    public static StatBlock compute(StatBlock base, Collection<StatModifier> modifiers) {
        return compute(base, modifiers, 0.0);
    }

    /**
     * Pure deterministic stat computation with optional dynamic Speed cap bonus.
     */
    public static StatBlock compute(StatBlock base, Collection<StatModifier> modifiers, double speedCapBonus) {
        return computeDetailed(base, modifiers, speedCapBonus).stats();
    }

    /**
     * Pure deterministic detailed stat computation preserving per-stat base, flat, additive %,
     * multiplicative, pre-clamp, final values, and all contributing {@link StatModifier}s.
     */
    public static DetailedStats computeDetailed(
            StatBlock base,
            Collection<StatModifier> modifiers,
            double speedCapBonus
    ) {
        int count = Stat.values().length;
        double[] flat = new double[count];
        double[] additivePct = new double[count];
        double[] mult = new double[count];
        List<List<StatModifier>> perStatMods = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            mult[i] = 1.0;
            perStatMods.add(new ArrayList<>());
        }

        if (modifiers != null) {
            for (StatModifier mod : modifiers) {
                int idx = mod.stat().ordinal();
                perStatMods.get(idx).add(mod);
                switch (mod.type()) {
                    case FLAT -> flat[idx] += mod.value();
                    case ADDITIVE_PERCENT -> additivePct[idx] += mod.value();
                    case MULTIPLICATIVE -> mult[idx] *= mod.value();
                }
            }
        }

        double effectiveSpeedMax = Stat.SPEED.getMaxValue() + Math.max(0.0, speedCapBonus);
        StatBlock.Builder builder = StatBlock.builder();
        EnumMap<Stat, StatEntry> entries = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            int idx = stat.ordinal();
            double baseVal = base.get(stat);
            double raw = (baseVal + flat[idx])
                    * (1.0 + additivePct[idx] / 100.0)
                    * mult[idx];
            double clamped = stat == Stat.SPEED
                    ? Math.clamp(raw, stat.getMinValue(), effectiveSpeedMax)
                    : stat.clamp(raw);
            builder.set(stat, clamped);
            entries.put(stat, new StatEntry(
                    stat,
                    baseVal,
                    flat[idx],
                    additivePct[idx],
                    mult[idx],
                    raw,
                    clamped,
                    List.copyOf(perStatMods.get(idx))
            ));
        }
        return new DetailedStats(builder.build(), Collections.unmodifiableMap(entries), Math.max(0.0, speedCapBonus));
    }

    public static final class Accumulator {
        private final List<StatModifier> modifiers = new ArrayList<>();
        private double speedCapBonus;

        public void addSpeedCapBonus(double delta) {
            if (delta > 0.0) {
                this.speedCapBonus += delta;
            }
        }

        public double getSpeedCapBonus() {
            return speedCapBonus;
        }

        public void addFlat(Stat stat, double value, String source) {
            if (value != 0.0) {
                modifiers.add(new StatModifier(stat, value, StatModifier.ModifierType.FLAT, source));
            }
        }

        public void addAdditivePercent(Stat stat, double percent, String source) {
            if (percent != 0.0) {
                modifiers.add(new StatModifier(stat, percent, StatModifier.ModifierType.ADDITIVE_PERCENT, source));
            }
        }

        public void addMultiplicative(Stat stat, double factor, String source) {
            if (factor != 1.0) {
                modifiers.add(new StatModifier(stat, factor, StatModifier.ModifierType.MULTIPLICATIVE, source));
            }
        }

        public void addBlock(StatBlock block, String source) {
            for (Stat stat : Stat.values()) {
                double val = block.get(stat);
                if (val != 0.0) {
                    addFlat(stat, val, source);
                }
            }
        }

        public List<StatModifier> getModifiers() {
            return modifiers;
        }
    }
}
