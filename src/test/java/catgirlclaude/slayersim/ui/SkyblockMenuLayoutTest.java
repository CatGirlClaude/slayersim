package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockMenuLayoutTest {

    @Test
    void skyblockMenuSlotIndicesMatchPlanLayout() {
        assertEquals(13, SkyblockMenuGui.SLOT_PROFILE);
        assertEquals(16, SkyblockMenuGui.SLOT_CHOCOLATE_FACTORY);

        assertEquals(19, SkyblockMenuGui.SLOT_SKILLS);
        assertEquals(20, SkyblockMenuGui.SLOT_COLLECTIONS);
        assertEquals(21, SkyblockMenuGui.SLOT_RECIPE_BOOK);
        assertEquals(22, SkyblockMenuGui.SLOT_SKYBLOCK_LEVEL);
        assertEquals(23, SkyblockMenuGui.SLOT_QUEST_LOG);
        assertEquals(24, SkyblockMenuGui.SLOT_CALENDAR);
        assertEquals(25, SkyblockMenuGui.SLOT_STORAGE);

        assertEquals(29, SkyblockMenuGui.SLOT_BAGS);
        assertEquals(30, SkyblockMenuGui.SLOT_PETS);
        assertEquals(31, SkyblockMenuGui.SLOT_CRAFTING_TABLE);
        assertEquals(32, SkyblockMenuGui.SLOT_LOADOUTS);
        assertEquals(33, SkyblockMenuGui.SLOT_BANK);

        assertEquals(47, SkyblockMenuGui.SLOT_PRIVATE_ISLAND);
        assertEquals(48, SkyblockMenuGui.SLOT_PROFILES);
        assertEquals(49, SkyblockMenuGui.SLOT_CLOSE);
        assertEquals(50, SkyblockMenuGui.SLOT_SETTINGS);
        assertEquals(51, SkyblockMenuGui.SLOT_BOOSTER_COOKIE);

        Set<Integer> allSlots = Set.of(
                SkyblockMenuGui.SLOT_PROFILE,
                SkyblockMenuGui.SLOT_CHOCOLATE_FACTORY,
                SkyblockMenuGui.SLOT_SKILLS,
                SkyblockMenuGui.SLOT_COLLECTIONS,
                SkyblockMenuGui.SLOT_RECIPE_BOOK,
                SkyblockMenuGui.SLOT_SKYBLOCK_LEVEL,
                SkyblockMenuGui.SLOT_QUEST_LOG,
                SkyblockMenuGui.SLOT_CALENDAR,
                SkyblockMenuGui.SLOT_STORAGE,
                SkyblockMenuGui.SLOT_BAGS,
                SkyblockMenuGui.SLOT_PETS,
                SkyblockMenuGui.SLOT_CRAFTING_TABLE,
                SkyblockMenuGui.SLOT_LOADOUTS,
                SkyblockMenuGui.SLOT_BANK,
                SkyblockMenuGui.SLOT_PRIVATE_ISLAND,
                SkyblockMenuGui.SLOT_PROFILES,
                SkyblockMenuGui.SLOT_CLOSE,
                SkyblockMenuGui.SLOT_SETTINGS,
                SkyblockMenuGui.SLOT_BOOSTER_COOKIE
        );
        assertEquals(19, allSlots.size());
        for (int slot : allSlots) {
            int row = slot / 9;
            assertTrue(row != 0 && row != 4, "Row 0 and Row 4 must remain empty filler panes, found slot " + slot);
        }
    }

    @Test
    void skyblockLevelAndStackCountScaleProperly() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(0, SkyblockMenuGui.computeSkyblockXp(profile));
        assertEquals(0, SkyblockMenuGui.computeSkyblockLevel(profile));
        assertEquals(1, SkyblockMenuGui.levelStackCount(0));

        // Combat 60 (10*5 + 15*10 + 25*20 + 10*30 = 1000 XP) + Slayer 9 x2 (345*2 = 690 XP) = 1690 XP -> Level 16
        profile.setCombatXp(CombatXpManager.getXpForLevel(CombatXpManager.MAX_LEVEL));
        profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(9));
        profile.setSlayerXp(SlayerType.BLAZE, SlayerType.BLAZE.getXpForLevel(9));
        assertEquals(1690, SkyblockMenuGui.computeSkyblockXp(profile));
        assertEquals(16, SkyblockMenuGui.computeSkyblockLevel(profile));
        assertEquals(16, SkyblockMenuGui.levelStackCount(16));
        assertEquals(99, SkyblockMenuGui.levelStackCount(250));
    }

    @Test
    void encodeSkinTextureBase64ProducesValidMojangTexturePayload() {
        String encoded = MenuIcons.encodeSkinTextureBase64(MenuIcons.TEX_GLOBE);
        String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        assertEquals(
                "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + MenuIcons.TEX_GLOBE + "\"}}}",
                decoded
        );
    }
}
