package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatModifierCategory;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Pure pet stat, rarity, and {@link StatPipeline} contribution calculator.
 */
public final class PetStatCalculator {

    private static final Set<Stat> COMBAT_STATS = EnumSet.of(
            Stat.HEALTH, Stat.DEFENSE, Stat.TRUE_DEFENSE, Stat.STRENGTH,
            Stat.CRIT_CHANCE, Stat.CRIT_DAMAGE, Stat.BONUS_ATTACK_SPEED,
            Stat.FEROCITY, Stat.INTELLIGENCE, Stat.ABILITY_DAMAGE,
            Stat.SPEED, Stat.MAGIC_FIND, Stat.DAMAGE
    );

    private PetStatCalculator() {
    }

    public static Rarity computeEffectiveRarity(PetStorage.PetRecord record) {
        if (record == null) {
            return Rarity.COMMON;
        }
        Rarity base = Rarity.fromName(record.rarity());
        if (base == null) {
            base = Rarity.COMMON;
        }
        PetItemType held = record.heldItemId().map(PetItemRegistry::get).orElse(null);
        if (held != null && held.isTierBoost() && base.ordinal() < Rarity.LEGENDARY.ordinal()) {
            return base.next();
        }
        return base;
    }

    public static int computeGoldCollectionDigits(long goldCollection) {
        if (goldCollection <= 0L) {
            return 0;
        }
        long capped = Math.min(goldCollection, 100_000_000L);
        return Long.toString(capped).length();
    }

    public static StatBlock computePetStats(PetStorage.PetRecord record, SkyblockProfile profile) {
        if (record == null) {
            return StatBlock.empty();
        }
        PetType type = PetRegistry.get(record.petTypeId());
        if (type == null) {
            return StatBlock.empty();
        }
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        Rarity effectiveRarity = computeEffectiveRarity(record);
        int level = PetLeveling.getLevelForXp(type, baseRarity, record.xp());

        StatBlock.Builder builder = StatBlock.builder();
        builder.addAll(type.baseStatsAt(effectiveRarity, level));

        // Golden Dragon Shining Scales adds +15 Strength to the pet per Gold Collection digit (max 100M = 9 digits)
        if ("GOLDEN_DRAGON".equals(type.id()) && level >= 101 && profile != null) {
            int digits = computeGoldCollectionDigits(profile.getCollectionAmount("GOLD_INGOT"));
            if (digits > 0) {
                builder.add(Stat.STRENGTH, 15.0 * digits);
            }
        }

        StatBlock preItem = builder.build();
        PetItemType held = record.heldItemId().map(PetItemRegistry::get).orElse(null);
        if (held == null) {
            return preItem;
        }

        StatBlock.Builder after = StatBlock.builder();
        double allMult = 1.0 + held.allStatsPercent() / 100.0;
        for (Stat stat : Stat.values()) {
            double val = preItem.get(stat);
            if (val != 0.0) {
                double statMult = allMult;
                if (stat == Stat.STRENGTH && held.strengthPercent() > 0.0) {
                    statMult *= (1.0 + held.strengthPercent() / 100.0);
                } else if (stat == Stat.INTELLIGENCE && held.intelligencePercent() > 0.0) {
                    statMult *= (1.0 + held.intelligencePercent() / 100.0);
                } else if ((stat == Stat.CRIT_CHANCE || stat == Stat.CRIT_DAMAGE) && held.critPercent() > 0.0) {
                    statMult *= (1.0 + held.critPercent() / 100.0);
                }
                after.set(stat, val * statMult);
            }
        }

        after.addAll(held.flatStats());
        if (held.quickClawPerTwoLevels() > 0.0) {
            double quickBonus = Math.floor(level / 2.0) * held.quickClawPerTwoLevels();
            after.add(Stat.MINING_SPEED, quickBonus);
            after.add(Stat.MINING_FORTUNE, quickBonus);
        }
        return after.build();
    }

