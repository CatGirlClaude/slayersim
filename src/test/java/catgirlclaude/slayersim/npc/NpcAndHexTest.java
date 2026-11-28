package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules.HexAction;
import catgirlclaude.slayersim.world.IslandId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NpcAndHexTest {

    @Test
    void npcDefaultsRegisterCoreHubNpcsWithSkinsAndHandlers() {
        NpcManager.registerDefaults();
        assertTrue(NpcManager.all().size() >= 4);

        for (String id : new String[]{"centauri", "hex", "maxwell", "maddox", "jax"}) {
            SkyblockNpc npc = NpcManager.get(id);
            assertNotNull(npc, "Missing default NPC: " + id);
            assertEquals(IslandId.HUB, npc.island());
            assertFalse(npc.skinTextureHash().isBlank());
            assertNotNull(npc.onInteract());
        }
    }

    @Test
    void hexUpgradeRulesRespectFreeHexModeAndPurseCosts() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertTrue(profile.isFreeHexMode());
        assertEquals(0.0, HexUpgradeRules.getCost(profile, HexAction.RECOMBOBULATE), 1e-6);
        assertTrue(HexUpgradeRules.canApply(profile, HexAction.MAX_OUT));
        assertTrue(HexUpgradeRules.tryCharge(profile, HexAction.REFORGE));
        assertEquals(0.0, profile.getPurse(), 1e-6);

        profile.setFreeHexMode(false);
        assertEquals(5_000_000.0, HexUpgradeRules.getCost(profile, HexAction.RECOMBOBULATE), 1e-6);
        assertFalse(HexUpgradeRules.canApply(profile, HexAction.MAX_OUT));
        assertFalse(HexUpgradeRules.tryCharge(profile, HexAction.REFORGE));

        profile.setPurse(10_000.0);
        assertTrue(HexUpgradeRules.tryCharge(profile, HexAction.REFORGE));
        assertEquals(5_000.0, profile.getPurse(), 1e-6);
        assertFalse(HexUpgradeRules.tryCharge(profile, HexAction.ENCHANT));
        assertEquals(5_000.0, profile.getPurse(), 1e-6);
    }
}
