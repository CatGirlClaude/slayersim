package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.ui.menu.CraftingGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftingGuiTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
        RecipeRegistry.loadDefaults();
    }

    @Test
    void canTakeOntoCursorAndMergeHandleEmptyStackableOverflowAndUnstackable() {
        SkyblockItem seedsItem = ItemRegistry.get("SEEDS");
        SkyblockItem enchSeedsItem = ItemRegistry.get("ENCHANTED_SEEDS");
        SkyblockItem jujuItem = ItemRegistry.get("JUJU_SHORTBOW");
        assertNotNull(seedsItem);
        assertNotNull(enchSeedsItem);
        assertNotNull(jujuItem);

        ItemStack producedFive = enchSeedsItem.createItemStack();
        producedFive.setCount(5);

        assertFalse(CraftingGui.canTakeOntoCursor(ItemStack.EMPTY, ItemStack.EMPTY));
        assertFalse(CraftingGui.canTakeOntoCursor(ItemStack.EMPTY, null));
        assertTrue(CraftingGui.canTakeOntoCursor(ItemStack.EMPTY, producedFive));

        ItemStack fromEmpty = CraftingGui.mergeOntoCursor(ItemStack.EMPTY, producedFive);
        assertEquals(5, fromEmpty.getCount());
        assertTrue(ItemStack.isSameItemSameComponents(producedFive, fromEmpty));

        ItemStack carriedTen = enchSeedsItem.createItemStack();
        carriedTen.setCount(10);
        assertTrue(CraftingGui.canTakeOntoCursor(carriedTen, producedFive));

        ItemStack merged = CraftingGui.mergeOntoCursor(carriedTen, producedFive);
        assertEquals(15, merged.getCount());
        assertEquals(10, carriedTen.getCount(), "mergeOntoCursor must not mutate the input carried stack");

        ItemStack carriedSixty = enchSeedsItem.createItemStack();
        carriedSixty.setCount(60);
        assertFalse(CraftingGui.canTakeOntoCursor(carriedSixty, producedFive));

        ItemStack otherItem = seedsItem.createItemStack();
        assertFalse(CraftingGui.canTakeOntoCursor(otherItem, producedFive));

        ItemStack jujuA = jujuItem.createItemStack();
        ItemStack jujuB = jujuItem.createItemStack();
        assertTrue(CraftingGui.canTakeOntoCursor(ItemStack.EMPTY, jujuA));
        assertFalse(CraftingGui.canTakeOntoCursor(jujuA, jujuB));
    }

    @Test
    void isValidOutputSwapSlotProtectsMenuStarAndAcceptsHotbarAndOffhand() {
        for (int slot = 0; slot < SkyblockMenuItem.HOTBAR_SLOT; slot++) {
            assertTrue(CraftingGui.isValidOutputSwapSlot(slot), "Hotbar slot " + slot + " should allow swap");
        }
        assertFalse(CraftingGui.isValidOutputSwapSlot(SkyblockMenuItem.HOTBAR_SLOT));
        assertTrue(CraftingGui.isValidOutputSwapSlot(Inventory.SLOT_OFFHAND));
        assertFalse(CraftingGui.isValidOutputSwapSlot(-1));
        assertFalse(CraftingGui.isValidOutputSwapSlot(9));
        assertFalse(CraftingGui.isValidOutputSwapSlot(35));
    }

    @Test
    void inputClassificationFiltersDragDoubleClickAndClone() {
        assertTrue(CraftingGui.isOutputCraftInput(ContainerInput.PICKUP));
        assertTrue(CraftingGui.isOutputCraftInput(ContainerInput.QUICK_MOVE));
        assertTrue(CraftingGui.isOutputCraftInput(ContainerInput.SWAP));
        assertTrue(CraftingGui.isOutputCraftInput(ContainerInput.THROW));
        assertFalse(CraftingGui.isOutputCraftInput(ContainerInput.QUICK_CRAFT));
        assertFalse(CraftingGui.isOutputCraftInput(ContainerInput.PICKUP_ALL));
        assertFalse(CraftingGui.isOutputCraftInput(ContainerInput.CLONE));
        assertFalse(CraftingGui.isOutputCraftInput(null));

        assertTrue(CraftingGui.isNavigationButtonInput(ContainerInput.PICKUP));
        assertTrue(CraftingGui.isNavigationButtonInput(ContainerInput.QUICK_MOVE));
        assertFalse(CraftingGui.isNavigationButtonInput(ContainerInput.SWAP));
        assertFalse(CraftingGui.isNavigationButtonInput(ContainerInput.THROW));
        assertFalse(CraftingGui.isNavigationButtonInput(ContainerInput.QUICK_CRAFT));
        assertFalse(CraftingGui.isNavigationButtonInput(ContainerInput.PICKUP_ALL));
        assertFalse(CraftingGui.isNavigationButtonInput(ContainerInput.CLONE));
        assertFalse(CraftingGui.isNavigationButtonInput(null));
    }

    @Test
    void clampQuickCraftCountCapsStackableAndNonStackableRecipes() {
        SkyblockRecipe enchSeeds = RecipeRegistry.getPrimaryByOutputItem("ENCHANTED_SEEDS");
        SkyblockRecipe juju = RecipeRegistry.getPrimaryByOutputItem("JUJU_SHORTBOW");
        assertNotNull(enchSeeds);
        assertNotNull(juju);

        assertEquals(64, CraftingGui.clampQuickCraftCount(enchSeeds, 100, 80));
        assertEquals(5, CraftingGui.clampQuickCraftCount(enchSeeds, 5, 80));
        assertEquals(1, CraftingGui.clampQuickCraftCount(juju, 10, 10));
        assertEquals(0, CraftingGui.clampQuickCraftCount(enchSeeds, 1, 0));
        assertEquals(0, CraftingGui.clampQuickCraftCount(null, 1, 10));
    }
}