    public static void contributeActivePetToPipeline(
            ServerPlayer player,
            SkyblockProfile profile,
            StatPipeline.Accumulator acc
    ) {
        if (profile == null || acc == null || profile.getPetStorage() == null) {
            return;
        }
        PetStorage storage = profile.getPetStorage();

        // Pet Score Magic Find applies regardless of whether a pet is summoned
        int petScore = PetScore.compute(storage);
        int petScoreMf = PetScore.computeMagicFind(petScore);
        if (petScoreMf > 0) {
            acc.addFlat(Stat.MAGIC_FIND, petScoreMf, "Pet Score Bonus", StatModifierCategory.PET_STATS);
        }

        Optional<PetStorage.PetRecord> activeOpt = storage.getActivePet();
        if (activeOpt.isEmpty()) {
            return;
        }
        PetStorage.PetRecord record = activeOpt.get();
        PetType type = PetRegistry.get(record.petTypeId());
        if (type == null) {
            return;
        }

        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        Rarity effectiveRarity = computeEffectiveRarity(record);
        int level = PetLeveling.getLevelForXp(type, baseRarity, record.xp());

        String petItemTag = "PET:" + type.id();
        String petSource = type.displayName() + " Pet";
        StatBlock petBase = computePetBaseStats(type, effectiveRarity, level, profile);
        StatBlock petTotal = computePetStats(record, profile);
        PetItemType held = record.heldItemId().map(PetItemRegistry::get).orElse(null);
        if (held == null) {
            acc.addBlock(petTotal, petSource, StatModifierCategory.PET_STATS, petItemTag);
        } else {
            acc.addBlock(petBase, petSource, StatModifierCategory.PET_STATS, petItemTag);
            String heldTag = "PET_ITEM:" + held.id();
            for (Stat stat : Stat.values()) {
                double delta = petTotal.get(stat) - petBase.get(stat);
                if (Math.abs(delta) > 1e-9) {
                    acc.addFlat(stat, delta, held.displayName(), StatModifierCategory.PET_ITEM, heldTag);
                }
            }
        }

        switch (type.id()) {
            case "BLACK_CAT" -> acc.addSpeedCapBonus(level);
            case "ENDER_DRAGON" -> {
                if (player != null) {
                    ItemDef heldDef = ItemRegistry.resolve(player.getItemInHand(InteractionHand.MAIN_HAND));
                    if (heldDef != null && "ASPECT_OF_THE_DRAGONS".equalsIgnoreCase(heldDef.item().getSkyblockId())) {
                        acc.addFlat(Stat.DAMAGE, 0.5 * level, "One With The Dragon", StatModifierCategory.PET_STATS, petItemTag);
                        acc.addFlat(Stat.STRENGTH, 0.3 * level, "One With The Dragon", StatModifierCategory.PET_STATS, petItemTag);
                    }
                }
                if (effectiveRarity.ordinal() >= Rarity.LEGENDARY.ordinal()) {
                    double superiorFactor = 1.0 + (0.001 * level);
                    for (Stat stat : COMBAT_STATS) {
                        acc.addMultiplicative(stat, superiorFactor, "Superior (Ender Dragon)", StatModifierCategory.PET_STATS, petItemTag);
                    }
                }
            }
            case "BLAZE" -> {
                if (player != null && IslandId.fromDimension(player.level().dimension()) == IslandId.CRIMSON_ISLE) {
                    double perLvl = switch (effectiveRarity) {
                        case COMMON -> 0.05;
                        case UNCOMMON, RARE -> 0.07;
                        default -> 0.1;
                    };
                    double factor = 1.0 + (perLvl * level / 100.0);
                    for (Stat stat : COMBAT_STATS) {
                        acc.addMultiplicative(stat, factor, "Nether Embodiment (Blaze)", StatModifierCategory.PET_STATS, petItemTag);
                    }
                }
                if (player != null && effectiveRarity.ordinal() >= Rarity.LEGENDARY.ordinal()) {
                    contributeDoublePotatoBooks(player, profile, acc);
                }
            }
            case "GOLDEN_DRAGON" -> {
                if (level >= 101) {
                    int t = level - 100;
                    double perFive = 0.25 + 0.0025 * t;
                    double capPct = 2.5 + 0.025 * t;
                    double flatMf = estimateFlatMagicFind(acc);
                    int fiveBlocks = (int) Math.floor(Math.max(0.0, flatMf) / 5.0);
                    double pct = Math.min(capPct, fiveBlocks * perFive);
                    if (pct > 0.0) {
                        acc.addAdditivePercent(Stat.STRENGTH, pct, "Dragon's Greed", StatModifierCategory.PET_STATS, petItemTag);
                    }
                }
            }
            case "PARROT" -> {
                if (effectiveRarity.ordinal() >= Rarity.LEGENDARY.ordinal()) {
                    acc.addFlat(Stat.STRENGTH, 5.0 + 0.25 * level, "Bird Discourse", StatModifierCategory.PET_STATS, petItemTag);
                }
            }
            default -> {
            }
        }
    }

