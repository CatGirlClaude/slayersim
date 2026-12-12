package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KatAndStorageTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void katUpgradeSpecsCoverAllPetsIncluding028CommonScatha() {
        assertNotNull(KatUpgradeRegistry.getUpgrade("SCATHA", Rarity.COMMON));
        assertNotNull(KatUpgradeRegistry.getUpgrade("SCATHA", Rarity.UNCOMMON));
        assertNotNull(KatUpgradeRegistry.getUpgrade("SCATHA", Rarity.RARE));
        assertNotNull(KatUpgradeRegistry.getUpgrade("SCATHA", Rarity.EPIC));

        assertNotNull(KatUpgradeRegistry.getUpgrade("ENDER_DRAGON", Rarity.EPIC));
        assertNotNull(KatUpgradeRegistry.getUpgrade("BLACK_CAT", Rarity.LEGENDARY));
        assertNotNull(KatUpgradeRegistry.getUpgrade("PHOENIX", Rarity.SPECIAL));
        assertNotNull(KatUpgradeRegistry.getUpgrade("BAL", Rarity.COMMON));
        assertNotNull(KatUpgradeRegistry.getUpgrade("GLACITE_GOLEM", Rarity.EPIC));
        assertNotNull(KatUpgradeRegistry.getUpgrade("ENDERMAN", Rarity.LEGENDARY));
        assertNotNull(KatUpgradeRegistry.getUpgrade("BLAZE", Rarity.EPIC));
    }

    @Test
    void katDiscountAndFlowerBouquetSkipTimeAccurately() {
        KatUpgradeRegistry.KatUpgradeSpec edragSpec = KatUpgradeRegistry.getUpgrade("ENDER_DRAGON", Rarity.EPIC);
        // Base 400,000,000 coins; Lvl 100 receives 30% discount -> 280,000,000 coins
        assertEquals(280_000_000L, edragSpec.discountedCoins(100));

        long started = 1_000_000_000_000L;
        long finishes = started + 10L * KatUpgradeRegistry.DAY_MS;
        PetStorage.PetRecord pet = new PetStorage.PetRecord("p1", "BAL", "EPIC", 10_000_000.0, Optional.empty());
        PetStorage.KatUpgrade upgrade = new PetStorage.KatUpgrade(pet, "LEGENDARY", started, finishes, 10L * KatUpgradeRegistry.DAY_MS);

        assertFalse(upgrade.isComplete(started));
        assertEquals(10L * KatUpgradeRegistry.DAY_MS, upgrade.remainingMs(started));

        // 1 Kat Flower skips 1 real-life day
        upgrade = upgrade.skipMs(KatUpgradeRegistry.KAT_FLOWER_SKIP_MS);
        assertEquals(9L * KatUpgradeRegistry.DAY_MS, upgrade.remainingMs(started));

        // 1 Kat Bouquet skips 5 real-life days
        upgrade = upgrade.skipMs(KatUpgradeRegistry.KAT_BOUQUET_SKIP_MS);
        assertEquals(4L * KatUpgradeRegistry.DAY_MS, upgrade.remainingMs(started));

        // Another Bouquet finishes it early
        upgrade = upgrade.skipMs(KatUpgradeRegistry.KAT_BOUQUET_SKIP_MS);
        assertTrue(upgrade.isComplete(started));
        assertEquals(0L, upgrade.remainingMs(started));
    }

    @Test
    void petStorageCodecRoundTripsAllFieldsAndKatUpgrade() {
        PetStorage.PetRecord p1 = new PetStorage.PetRecord("p1", "GOLDEN_DRAGON", "LEGENDARY", 214_023_230.0,
                Optional.of("HEPHAESTUS_REMEDIES"), true, 0);
        PetStorage.PetRecord p2 = new PetStorage.PetRecord("p2", "SCATHA", "COMMON", 50_000.0,
                Optional.empty(), false, 0);
        PetStorage.KatUpgrade kat = new PetStorage.KatUpgrade(p2, "UNCOMMON", 1000L, 3601000L, 3600000L);

        PetStorage storage = new PetStorage(
                List.of(p1),
                Optional.of("p1"),
                List.of("p1"),
                56,
                PetStorage.PetVisibilityMode.ONLY_YOUR_PET,
                false,
                Optional.of(kat)
        );

        Tag encoded = PetStorage.CODEC.encodeStart(NbtOps.INSTANCE, storage).getOrThrow();
        PetStorage decoded = PetStorage.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();

        assertEquals(1, decoded.getOwnedPets().size());
        assertTrue(decoded.getOwnedPets().getFirst().favorite());
        assertEquals(Optional.of("p1"), decoded.getActivePetId());
        assertEquals(List.of("p1"), decoded.getExpSharePetIds());
        assertEquals(56, decoded.getMaxPetSlots());
        assertEquals(PetStorage.PetVisibilityMode.ONLY_YOUR_PET, decoded.getVisibilityMode());
        assertFalse(decoded.isShowNametags());
        assertTrue(decoded.getActiveKatUpgrade().isPresent());
        assertEquals("UNCOMMON", decoded.getActiveKatUpgrade().get().targetRarity());
    }
}
