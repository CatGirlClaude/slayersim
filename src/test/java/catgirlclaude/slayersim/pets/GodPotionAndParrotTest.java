package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.utility.GodPotionItem;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.SkyblockPotionEffect;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class GodPotionAndParrotTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.PLAYER_HEAD.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                    .build(VanillaRegistries.createLookup())
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        ItemRegistry.registerDefaults();
    }

    @Test
    void parrotPetAndKatUpgradeRegisteredWithExactPerksAndRepeatMultiplier() {
        PetType parrot = PetRegistry.get("PARROT");
        assertNotNull(parrot);
        assertEquals(List.of(Rarity.EPIC, Rarity.LEGENDARY), parrot.validRarities());
        assertEquals(100, parrot.maxLevel());

        StatBlock lv100 = parrot.baseStatsAt(Rarity.LEGENDARY, 100);
        assertEquals(10.0, lv100.get(Stat.CRIT_DAMAGE), 1e-6);
        assertEquals(100.0, lv100.get(Stat.INTELLIGENCE), 1e-6);

        var kat = KatUpgradeRegistry.getUpgrade("PARROT", Rarity.EPIC);
        assertNotNull(kat);
        assertEquals(Rarity.LEGENDARY, kat.toRarity());
        assertEquals(15_000_000L, kat.baseCoins());
        assertEquals(10L * KatUpgradeRegistry.DAY_MS, kat.durationMs());
        assertEquals(1, kat.materials().size());
        assertEquals("ENCHANTED_FEATHER", kat.materials().get(0).itemId());
        assertEquals(16, kat.materials().get(0).count());

        String lv100Perks = parrot.renderPerks(Rarity.LEGENDARY, 100).stream()
                .flatMap(List::stream)
                .map(Component::getString)
                .collect(Collectors.joining("\n"));
        assertTrue(lv100Perks.contains("Adds 20 levels to intimidation"));
        assertFalse(lv100Perks.contains("20% value to intimidation"));
        assertTrue(lv100Perks.contains("Boosts potions duration by 40%."));
        assertTrue(lv100Perks.contains("Doesn't stack"));
        assertTrue(lv100Perks.contains("Potions and Mixins by 20%."));

        // Repeat perk potion duration multiplier
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(1.0, PetStatCalculator.getPotionDurationMultiplier(profile), 1e-6);
        double lv100EpicXp = PetLeveling.getTotalXpForLevel(parrot, Rarity.EPIC, 100);
        profile.getPetStorage().addPet(new PetStorage.PetRecord(
                "parrot-repeat", "PARROT", "EPIC", lv100EpicXp, Optional.empty()));
        profile.getPetStorage().setActivePetId("parrot-repeat");
        assertEquals(1.40, PetStatCalculator.getPotionDurationMultiplier(profile), 1e-6);
    }

    @Test
    void godPotionDurationScalesWithAlchemyAndStoredLegendaryParrot() {
        assertEquals(864_000L, GodPotionItem.computeDurationTicks(0, 1.0));
        assertEquals(1_728_000L, GodPotionItem.computeDurationTicks(50, 1.0));
        assertEquals(2_073_600L, GodPotionItem.computeDurationTicks(50, 1.2));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(1.0, PetStatCalculator.getGodPotionParrotMultiplier(profile), 1e-6);

        PetType parrot = PetRegistry.get("PARROT");
        double lv100LegXp = PetLeveling.getTotalXpForLevel(parrot, Rarity.LEGENDARY, 100);
        double lv100EpicXp = PetLeveling.getTotalXpForLevel(parrot, Rarity.EPIC, 100);
        profile.getPetStorage().addPet(new PetStorage.PetRecord(
                "parrot-epic", "PARROT", "EPIC", lv100EpicXp, Optional.empty()));
        assertEquals(1.0, PetStatCalculator.getGodPotionParrotMultiplier(profile), 1e-6);

        profile.getPetStorage().addPet(new PetStorage.PetRecord(
                "parrot-leg", "PARROT", "LEGENDARY", lv100LegXp, Optional.empty()));
        assertEquals(1.2, PetStatCalculator.getGodPotionParrotMultiplier(profile), 1e-6);
    }

    @Test
    void godPotionLoreMatchesWikiAndUpdatesWithAlchemyAndParrot() {
        GodPotionItem item = (GodPotionItem) ItemRegistry.get(GodPotionItem.ID);
        assertNotNull(item);
        ItemDef def = new ItemDef(item, item.createDefaultData());

        SkyblockProfile fresh = SkyblockProfile.createDefault();
        List<String> freshLore = ItemLoreBuilder.buildLoreLines(def, fresh).stream()
                .map(Component::getString)
                .toList();
        assertTrue(freshLore.contains("Consume this potion to receive an"));
        assertTrue(freshLore.contains("assortment of positive potion effects!"));
        assertTrue(freshLore.contains("Duration: 12h"));
        assertTrue(freshLore.contains("  +12h Default"));
        assertFalse(freshLore.stream().anyMatch(l -> l.contains("Alchemy Level")));
        assertFalse(freshLore.stream().anyMatch(l -> l.contains("Parrot Pet")));
        assertFalse(freshLore.stream().anyMatch(l -> l.contains("Ability:")));
        assertTrue(freshLore.contains("The duration of God Potions can be stacked!"));
        assertTrue(freshLore.contains("Right-click to consume!"));
        assertEquals("SPECIAL", freshLore.getLast());

        fresh.setSkillXp(SkillType.ALCHEMY, SkillType.ALCHEMY.getXpForLevel(50));
        List<String> alch50Lore = ItemLoreBuilder.buildLoreLines(def, fresh).stream()
                .map(Component::getString)
                .toList();
        assertTrue(alch50Lore.contains("Duration: 24h"));
        assertTrue(alch50Lore.contains("  +12h Alchemy Level"));
        assertFalse(alch50Lore.stream().anyMatch(l -> l.contains("Parrot Pet")));

        PetType parrot = PetRegistry.get("PARROT");
        double lv100LegXp = PetLeveling.getTotalXpForLevel(parrot, Rarity.LEGENDARY, 100);
        fresh.getPetStorage().addPet(new PetStorage.PetRecord(
                "parrot-lore", "PARROT", "LEGENDARY", lv100LegXp, Optional.empty()));
        List<String> maxedLore = ItemLoreBuilder.buildLoreLines(def, fresh).stream()
                .map(Component::getString)
                .toList();
        assertTrue(maxedLore.contains("Duration: 28h 48m"));
        assertTrue(maxedLore.contains("  +12h Default"));
        assertTrue(maxedLore.contains("  +12h Alchemy Level"));
        assertTrue(maxedLore.contains("  x1.2 Parrot Pet"));
    }

    @Test
    void godPotionAppliesAll31IndividualEffectsWithAccurateStats() {
        ItemStack potStack = ItemRegistry.createStack(GodPotionItem.ID);
        assertFalse(potStack.isEmpty());
        assertEquals(1, potStack.getMaxStackSize());

        SkyblockProfile profile = SkyblockProfile.createDefault();
        StatPipeline.Accumulator offAcc = new StatPipeline.Accumulator();
        PlayerBuffManager.contributeGodPotionStats(profile, offAcc);
        assertTrue(offAcc.getModifiers().isEmpty());

        profile.addGodPotionTicks(100L);
        StatPipeline.Accumulator onAcc = new StatPipeline.Accumulator();
        PlayerBuffManager.contributeGodPotionStats(profile, onAcc);
        StatBlock result = StatPipeline.compute(StatBlock.empty(), onAcc.getModifiers());

        assertTrue(onAcc.getModifiers().stream().noneMatch(m -> m.stat() == Stat.HEALTH));
        assertEquals(1.0, result.get(Stat.HEALTH), 1e-6); // clamped to Stat.HEALTH minValue 1.0
        assertEquals(66.0, result.get(Stat.DEFENSE), 1e-6);
        assertEquals(20.0, result.get(Stat.TRUE_DEFENSE), 1e-6);
        assertEquals(78.75, result.get(Stat.STRENGTH), 1e-6);
        assertEquals(25.0, result.get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(80.0, result.get(Stat.CRIT_DAMAGE), 1e-6);
        assertEquals(0.0, result.get(Stat.FEROCITY), 1e-6);
        assertEquals(0.0, result.get(Stat.INTELLIGENCE), 1e-6);
        assertEquals(228.0, result.get(Stat.SPEED), 1e-6);
        assertEquals(10.0, result.get(Stat.MAGIC_FIND), 1e-6);
        assertEquals(10.0, result.get(Stat.PET_GROWTH), 1e-6);
        assertEquals(31.5, result.get(Stat.HEALTH_REGEN), 1e-6);
        assertEquals(200.0, result.get(Stat.MINING_SPEED), 1e-6);
        assertEquals(25.0, result.get(Stat.MINING_FORTUNE), 1e-6);
        assertEquals(30.0, result.get(Stat.COMBAT_WISDOM), 1e-6);
        assertEquals(20.0, result.get(Stat.FARMING_WISDOM), 1e-6);
        assertEquals(20.0, result.get(Stat.FISHING_WISDOM), 1e-6);
        assertEquals(20.0, result.get(Stat.FORAGING_WISDOM), 1e-6);
        assertEquals(20.0, result.get(Stat.MINING_WISDOM), 1e-6);
        assertEquals(20.0, result.get(Stat.ALCHEMY_WISDOM), 1e-6);
        assertEquals(20.0, result.get(Stat.ENCHANTING_WISDOM), 1e-6);

        assertEquals(80.0, PlayerBuffManager.getBowDamageBonusPercent(profile), 1e-6);
        assertEquals(9.6, PlayerBuffManager.getBonusManaRegenPerSecond(profile), 1e-6);
        assertEquals(0.64, PlayerBuffManager.computeDodgeChance(profile), 1e-6);
        assertEquals(3, PlayerBuffManager.computeTargetJumpBoostAmplifier(profile));
        assertEquals(375.0, PlayerBuffManager.getConsumeAbsorptionAmount(profile), 1e-6);

        List<PlayerBuffManager.ActiveEffect> active =
                PlayerBuffManager.getActiveEffects(UUID.randomUUID(), 0L, profile);
        assertEquals(31, active.size());
        Set<String> names = active.stream().map(PlayerBuffManager.ActiveEffect::displayName).collect(Collectors.toSet());
        assertTrue(names.contains("Speed VIII"));
        assertTrue(names.contains("Rabbit VI"));
        assertTrue(names.contains("Jump Boost IV"));
        assertTrue(names.contains("Strength VIII"));
        assertTrue(names.contains("Spirit IV"));
        assertTrue(names.contains("Agility IV"));
        assertTrue(names.contains("Adrenaline VIII"));
        assertTrue(names.contains("Combat XP Boost III"));
        assertTrue(active.stream().allMatch(e -> e.remainingTicks() == 100L && e.enabled()));
    }

    @Test
    void togglingIndividualPotionEffectsUpdatesStatsGameplayAndPersists() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.addGodPotionTicks(500L);

        // Disabling Rabbit removes +60 Speed while leaving Jump Boost IV intact
        assertFalse(profile.togglePotionEffect(SkyblockPotionEffect.RABBIT));
        StatPipeline.Accumulator acc1 = new StatPipeline.Accumulator();
        PlayerBuffManager.contributeGodPotionStats(profile, acc1);
        StatBlock stats1 = StatPipeline.compute(StatBlock.empty(), acc1.getModifiers());
        assertEquals(168.0, stats1.get(Stat.SPEED), 1e-6);
        assertEquals(3, PlayerBuffManager.computeTargetJumpBoostAmplifier(profile));

        // Re-enable Rabbit and disable Jump Boost IV -> downgrades to Jump Boost III (amplifier 2)
        assertTrue(profile.togglePotionEffect(SkyblockPotionEffect.RABBIT));
        assertFalse(profile.togglePotionEffect(SkyblockPotionEffect.JUMP_BOOST));
        assertEquals(2, PlayerBuffManager.computeTargetJumpBoostAmplifier(profile));

        // Disable Rabbit as well -> no jump boost
        assertFalse(profile.togglePotionEffect(SkyblockPotionEffect.RABBIT));
        assertEquals(-1, PlayerBuffManager.computeTargetJumpBoostAmplifier(profile));

        // Toggle Archery, Mana, Dodge, Agility
        profile.setPotionEffectDisabled(SkyblockPotionEffect.ARCHERY, true);
        assertEquals(0.0, PlayerBuffManager.getBowDamageBonusPercent(profile), 1e-6);

        profile.setPotionEffectDisabled(SkyblockPotionEffect.MANA, true);
        assertEquals(0.0, PlayerBuffManager.getBonusManaRegenPerSecond(profile), 1e-6);
        assertEquals(20, PlayerVitals.computeNaturalManaRegen(1000, 1.0,
                PlayerBuffManager.getBonusManaRegenPerSecond(profile)));

        profile.setPotionEffectDisabled(SkyblockPotionEffect.DODGE, true);
        assertEquals(0.40, PlayerBuffManager.computeDodgeChance(profile), 1e-6);
        profile.setPotionEffectDisabled(SkyblockPotionEffect.AGILITY, true);
        assertEquals(0.0, PlayerBuffManager.computeDodgeChance(profile), 1e-6);

        // Codec persistence round-trip preserves disabled effects
        var encoded = SkyblockProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile);
        assertTrue(encoded.result().isPresent(), () -> "Encode failed: " + encoded.error());
        var decoded = SkyblockProfile.CODEC.parse(JsonOps.INSTANCE, encoded.result().get());
        assertTrue(decoded.result().isPresent(), () -> "Decode failed: " + decoded.error());
        SkyblockProfile roundTripped = decoded.result().get();
        assertTrue(roundTripped.isPotionEffectDisabled(SkyblockPotionEffect.RABBIT));
        assertTrue(roundTripped.isPotionEffectDisabled(SkyblockPotionEffect.JUMP_BOOST));
        assertTrue(roundTripped.isPotionEffectDisabled(SkyblockPotionEffect.ARCHERY));
        assertTrue(roundTripped.isPotionEffectDisabled(SkyblockPotionEffect.MANA));
        assertTrue(roundTripped.isPotionEffectDisabled(SkyblockPotionEffect.DODGE));
        assertTrue(roundTripped.isPotionEffectDisabled(SkyblockPotionEffect.AGILITY));
        assertTrue(roundTripped.isPotionEffectEnabled(SkyblockPotionEffect.STRENGTH));

        // Disable All zeros all God Potion stat bonuses; Enable All restores all 31
        profile.setAllPotionEffectsDisabled(true);
        StatPipeline.Accumulator disabledAcc = new StatPipeline.Accumulator();
        PlayerBuffManager.contributeGodPotionStats(profile, disabledAcc);
        assertTrue(disabledAcc.getModifiers().isEmpty());

        profile.setAllPotionEffectsDisabled(false);
        assertEquals(0, profile.getDisabledPotionEffectCount());
        StatPipeline.Accumulator restoredAcc = new StatPipeline.Accumulator();
        PlayerBuffManager.contributeGodPotionStats(profile, restoredAcc);
        assertEquals(228.0, StatPipeline.compute(StatBlock.empty(), restoredAcc.getModifiers()).get(Stat.SPEED), 1e-6);
    }
}