    private static StatBlock computePetBaseStats(
            PetType type,
            Rarity effectiveRarity,
            int level,
            SkyblockProfile profile
    ) {
        StatBlock.Builder builder = StatBlock.builder();
        builder.addAll(type.baseStatsAt(effectiveRarity, level));
        if ("GOLDEN_DRAGON".equals(type.id()) && level >= 101 && profile != null) {
            int digits = computeGoldCollectionDigits(profile.getCollectionAmount("GOLD_INGOT"));
            if (digits > 0) {
                builder.add(Stat.STRENGTH, 15.0 * digits);
            }
        }
        return builder.build();
    }

    /**
     * Returns the God Potion duration multiplier from the player's highest-level Legendary Parrot pet
     * ({@code 1.0 + 0.002 * level}, whether currently summoned or stored in the Pets menu).
     */
    public static double getGodPotionParrotMultiplier(SkyblockProfile profile) {
        if (profile == null) {
            return 1.0;
        }
        PetType parrotType = PetRegistry.get("PARROT");
        if (parrotType == null) {
            return 1.0;
        }
        int highestLevel = 0;
        for (PetStorage.PetRecord pet : profile.getPetStorage().getOwnedPets()) {
            if (!"PARROT".equalsIgnoreCase(pet.petTypeId())) {
                continue;
            }
            Rarity effRarity = computeEffectiveRarity(pet);
            if (effRarity.ordinal() < Rarity.LEGENDARY.ordinal()) {
                continue;
            }
            Rarity baseRarity = Optional.ofNullable(Rarity.fromName(pet.rarity())).orElse(parrotType.lowestRarity());
            int level = PetLeveling.getLevelForXp(parrotType, baseRarity, pet.xp());
            if (level > highestLevel) {
                highestLevel = level;
            }
        }
        return 1.0 + 0.002 * highestLevel;
    }

    /**
     * Returns the regular potion duration multiplier from the Parrot Pet's {@code Repeat} perk
     * ({@code 1.0 + (5.0 + 0.35 * level) / 100.0} when an Epic+ Parrot is the active pet).
     */
    public static double getPotionDurationMultiplier(SkyblockProfile profile) {
        if (profile == null) {
            return 1.0;
        }
        Optional<PetStorage.PetRecord> activeOpt = profile.getPetStorage().getActivePet();
        if (activeOpt.isEmpty()) {
            return 1.0;
        }
        PetStorage.PetRecord active = activeOpt.get();
        if (!"PARROT".equalsIgnoreCase(active.petTypeId())) {
            return 1.0;
        }
        PetType parrotType = PetRegistry.get("PARROT");
        if (parrotType == null) {
            return 1.0;
        }
        Rarity effRarity = computeEffectiveRarity(active);
        if (effRarity.ordinal() < Rarity.EPIC.ordinal()) {
            return 1.0;
        }
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(active.rarity())).orElse(parrotType.lowestRarity());
        int level = PetLeveling.getLevelForXp(parrotType, baseRarity, active.xp());
        return 1.0 + (5.0 + 0.35 * level) / 100.0;
    }

    private static double estimateFlatMagicFind(StatPipeline.Accumulator acc) {
        double flat = 0.0;
        for (StatModifier mod : acc.getModifiers()) {
            if (mod.stat() == Stat.MAGIC_FIND && mod.type() == StatModifier.ModifierType.FLAT) {
                flat += mod.value();
            }
        }
        return flat;
    }

    private static void contributeDoublePotatoBooks(
            ServerPlayer player,
            SkyblockProfile profile,
            StatPipeline.Accumulator acc
    ) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemDef heldDef = ItemRegistry.resolve(held);
        if (heldDef != null && !heldDef.item().getCategory().isArmor() && heldDef.meetsRequirements(profile)) {
            int books = heldDef.data().potatoBooks();
            if (books > 0) {
                acc.addBlock(Upgrade.computePotatoBookStats(heldDef.item().getCategory(), books),
                        "Fusion-Style Potato (Blaze Pet)", StatModifierCategory.PET_STATS, "PET:BLAZE");
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemDef armorDef = ItemRegistry.resolve(player.getItemBySlot(slot));
            if (armorDef != null && armorDef.item().getCategory().isArmor() && armorDef.meetsRequirements(profile)) {
                int books = armorDef.data().potatoBooks();
                if (books > 0) {
                    acc.addBlock(Upgrade.computePotatoBookStats(armorDef.item().getCategory(), books),
                            "Fusion-Style Potato (Blaze Pet)", StatModifierCategory.PET_STATS, "PET:BLAZE");
                }
            }
        }
    }
}
