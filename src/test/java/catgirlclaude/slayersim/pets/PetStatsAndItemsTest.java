package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatModifier;
import catgirlclaude.slayersim.stats.StatPipeline;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetStatsAndItemsTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void allTenPetsAndCommonScathaBalRaritiesAreRegistered() {
        String[] expected = {
                "GOLDEN_DRAGON", "ENDER_DRAGON", "PHOENIX", "BLACK_CAT",
                "BAL", "SCATHA", "GLACITE_GOLEM", "ENDERMAN", "BLAZE", "SUBZERO_WISP"
        };
        for (String id : expected) {
            assertNotNull(PetRegistry.get(id), "Missing pet: " + id);
        }

        PetType scatha = PetRegistry.get("SCATHA");
        assertTrue(scatha.supportsRarity(Rarity.COMMON));
        assertTrue(scatha.supportsRarity(Rarity.UNCOMMON));
        assertTrue(scatha.supportsRarity(Rarity.RARE));
        assertTrue(scatha.supportsRarity(Rarity.EPIC));
        assertTrue(scatha.supportsRarity(Rarity.LEGENDARY));

        PetType bal = PetRegistry.get("BAL");
        assertTrue(bal.supportsRarity(Rarity.COMMON));
        assertTrue(bal.supportsRarity(Rarity.LEGENDARY));

        PetType phoenix = PetRegistry.get("PHOENIX");
        assertEquals(List.of(Rarity.SPECIAL, Rarity.VERY_SPECIAL), phoenix.validRarities());
    }

    @Test
    void blackCatReflectsMagicFindReworkAndRaisesSpeedCapTo500() {
        PetType blackCat = PetRegistry.get("BLACK_CAT");
        StatBlock lvl100 = blackCat.baseStatsAt(Rarity.MYTHIC, 100);
        assertEquals(40.0, lvl100.get(Stat.BONUS_ATTACK_SPEED), 1e-6);
        assertEquals(75.0, lvl100.get(Stat.SPEED), 1e-6);
        assertEquals(0.0, lvl100.get(Stat.MAGIC_FIND), 1e-6);
        assertEquals(0.0, lvl100.get(Stat.PET_GROWTH), 1e-6);

        SkyblockProfile profile = SkyblockProfile.createDefault();
        double lvl100Xp = PetLeveling.getTotalXpForLevel(blackCat, Rarity.MYTHIC, 100);
        PetStorage.PetRecord rec = new PetStorage.PetRecord("bc1", "BLACK_CAT", "MYTHIC", lvl100Xp, Optional.empty());
        profile.getPetStorage().addPet(rec);
        profile.getPetStorage().setActivePetId("bc1");

        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        acc.addFlat(Stat.SPEED, 450.0, "TestSpeed");
        PetStatCalculator.contributeActivePetToPipeline(null, profile, acc);
        StatBlock computed = StatPipeline.compute(StatBlock.basePlayerStats(), acc.getModifiers(), acc.getSpeedCapBonus());
        // 100 base + 450 test + 75 pet = 625, clamped to 500 via Black Cat Hunter (+100 Speed Cap)
        assertEquals(500.0, computed.get(Stat.SPEED), 1e-6);
    }

    @Test
    void goldenDragonEggVs200AndShiningScalesWithPetItemsWork() {
        PetType gdrag = PetRegistry.get("GOLDEN_DRAGON");
        assertEquals(0.0, gdrag.baseStatsAt(Rarity.LEGENDARY, 100).get(Stat.STRENGTH), 1e-6);
        assertEquals(50.0, gdrag.baseStatsAt(Rarity.LEGENDARY, 200).get(Stat.STRENGTH), 1e-6);
        assertEquals(50.0, gdrag.baseStatsAt(Rarity.LEGENDARY, 200).get(Stat.BONUS_ATTACK_SPEED), 1e-6);
        assertEquals(0.0, gdrag.baseStatsAt(Rarity.LEGENDARY, 200).get(Stat.MAGIC_FIND), 1e-6);

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setCollectionAmount("GOLD_INGOT", 100_000_000L); // 9 digits -> +135 Strength
        double xp200 = PetLeveling.getTotalXpForLevel(gdrag, Rarity.LEGENDARY, 200);

        // With Hephaestus Remedies (+100% Strength): (50 + 135) * 2 = 370 Strength
        PetStorage.PetRecord withHephaestus = new PetStorage.PetRecord(
                "gd1", "GOLDEN_DRAGON", "LEGENDARY", xp200, Optional.of("HEPHAESTUS_REMEDIES")
        );
        StatBlock statsHephaestus = PetStatCalculator.computePetStats(withHephaestus, profile);
        assertEquals(370.0, statsHephaestus.get(Stat.STRENGTH), 1e-6);

        // With Antique Remedies (+80% Strength): (50 + 135) * 1.8 = 333 Strength
        PetStorage.PetRecord withAntique = withHephaestus.withHeldItem(Optional.of("ANTIQUE_REMEDIES"));
        assertEquals(333.0, PetStatCalculator.computePetStats(withAntique, profile).get(Stat.STRENGTH), 1e-6);

        // With Hephaestus Relic (+50% all stats): Str 185 * 1.5 = 277.5, AS 50 * 1.5 = 75
        PetStorage.PetRecord withRelic = withHephaestus.withHeldItem(Optional.of("HEPHAESTUS_RELIC"));
        StatBlock statsRelic = PetStatCalculator.computePetStats(withRelic, profile);
        assertEquals(277.5, statsRelic.get(Stat.STRENGTH), 1e-6);
        assertEquals(75.0, statsRelic.get(Stat.BONUS_ATTACK_SPEED), 1e-6);
    }

    @Test
    void miningAndUtilityPetItemsAndTierBoostBehaveAccurately() {
        PetType scatha = PetRegistry.get("SCATHA");
        double xp100 = PetLeveling.getTotalXpForLevel(scatha, Rarity.LEGENDARY, 100);
        PetStorage.PetRecord scathaQuickClaw = new PetStorage.PetRecord(
                "sc1", "SCATHA", "LEGENDARY", xp100, Optional.of("PET_ITEM_QUICK_CLAW")
        );
        StatBlock stats = PetStatCalculator.computePetStats(scathaQuickClaw, null);
        // Base 100 Speed, 125 Fortune + Quick Claw (+50 Speed, +50 Fortune at Lvl 100)
        assertEquals(150.0, stats.get(Stat.MINING_SPEED), 1e-6);
        assertEquals(175.0, stats.get(Stat.MINING_FORTUNE), 1e-6);

        PetStorage.PetRecord withCollar = scathaQuickClaw.withHeldItem(Optional.of("BEJEWELED_COLLAR"));
        StatBlock collarStats = PetStatCalculator.computePetStats(withCollar, null);
        assertEquals(125.0, collarStats.get(Stat.MINING_SPEED), 1e-6);
        assertEquals(135.0, collarStats.get(Stat.MINING_FORTUNE), 1e-6);

        // Tier Boost upgrades EPIC -> LEGENDARY, but caps at LEGENDARY and never upgrades SPECIAL
        PetStorage.PetRecord epicEdrag = new PetStorage.PetRecord(
                "ed1", "ENDER_DRAGON", "EPIC", 0.0, Optional.of("PET_ITEM_TIER_BOOST")
        );
        assertEquals(Rarity.LEGENDARY, PetStatCalculator.computeEffectiveRarity(epicEdrag));

        PetStorage.PetRecord legEdrag = epicEdrag.withRarity("LEGENDARY");
        assertEquals(Rarity.LEGENDARY, PetStatCalculator.computeEffectiveRarity(legEdrag));

        PetStorage.PetRecord specialPhoenix = new PetStorage.PetRecord(
                "ph1", "PHOENIX", "SPECIAL", 0.0, Optional.of("PET_ITEM_TIER_BOOST")
        );
        assertEquals(Rarity.SPECIAL, PetStatCalculator.computeEffectiveRarity(specialPhoenix));

        // Pet Growth items
        assertEquals(60.0, PetItemRegistry.get("HEPHAESTUS_URN").flatStats().get(Stat.PET_GROWTH), 1e-6);
        assertEquals(30.0, PetItemRegistry.get("CRETAN_URN").flatStats().get(Stat.PET_GROWTH), 1e-6);
        assertEquals(20.0, PetItemRegistry.get("HEPHAESTUS_SHELMET").flatStats().get(Stat.TRUE_DEFENSE), 1e-6);
        assertTrue(PetItemRegistry.get("HEPHAESTUS_SHELMET").isKnockbackImmune());
        assertTrue(PetItemRegistry.get("DWARF_TURTLE_SHELMET").isKnockbackImmune());
    }

    @Test
    void petScoreExcludesSpecialAndCountsMaxLevelBonus() {
        PetStorage storage = PetStorage.empty();
        // Legendary Lvl 100 Enderman = 5 + 1 = 6
        PetType enderman = PetRegistry.get("ENDERMAN");
        storage.addPet(new PetStorage.PetRecord("e1", "ENDERMAN", "LEGENDARY",
                PetLeveling.getTotalXpForLevel(enderman, Rarity.LEGENDARY, 100), Optional.empty()));
        // Duplicate Common Enderman should NOT add extra points
        storage.addPet(new PetStorage.PetRecord("e2", "ENDERMAN", "COMMON", 0.0, Optional.empty()));
        // Legendary Lvl 100 Ender Dragon = 5 + 1 = 6 -> Total 12 (threshold 10 -> +1 Magic Find)
        PetType edrag = PetRegistry.get("ENDER_DRAGON");
        storage.addPet(new PetStorage.PetRecord("ed", "ENDER_DRAGON", "LEGENDARY",
                PetLeveling.getTotalXpForLevel(edrag, Rarity.LEGENDARY, 100), Optional.empty()));
        // Special / Very Special Phoenix = 0 points
        storage.addPet(new PetStorage.PetRecord("ph", "PHOENIX", "VERY_SPECIAL", 0.0, Optional.empty()));

        int score = PetScore.compute(storage);
        assertEquals(12, score);
        assertEquals(1, PetScore.computeMagicFind(score));
        assertFalse(PetItemStackHelper.isPetItemStack(ItemStack.EMPTY));
    }

    @Test
    void petItemStackHelperRoundTripsCleanly() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        PetStorage.PetRecord original = new PetStorage.PetRecord(
                "uuid-123", "SCATHA", "COMMON", 42_500.0, Optional.of("BEJEWELED_COLLAR"), true, 0
        );
        ItemStack stack = PetItemStackHelper.toItemStack(original, profile);
        assertTrue(PetItemStackHelper.isPetItemStack(stack));

        PetStorage.PetRecord decoded = PetItemStackHelper.fromItemStack(stack);
        assertNotNull(decoded);
        assertEquals("uuid-123", decoded.id());
        assertEquals("SCATHA", decoded.petTypeId());
        assertEquals("COMMON", decoded.rarity());
        assertEquals(42_500.0, decoded.xp(), 1e-6);
        assertEquals(Optional.of("BEJEWELED_COLLAR"), decoded.heldItemId());
        assertTrue(decoded.favorite());
    }
}
