package catgirlclaude.slayersim.data;

import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import com.mojang.serialization.JsonOps;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StashStorageTest {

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
    void plainMaterialVsCustomizedStackRouting() {
        SkyblockProfile profile = SkyblockProfile.createDefault();

        ItemStack plainMaterial = new ItemStack(Items.ENDER_PEARL, 16);
        assertTrue(StashManager.isMaterialStashEligible(plainMaterial));
        assertEquals(16L, StashManager.stashInto(profile, plainMaterial));
        assertEquals(16L, profile.getStashStorage().getMaterialCount("ENDER_PEARL"));
        assertEquals(0, profile.getStashStorage().itemEntryCount());

        ItemStack customizedWeapon = ItemRegistry.createStack("ASPECT_OF_THE_VOID");
        assertFalse(customizedWeapon.isEmpty());
        assertFalse(StashManager.isMaterialStashEligible(customizedWeapon));
        assertEquals(1L, StashManager.stashInto(profile, customizedWeapon));
        assertEquals(1, profile.getStashStorage().itemEntryCount());

        ItemStack recombMaterial = ItemRegistry.createStack("ENDER_PEARL");
        if (!recombMaterial.isEmpty()) {
            ItemData baseData = ItemData.readFrom(recombMaterial);
            assertNotNull(baseData);
            ItemData.writeTo(recombMaterial, baseData.toBuilder().recombobulated(true).build());
            assertFalse(StashManager.isMaterialStashEligible(recombMaterial));
            StashManager.stashInto(profile, recombMaterial);
            assertEquals(2, profile.getStashStorage().itemEntryCount());
        }
    }

    @Test
    void takeMaterialAndClearOperations() {
        StashStorage stash = new StashStorage(Map.of("ender_pearl", 100L), List.of());
        assertEquals(100L, stash.getMaterialCount("ENDER_PEARL"));
        assertEquals(64L, stash.takeMaterial("ENDER_PEARL", 64L));
        assertEquals(36L, stash.getMaterialCount("ENDER_PEARL"));
        assertEquals(36L, stash.takeMaterial("ENDER_PEARL", 64L));
        assertEquals(0L, stash.getMaterialCount("ENDER_PEARL"));
        assertTrue(stash.isEmpty());

        stash.addMaterial("COAL", 50L);
        assertEquals(50L, stash.clear());
        assertTrue(stash.isEmpty());
    }

    @Test
    void codecRoundTripPreservesMaterialsAndGodPotionTicks() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.getStashStorage().addMaterial("ENCHANTED_COAL", 250L);
        profile.getStashStorage().addItem(ItemRegistry.createStack("ASPECT_OF_THE_VOID"));
        profile.addGodPotionTicks(864_000L);

        var encoded = SkyblockProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile);
        assertTrue(encoded.result().isPresent(), () -> "Encode failed: " + encoded.error());

        var decoded = SkyblockProfile.CODEC.parse(JsonOps.INSTANCE, encoded.result().get());
        assertTrue(decoded.result().isPresent(), () -> "Decode failed: " + decoded.error());

        SkyblockProfile roundTripped = decoded.result().get();
        assertEquals(250L, roundTripped.getStashStorage().getMaterialCount("ENCHANTED_COAL"));
        assertEquals(1, roundTripped.getStashStorage().itemEntryCount());
        assertEquals(864_000L, roundTripped.getGodPotionRemainingTicks());
    }
}
