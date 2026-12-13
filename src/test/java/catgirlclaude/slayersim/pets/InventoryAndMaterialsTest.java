package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SackStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.InventoryHelper;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.PlayerMaterials;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItemUseGuard;
import catgirlclaude.slayersim.ui.menu.CatalogModel;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.PetsGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryAndMaterialsTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.AIR.builtInRegistryHolder().areComponentsBound()) {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS
                    .build(VanillaRegistries.createLookup())
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
        ItemRegistry.registerDefaults();
    }

    @Test
    void inventoryFitSimulationNeverAllowsOverflow() {
        assertFalse(InventoryHelper.canFitSimulated(0, 0, 1, 1));
        assertTrue(InventoryHelper.canFitSimulated(1, 0, 1, 1));
        assertFalse(InventoryHelper.canFitSimulated(0, 3, 4, 64));
        assertTrue(InventoryHelper.canFitSimulated(0, 4, 4, 64));
        assertTrue(InventoryHelper.canFitSimulated(1, 10, 74, 64));
        assertFalse(InventoryHelper.canFitSimulated(1, 10, 75, 64));
    }

    @Test
    void sackStorageAndProfileCodecRoundTrip() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        SackStorage sacks = profile.getSackStorage();
        assertEquals(64L, sacks.add("enchanted_blaze_powder", 64L));
        assertEquals(100L, sacks.add("ENCHANTED_BLAZE_POWDER", 36L));
        assertEquals(40L, sacks.remove("ENCHANTED_BLAZE_POWDER", 40L));
        assertEquals(60L, sacks.getCount("ENCHANTED_BLAZE_POWDER"));
        assertEquals(60L, sacks.remove("ENCHANTED_BLAZE_POWDER", 999L));
        assertEquals(0L, sacks.getCount("ENCHANTED_BLAZE_POWDER"));
        assertTrue(sacks.isEmpty());

        sacks.add("GEMSTONE_MIXTURE", 32L);
        Tag encoded = SkyblockProfile.CODEC.encodeStart(NbtOps.INSTANCE, profile).getOrThrow();
        SkyblockProfile decoded = SkyblockProfile.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertEquals(32L, decoded.getSackStorage().getCount("GEMSTONE_MIXTURE"));
    }

    @Test
    void playerMaterialsPlansSacksFirstThenInventoryAtomically() {
        // Enough combined (20 in sacks + 15 in inv >= 32 needed): consumes all 20 sacks + 12 inv
        PlayerMaterials.ConsumptionPlan combined = PlayerMaterials.planConsumption(32L, 20L, 15L);
        assertTrue(combined.satisfied());
        assertEquals(20L, combined.fromSacks());
        assertEquals(12L, combined.fromInventory());

        // Sacks alone satisfy all needed
        PlayerMaterials.ConsumptionPlan sacksOnly = PlayerMaterials.planConsumption(16L, 50L, 0L);
        assertTrue(sacksOnly.satisfied());
        assertEquals(16L, sacksOnly.fromSacks());
        assertEquals(0L, sacksOnly.fromInventory());

        // Insufficient combined
        PlayerMaterials.ConsumptionPlan insufficient = PlayerMaterials.planConsumption(32L, 10L, 21L);
        assertFalse(insufficient.satisfied());
        assertEquals(0L, insufficient.fromSacks());
        assertEquals(0L, insufficient.fromInventory());
    }

    @Test
    void catalogPetsCategoryIncludesPetItemsAndKatFlowers() {
        assertEquals(CatalogModel.CatalogCategory.PETS, CatalogModel.classify(ItemRegistry.get("BEJEWELED_COLLAR")));
        assertEquals(CatalogModel.CatalogCategory.PETS, CatalogModel.classify(ItemRegistry.get("HEPHAESTUS_RELIC")));
        assertEquals(CatalogModel.CatalogCategory.PETS, CatalogModel.classify(ItemRegistry.get("KAT_FLOWER")));
        assertEquals(CatalogModel.CatalogCategory.PETS, CatalogModel.classify(ItemRegistry.get("KAT_BOUQUET")));

        // Pet Items still block head block placement in vanilla use-on
        ItemDef collarDef = ItemRegistry.resolve(ItemRegistry.createStack("BEJEWELED_COLLAR"));
        assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(collarDef));
    }

    @Test
    void skyblockMenuSelectedPetPreviewMatchesAllThreeScenarios() {
        // Scenario 1: Max level pet -> no [Lvl N], MAX LEVEL, dark-gray arrow + total XP
        PetType blackCat = PetRegistry.get("BLACK_CAT");
        double maxXp = 96_690_204.0;
        PetStorage.PetRecord maxed = new PetStorage.PetRecord("bc", "BLACK_CAT", "MYTHIC", maxXp, Optional.empty());
        List<Component> maxedLore = SkyblockMenuGui.buildSelectedPetLore(Optional.of(maxed));
        List<String> maxedStrings = maxedLore.stream().map(Component::getString).toList();
        assertTrue(maxedStrings.contains("Selected pet: Black Cat"), "Expected no [Lvl N]: " + maxedStrings);
        assertFalse(maxedStrings.stream().anyMatch(s -> s.contains("[Lvl")), "Must not include [Lvl N]: " + maxedStrings);
        assertTrue(maxedStrings.contains("MAX LEVEL"));
        assertTrue(maxedStrings.stream().anyMatch(s -> s.contains("96,690,204 XP") && s.contains("\u25B8")),
                "Expected small triangle + formatted XP: " + maxedStrings);

        // Scenario 2: No pet selected -> Selected pet: None
        List<Component> noneLore = SkyblockMenuGui.buildSelectedPetLore(Optional.empty());
        List<String> noneStrings = noneLore.stream().map(Component::getString).toList();
        assertTrue(noneStrings.contains("Selected pet: None"));

        // Scenario 3: Leveling up pet -> no [Lvl N], Progress to Level X: Y.Y% + bar on next line
        double partialXp = PetLeveling.getTotalXpForLevel(blackCat, Rarity.MYTHIC, 50) + 12_345.0;
        PetStorage.PetRecord leveling = new PetStorage.PetRecord("bc2", "BLACK_CAT", "MYTHIC", partialXp, Optional.empty());
        List<Component> levelingLore = SkyblockMenuGui.buildSelectedPetLore(Optional.of(leveling));
        List<String> levelingStrings = levelingLore.stream().map(Component::getString).toList();
        assertTrue(levelingStrings.contains("Selected pet: Black Cat"), "Expected no [Lvl N]: " + levelingStrings);
        int progressIdx = -1;
        for (int i = 0; i < levelingStrings.size(); i++) {
            if (levelingStrings.get(i).startsWith("Progress to Level 51: ")) {
                progressIdx = i;
                break;
            }
        }
        assertTrue(progressIdx >= 0 && progressIdx + 1 < levelingStrings.size(),
                "Expected Progress to Level line followed by bar: " + levelingStrings);
        assertTrue(levelingStrings.get(progressIdx + 1).contains("/"),
                "Expected XP ratio trailing the progress bar: " + levelingStrings);
        assertTrue(levelingLore.get(progressIdx + 1).getSiblings().stream()
                        .anyMatch(c -> Boolean.TRUE.equals(c.getStyle().isStrikethrough())),
                "Expected strikethrough SkyBlock progress bar below Progress line");
    }

    @Test
    void goldenDragonEggTextureAndEquippableRemovalWork() {
        PetType gdrag = PetRegistry.get("GOLDEN_DRAGON");
        assertEquals(MenuIcons.TEX_PET_GOLDEN_DRAGON_EGG, gdrag.textureHashForLevel(1));
        assertEquals(MenuIcons.TEX_PET_GOLDEN_DRAGON_EGG, gdrag.textureHashForLevel(100));
        assertEquals(MenuIcons.TEX_PET_GOLDEN_DRAGON, gdrag.textureHashForLevel(101));
        assertEquals(MenuIcons.TEX_PET_GOLDEN_DRAGON, gdrag.textureHashForLevel(200));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        PetStorage.PetRecord egg = new PetStorage.PetRecord("gd_egg", "GOLDEN_DRAGON", "LEGENDARY", 0.0, Optional.empty());
        ItemStack petItem = PetItemStackHelper.toItemStack(egg, profile);
        assertNull(petItem.get(DataComponents.EQUIPPABLE),
                "Converted Pet Item heads must not carry EQUIPPABLE component");
        assertTrue(SkyblockItemUseGuard.blocksVanillaUseOn(petItem),
                "Converted Pet Item heads must still block ground placement");
    }

    @Test
    void addingDuplicateIdPetNeverVoidsExistingPetAndPetItemsAreSingleStack() {
        PetStorage storage = PetStorage.empty();
        PetStorage.PetRecord first = new PetStorage.PetRecord("dup-id", "ENDER_DRAGON", "LEGENDARY", 10_000.0, Optional.empty());
        PetStorage.PetRecord second = new PetStorage.PetRecord("dup-id", "GOLDEN_DRAGON", "LEGENDARY", 20_000.0, Optional.empty());

        assertTrue(storage.addPet(first));
        assertTrue(storage.addPet(second));
        assertEquals(2, storage.getOwnedPets().size(), "Duplicate pet ID on addPet must mint a new ID instead of overwriting");
        assertEquals("ENDER_DRAGON", storage.getOwnedPets().get(0).petTypeId());
        assertEquals("GOLDEN_DRAGON", storage.getOwnedPets().get(1).petTypeId());
        assertFalse(storage.getOwnedPets().get(0).id().equals(storage.getOwnedPets().get(1).id()));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        ItemStack petStack = PetItemStackHelper.toItemStack(first, profile);
        assertEquals(1, petStack.getMaxStackSize(), "Converted Pet Items must not stack together");
    }

    @Test
    void petsGuiSearchFilterResetsWhenMenuCloses() {
        UUID playerId = UUID.randomUUID();
        PetsGui.setSearchQuery(playerId, "dragon");
        assertEquals("dragon", PetsGui.getSearchQuery(playerId));

        PetsGui.onMenuClosed(playerId);
        assertEquals("", PetsGui.getSearchQuery(playerId));
    }
}
