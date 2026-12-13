package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.pets.PetStatCalculator;
import catgirlclaude.slayersim.slayer.SlayerRewards;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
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
            MagicalPower.contributeThaumaturgyToPipeline(profile.getAccessoryBag(), profile, acc);
        });

        // Held SkyBlock weapon/tool + worn armor + equipment + buffs + active pet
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
                acc.addBlock(
                        SkillRewards.computeSkillStats(skill, level),
                        skill.getDisplayName() + " Skill",
                        StatModifierCategory.SKILL
                );
            }
        }
    }

    /**
     * Contributes permanent passive stats from Slayer levels (per Slayer boss) and Global Combat Wisdom Buff.
     */
    public static void contributeSlayerStats(SkyblockProfile profile, Accumulator acc) {
        if (profile == null || acc == null) {
            return;
        }
        for (SlayerType type : SlayerType.values()) {
            StatBlock slayerStats = SlayerRewards.computePermanentSlayerStats(profile, type);
            acc.addBlock(slayerStats, type.getBossName(), StatModifierCategory.SLAYER);
        }
        int globalWisdom = SlayerRewards.computeGlobalCombatWisdom(profile.getSlayerStorage());
        if (globalWisdom > 0) {
            acc.addFlat(Stat.COMBAT_WISDOM, globalWisdom, "Global Combat Wisdom Buff", StatModifierCategory.SLAYER);
        }
    }

    /**
     * Contributes permanent passive Health &amp; Strength rewards from the player's SkyBlock Level.
     */
    public static void contributeSkyblockLevelStats(SkyblockProfile profile, Accumulator acc) {
        if (profile == null || acc == null) {
            return;
        }
        int sbLevel = SkyblockLevelRewards.computeSkyblockLevel(profile);
        if (sbLevel > 0) {
            acc.addBlock(SkyblockLevelRewards.computeStats(sbLevel), "SkyBlock Level", StatModifierCategory.SKYBLOCK_LEVELS);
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
        boolean hasWispPet = hasActiveWispPet(profile);

        if (heldDef != null
                && !heldDef.item().getCategory().isArmor()
                && heldDef.meetsRequirements(profile)) {
            contributeCompositeItem(heldDef, StatModifierCategory.HELD_ITEM, cataLevel, hasWispPet, acc);
        }

        if (armorDefs != null) {
            for (ItemDef armorDef : armorDefs) {
                if (armorDef != null
                        && armorDef.item().getCategory().isArmor()
                        && armorDef.meetsRequirements(profile)) {
                    contributeCompositeItem(armorDef, StatModifierCategory.ARMOR, cataLevel, hasWispPet, acc);
                }
            }
        }

        if (equipmentDefs != null) {
            for (ItemDef eqDef : equipmentDefs) {
                if (eqDef != null && eqDef.meetsRequirements(profile)) {
                    contributeCompositeItem(eqDef, StatModifierCategory.EQUIPMENT, cataLevel, hasWispPet, acc);
                }
            }
        }
    }

    private static void contributeCompositeItem(
            ItemDef def,
            StatModifierCategory category,
            int cataLevel,
            boolean hasWispPet,
            Accumulator acc
    ) {
        String displayName = ItemLoreBuilder.buildDisplayName(def).getString();
        String itemId = def.item().getSkyblockId();
        ChatFormatting rarityColor = def.effectiveRarity().getColor();

        EnumMap<Stat, List<StatModifier.SubModifier>> subsByStat = new EnumMap<>(Stat.class);

        addSubBlock(subsByStat, def.computeBaseStats(), "Base Value", StatModifierCategory.BASIC);

        Reforge reforge = def.getReforge();
        if (reforge != null) {
            StatBlock.Builder reforgeBuilder = StatBlock.builder().addAll(def.computeReforgeStats());
            if (category == StatModifierCategory.HELD_ITEM) {
                if (reforge == Reforge.WITHERED && cataLevel > 0) {
                    reforgeBuilder.add(Stat.STRENGTH, cataLevel);
                } else if (reforge == Reforge.COLDFUSED && hasWispPet) {
                    reforgeBuilder.add(Stat.STRENGTH, 75.0);
                    reforgeBuilder.add(Stat.CRIT_DAMAGE, 55.0);
                }
            } else if (category == StatModifierCategory.ARMOR) {
                if (reforge == Reforge.LOVING) {
                    reforgeBuilder.add(Stat.ABILITY_DAMAGE, 5.0);
                } else if (reforge == Reforge.ANCIENT && cataLevel > 0) {
                    reforgeBuilder.add(Stat.CRIT_DAMAGE, cataLevel);
                } else if (reforge == Reforge.PERFECT) {
                    acc.addAdditivePercent(Stat.DEFENSE, 2.0, displayName + " (Perfect)", StatModifierCategory.REFORGE, itemId);
                }
            }
            addSubBlock(subsByStat, reforgeBuilder.build(), reforge.getDisplayName(), StatModifierCategory.REFORGE);

            if ((category == StatModifierCategory.ARMOR || category == StatModifierCategory.EQUIPMENT)
                    && reforge == Reforge.RENOWNED) {
                for (Stat stat : Stat.values()) {
                    acc.addMultiplicative(stat, 1.01, displayName + " (Renowned)", StatModifierCategory.REFORGE, itemId);
                }
            }
        }

        for (Map.Entry<String, Integer> entry : def.data().enchants().entrySet()) {
            Enchant ench = Enchant.fromId(entry.getKey());
            if (ench == null) {
                continue;
            }
            int lvl = ench.clampLevel(entry.getValue());
            if (lvl <= 0) {
                continue;
            }
            String label = ench.getDisplayName() + " " + Enchant.toRoman(lvl);
            addSubBlock(subsByStat, ench.getFlatStats(lvl), label, StatModifierCategory.ENCHANTMENT);
        }

        StatBlock hpb = Upgrade.computePotatoBookStats(def.item().getCategory(), def.data().potatoBooks());
        addSubBlock(subsByStat, hpb, "Hot Potato Books", StatModifierCategory.UPGRADE);

        StatBlock aow = Upgrade.computeArtOfWarStats(def.item().getCategory(), def.data().artOfWar());
        addSubBlock(subsByStat, aow, "The Art of War", StatModifierCategory.UPGRADE);

        for (GemstoneSlot slot : def.resolvedGemstoneSlots()) {
            if (slot.isPopulated()) {
                double val = Upgrade.getGemstoneStatValue(slot.appliedType(), slot.quality(), def.effectiveRarity());
                if (Math.abs(val) > 1e-9) {
                    String gemLabel = slot.quality().getDisplayName() + " " + slot.appliedType().getDisplayName();
                    subsByStat.computeIfAbsent(slot.appliedType().getStat(), k -> new ArrayList<>())
                            .add(new StatModifier.SubModifier(gemLabel, val, StatModifierCategory.GEMSTONE));
                }
            }
        }

        addSubBlock(subsByStat, def.computeExtraStats(), "Item Bonus", StatModifierCategory.ITEM_ABILITY);

        for (Map.Entry<Stat, List<StatModifier.SubModifier>> entry : subsByStat.entrySet()) {
            Stat stat = entry.getKey();
            List<StatModifier.SubModifier> subs = entry.getValue();
            double sum = 0.0;
            for (StatModifier.SubModifier sub : subs) {
                sum += sub.value();
            }
            if (Math.abs(sum) > 1e-9) {
                acc.addFlatItem(stat, sum, displayName, category, itemId, displayName, rarityColor, subs);
            }
        }
    }

    private static void addSubBlock(
            EnumMap<Stat, List<StatModifier.SubModifier>> subsByStat,
            StatBlock block,
            String label,
            StatModifierCategory subCategory
    ) {
        for (Stat stat : Stat.values()) {
            double val = block.get(stat);
            if (Math.abs(val) > 1e-9) {
                subsByStat.computeIfAbsent(stat, k -> new ArrayList<>())
                        .add(new StatModifier.SubModifier(label, val, subCategory));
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
            double speedCapBonus,
            double fishingSpeedCap
    ) {
        public DetailedStats(StatBlock stats, Map<Stat, StatEntry> entries, double speedCapBonus) {
            this(stats, entries, speedCapBonus, Stat.FISHING_SPEED.getMaxValue());
        }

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
        IslandId island = IslandId.fromDimension(player.level().dimension());
        if (island == IslandId.HUB) {
            acc.setFishingSpeedCap(100.0);
        } else if (island == IslandId.CRIMSON_ISLE) {
            acc.setFishingSpeedCap(350.0);
        }
        for (StatSource source : SOURCES) {
            source.contribute(player, profile, acc);
        }
        return computeDetailed(
                StatBlock.basePlayerStats(),
                acc.getModifiers(),
                acc.getSpeedCapBonus(),
                acc.getFishingSpeedCap()
        );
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
        return computeDetailed(base, modifiers, speedCapBonus, Stat.FISHING_SPEED.getMaxValue());
    }

    /**
     * Pure deterministic detailed stat computation with configurable Speed cap bonus and Fishing Speed cap.
     */
    public static DetailedStats computeDetailed(
            StatBlock base,
            Collection<StatModifier> modifiers,
            double speedCapBonus,
            double fishingSpeedCap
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
        double effectiveFishingMax = Math.max(Stat.FISHING_SPEED.getMinValue(), fishingSpeedCap);
        StatBlock.Builder builder = StatBlock.builder();
        EnumMap<Stat, StatEntry> entries = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            int idx = stat.ordinal();
            double baseVal = base.get(stat);
            double raw = (baseVal + flat[idx])
                    * (1.0 + additivePct[idx] / 100.0)
                    * mult[idx];
            double clamped;
            if (stat == Stat.SPEED) {
                clamped = Math.clamp(raw, stat.getMinValue(), effectiveSpeedMax);
            } else if (stat == Stat.FISHING_SPEED) {
                clamped = Math.clamp(raw, stat.getMinValue(), effectiveFishingMax);
            } else {
                clamped = stat.clamp(raw);
            }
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
        return new DetailedStats(
                builder.build(),
                Collections.unmodifiableMap(entries),
                Math.max(0.0, speedCapBonus),
                effectiveFishingMax
        );
    }

    public static final class Accumulator {
        private final List<StatModifier> modifiers = new ArrayList<>();
        private double speedCapBonus;
        private double fishingSpeedCap = Stat.FISHING_SPEED.getMaxValue();

        public void addSpeedCapBonus(double delta) {
            if (delta > 0.0) {
                this.speedCapBonus += delta;
            }
        }

        public double getSpeedCapBonus() {
            return speedCapBonus;
        }

        public void setFishingSpeedCap(double fishingSpeedCap) {
            if (fishingSpeedCap > 0.0) {
                this.fishingSpeedCap = fishingSpeedCap;
            }
        }

        public double getFishingSpeedCap() {
            return fishingSpeedCap;
        }

        public void addFlat(Stat stat, double value, String source) {
            if (value != 0.0) {
                modifiers.add(new StatModifier(stat, value, StatModifier.ModifierType.FLAT, source));
            }
        }

        public void addFlat(Stat stat, double value, String source, StatModifierCategory category) {
            addFlat(stat, value, source, category, null);
        }

        public void addFlat(Stat stat, double value, String source, StatModifierCategory category, String itemId) {
            if (value != 0.0) {
                modifiers.add(new StatModifier(
                        stat, value, StatModifier.ModifierType.FLAT, source, category, itemId, null, null, List.of()
                ));
            }
        }

        public void addFlatItem(
                Stat stat,
                double value,
                String source,
                StatModifierCategory category,
                String itemId,
                String parentDisplayName,
                ChatFormatting parentColor,
                List<StatModifier.SubModifier> breakdown
        ) {
            if (value != 0.0) {
                modifiers.add(StatModifier.flatItem(
                        stat, value, source, category, itemId, parentDisplayName, parentColor, breakdown
                ));
            }
        }

        public void addAdditivePercent(Stat stat, double percent, String source) {
            if (percent != 0.0) {
                modifiers.add(new StatModifier(stat, percent, StatModifier.ModifierType.ADDITIVE_PERCENT, source));
            }
        }

        public void addAdditivePercent(Stat stat, double percent, String source, StatModifierCategory category) {
            addAdditivePercent(stat, percent, source, category, null);
        }

        public void addAdditivePercent(
                Stat stat,
                double percent,
                String source,
                StatModifierCategory category,
                String itemId
        ) {
            if (percent != 0.0) {
                modifiers.add(new StatModifier(
                        stat, percent, StatModifier.ModifierType.ADDITIVE_PERCENT, source, category, itemId, null, null, List.of()
                ));
            }
        }

        public void addMultiplicative(Stat stat, double factor, String source) {
            if (factor != 1.0) {
                modifiers.add(new StatModifier(stat, factor, StatModifier.ModifierType.MULTIPLICATIVE, source));
            }
        }

        public void addMultiplicative(Stat stat, double factor, String source, StatModifierCategory category) {
            addMultiplicative(stat, factor, source, category, null);
        }

        public void addMultiplicative(
                Stat stat,
                double factor,
                String source,
                StatModifierCategory category,
                String itemId
        ) {
            if (factor != 1.0) {
                modifiers.add(new StatModifier(
                        stat, factor, StatModifier.ModifierType.MULTIPLICATIVE, source, category, itemId, null, null, List.of()
                ));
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

        public void addBlock(StatBlock block, String source, StatModifierCategory category) {
            addBlock(block, source, category, null);
        }

        public void addBlock(StatBlock block, String source, StatModifierCategory category, String itemId) {
            for (Stat stat : Stat.values()) {
                double val = block.get(stat);
                if (val != 0.0) {
                    addFlat(stat, val, source, category, itemId);
                }
            }
        }

        public List<StatModifier> getModifiers() {
            return modifiers;
        }
    }
}
