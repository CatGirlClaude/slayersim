package catgirlclaude.slayersim.combat;

import catgirlclaude.slayersim.items.AbilityDispatcher;
import catgirlclaude.slayersim.items.InteractionGuards;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.armor.FinalDestinationArmorItem;
import catgirlclaude.slayersim.items.utility.WandOfAtonementItem;
import catgirlclaude.slayersim.items.weapons.AspectOfTheVoidItem;
import catgirlclaude.slayersim.items.weapons.AtomsplitKatanaItem;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShortbowAndAbilityInteractionTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    private static ItemDef defFor(String skyblockId) {
        SkyblockItem item = ItemRegistry.get(skyblockId);
        assertNotNull(item, "Expected registered item: " + skyblockId);
        return new ItemDef(item, item.createDefaultData());
    }

    @Test
    void consumeInteractionResultConsumesWithoutSwingingHand() {
        assertTrue(InteractionResult.CONSUME.consumesAction());
        assertEquals(InteractionResult.SwingSource.NONE, InteractionResult.CONSUME.swingSource());
        assertEquals(InteractionResult.SwingSource.SERVER, InteractionResult.SUCCESS_SERVER.swingSource());
    }

    @Test
    void rightClickAbilityDetectionMatchesSkyblockItems() {
        ItemDef aotv = defFor(AspectOfTheVoidItem.ID);
        ItemDef atomsplit = defFor(AtomsplitKatanaItem.ID);
        ItemDef wand = defFor(WandOfAtonementItem.ID);
        ItemDef juju = defFor(JujuShortbowItem.ID);
        ItemDef armor = defFor(FinalDestinationArmorItem.helmet().getSkyblockId());

        assertTrue(AbilityDispatcher.hasRightClickAbility(aotv, false));
        assertTrue(AbilityDispatcher.hasRightClickAbility(aotv, true));
        assertTrue(AbilityDispatcher.hasRightClickAbility(atomsplit, false));
        assertTrue(AbilityDispatcher.hasRightClickAbility(atomsplit, true));
        assertTrue(AbilityDispatcher.hasRightClickAbility(wand, false));
        assertTrue(AbilityDispatcher.hasRightClickAbility(wand, true));

        assertFalse(AbilityDispatcher.hasRightClickAbility(juju, false));
        assertFalse(AbilityDispatcher.hasRightClickAbility(armor, false));
        assertFalse(AbilityDispatcher.hasRightClickAbility((ItemDef) null, false));
        assertFalse(AbilityDispatcher.hasRightClickAbility(ItemStack.EMPTY, false));
    }

    @Test
    void shortbowDetectionAndSwingSuppressionWorkPerTick() {
        assertTrue(ShortbowManager.isShortbow(defFor(JujuShortbowItem.ID)));
        assertFalse(ShortbowManager.isShortbow(defFor(AspectOfTheVoidItem.ID)));
        assertFalse(ShortbowManager.isShortbow(defFor(WandOfAtonementItem.ID)));
        assertFalse(ShortbowManager.isShortbow((ItemDef) null));
        assertFalse(ShortbowManager.isShortbow(ItemStack.EMPTY));

        assertFalse(ShortbowManager.isTickSuppressed(null, 100L));
        assertTrue(ShortbowManager.isTickSuppressed(100L, 100L));
        assertFalse(ShortbowManager.isTickSuppressed(100L, 101L));
    }

    @Test
    void interactionGuardsAllowInteractiveBlocksAndIgnoreTerrain() {
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.CHEST));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.ENDER_CHEST));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.CRAFTING_TABLE));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.ANVIL));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.ENCHANTING_TABLE));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.OAK_DOOR));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.LEVER));
        assertTrue(InteractionGuards.isRightClickInteractiveBlock(Blocks.STONE_BUTTON));

        assertFalse(InteractionGuards.isRightClickInteractiveBlock(Blocks.GRASS_BLOCK));
        assertFalse(InteractionGuards.isRightClickInteractiveBlock(Blocks.DIRT));
        assertFalse(InteractionGuards.isRightClickInteractiveBlock(Blocks.STONE));
        assertFalse(InteractionGuards.isRightClickInteractiveBlock(Blocks.END_STONE));
        assertFalse(InteractionGuards.isRightClickInteractiveBlock(Blocks.OBSIDIAN));

        assertTrue(InteractionGuards.isLeftClickInteractiveBlock(Blocks.NOTE_BLOCK));
        assertTrue(InteractionGuards.isLeftClickInteractiveBlock(Blocks.BELL));
        assertTrue(InteractionGuards.isLeftClickInteractiveBlock(Blocks.DRAGON_EGG));
        assertTrue(InteractionGuards.isLeftClickInteractiveBlock(Blocks.FIRE));

        assertFalse(InteractionGuards.isLeftClickInteractiveBlock(Blocks.STONE));
        assertFalse(InteractionGuards.isLeftClickInteractiveBlock(Blocks.END_STONE));
        assertFalse(InteractionGuards.isLeftClickInteractiveBlock(Blocks.GRASS_BLOCK));
    }
}
