package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.utility.GodPotionItem;
import catgirlclaude.slayersim.stats.PlayerBuffManager;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    void parrotPetAndKatUpgradeRegistered() {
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
    }

    @Test
    void godPotionDurationScalesWithAlchemyAndStoredLegendaryParrot() {
        // Base 12h = 864,000 ticks
        assertEquals(864_000L, GodPotionItem.computeDurationTicks(0, 1.0));
        // Alchemy 50 -> 24h = 1,728,000 ticks
        assertEquals(1_728_000L, GodPotionItem.computeDurationTicks(50, 1.0));
        // Alchemy 50 + Lv100 Leg Parrot (+20%) -> 28h 48m = 2,073,600 ticks
        assertEquals(2_073_600L, GodPotionItem.computeDurationTicks(50, 1.2));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(1.0, PetStatCalculator.getGodPotionParrotMultiplier(profile), 1e-6);

        // Epic Parrot doesn't grant Parrot Feather Infusion
        PetType parrot = PetRegistry.get("PARROT");
        double lv100LegXp = PetLeveling.getTotalXpForLevel(parrot, Rarity.LEGENDARY, 100);
        double lv100EpicXp = PetLeveling.getTotalXpForLevel(parrot, Rarity.EPIC, 100);
        profile.getPetStorage().addPet(new PetStorage.PetRecord(
                "parrot-epic", "PARROT", "EPIC", lv100EpicXp, Optional.empty()));
        assertEquals(1.0, PetStatCalculator.getGodPotionParrotMultiplier(profile), 1e-6);

        // Stored Legendary Parrot (not even active!) grants +0.2% per level -> 1.2x at Lv100
        profile.getPetStorage().addPet(new PetStorage.PetRecord(
                "parrot-leg", "PARROT", "LEGENDARY", lv100LegXp, Optional.empty()));
        assertEquals(1.2, PetStatCalculator.getGodPotionParrotMultiplier(profile), 1e-6);
    }

    @Test
    void godPotionAppliesStatsAndActiveEffect() {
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
        assertEquals(100.0, result.get(Stat.HEALTH), 1e-6);
        assertEquals(66.0, result.get(Stat.DEFENSE), 1e-6);
        assertEquals(20.0, result.get(Stat.TRUE_DEFENSE), 1e-6);
        assertEquals(95.0, result.get(Stat.STRENGTH), 1e-6);
        assertEquals(25.0, result.get(Stat.CRIT_CHANCE), 1e-6);
        assertEquals(80.0, result.get(Stat.CRIT_DAMAGE), 1e-6);
        assertEquals(2.0, result.get(Stat.FEROCITY), 1e-6);
        assertEquals(100.0, result.get(Stat.INTELLIGENCE), 1e-6);
        assertEquals(220.0, result.get(Stat.SPEED), 1e-6);
        assertEquals(88.0, result.get(Stat.MAGIC_FIND), 1e-6);

        List<PlayerBuffManager.ActiveEffect> active =
                PlayerBuffManager.getActiveEffects(UUID.randomUUID(), 0L, profile);
        assertEquals(1, active.size());
        assertEquals("god_potion", active.get(0).id());
        assertEquals("God Potion", active.get(0).displayName());
        assertEquals(100L, active.get(0).remainingTicks());
    }
}
