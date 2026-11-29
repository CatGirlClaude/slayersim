package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.npc.NpcManager.LookTarget;
import catgirlclaude.slayersim.npc.NpcManager.NpcRotation;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules.HexAction;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NpcAndHexTest {

    @Test
    void npcDefaultsRegisterCoreHubNpcsWithBundledSkinsAndHandlers() throws IOException {
        NpcManager.registerDefaults();
        assertTrue(NpcManager.all().size() >= 75, "Expected at least 75 Hub NPCs, got " + NpcManager.all().size());

        for (String id : new String[]{"centauri", "hex", "maxwell", "maddox", "jax"}) {
            SkyblockNpc npc = NpcManager.get(id);
            assertNotNull(npc, "Missing default NPC: " + id);
            PlayerModelType expectedModel = "maxwell".equals(id) ? PlayerModelType.SLIM : PlayerModelType.WIDE;
            assertEquals(expectedModel, npc.modelType(), "Unexpected model type for NPC: " + id);
        }

        for (String id : new String[]{
                "banker", "bazaar", "bazaar_agent", "auction_master", "auction_agent_north",
                "auction_agent_south", "bartender", "elizabeth", "clerk_seraphine",
                "mayor_diaz", "minister_diana", "mort", "ophelia", "malik",
                "wizard", "jacob", "anita", "kat", "bea", "builder", "weaponsmith"
        }) {
            assertNotNull(NpcManager.get(id), "Missing Hub placeholder NPC: " + id);
        }

        for (SkyblockNpc npc : NpcManager.all()) {
            assertEquals(IslandId.HUB, npc.island(), "Unexpected island for NPC: " + npc.id());
            assertNotNull(npc.onInteract(), "Missing handler for NPC: " + npc.id());
            assertNotNull(npc.modelType(), "Missing modelType for NPC: " + npc.id());

            Identifier asset = npc.skinTextureAsset();
            assertNotNull(asset, "Missing skin asset for NPC: " + npc.id());

            String resourcePath = "assets/" + asset.getNamespace() + "/textures/" + asset.getPath() + ".png";
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                assertNotNull(in, "Missing bundled skin PNG: " + resourcePath);
                BufferedImage img = ImageIO.read(in);
                assertNotNull(img, "Unreadable skin PNG: " + resourcePath);
                assertEquals(64, img.getWidth(), "Width mismatch for " + resourcePath);
                assertEquals(64, img.getHeight(), "Height mismatch for " + resourcePath);

                if ("centauri".equals(npc.id())) {
                    int hatCornerAlpha = (img.getRGB(32, 0) >>> 24) & 0xFF;
                    int leftLegAlpha = (img.getRGB(20, 52) >>> 24) & 0xFF;
                    assertEquals(0, hatCornerAlpha, "Centauri legacy hat corner should be transparent");
                    assertEquals(255, leftLegAlpha, "Centauri converted left leg pixel should be opaque");
                }
            }
        }
    }

    @Test
    void computeLookRotationMatchesMinecraftYawAndPitchConventions() {
        NpcRotation south = NpcManager.computeLookRotation(0.0, 1.62, 0.0, 0.0, 1.62, 4.0, -35.0f);
        assertEquals(0.0f, south.yaw(), 1e-3f);
        assertEquals(0.0f, south.pitch(), 1e-3f);

        NpcRotation west = NpcManager.computeLookRotation(0.0, 1.62, 0.0, -4.0, 1.62, 0.0, -35.0f);
        assertEquals(90.0f, west.yaw(), 1e-3f);
        assertEquals(0.0f, west.pitch(), 1e-3f);

        NpcRotation east = NpcManager.computeLookRotation(0.0, 1.62, 0.0, 4.0, 1.62, 0.0, -35.0f);
        assertEquals(-90.0f, east.yaw(), 1e-3f);
        assertEquals(0.0f, east.pitch(), 1e-3f);

        NpcRotation north = NpcManager.computeLookRotation(0.0, 1.62, 0.0, 0.0, 1.62, -4.0, -35.0f);
        assertEquals(180.0f, Math.abs(north.yaw()), 1e-3f);
        assertEquals(0.0f, north.pitch(), 1e-3f);

        NpcRotation lookUp = NpcManager.computeLookRotation(0.0, 1.62, 0.0, 0.0, 4.62, 3.0, 0.0f);
        assertEquals(-45.0f, lookUp.pitch(), 1e-3f);

        NpcRotation lookDown = NpcManager.computeLookRotation(0.0, 4.62, 0.0, 0.0, 1.62, 3.0, 0.0f);
        assertEquals(45.0f, lookDown.pitch(), 1e-3f);

        NpcRotation zeroHoriz = NpcManager.computeLookRotation(2.0, 1.62, 3.0, 2.0, 3.62, 3.0, 42.0f);
        assertEquals(42.0f, zeroHoriz.yaw(), 1e-3f);
        assertEquals(-90.0f, zeroHoriz.pitch(), 1e-3f);
    }

    @Test
    void computeTargetRotationSelectsNearestWithinFiveBlocksOrResetsToDefault() {
        double npcX = 0.0;
        double npcY = 77.0;
        double npcZ = 0.0;
        double npcEyeY = 78.62;
        float defaultYaw = -35.0f;

        NpcRotation noPlayers = NpcManager.computeTargetRotation(npcX, npcY, npcZ, npcEyeY, defaultYaw, List.of());
        assertEquals(defaultYaw, noPlayers.yaw(), 1e-3f);
        assertEquals(0.0f, noPlayers.pitch(), 1e-3f);

        NpcRotation outOfRange = NpcManager.computeTargetRotation(
                npcX, npcY, npcZ, npcEyeY, defaultYaw,
                List.of(new LookTarget(5.1, 77.0, 0.0, 78.62))
        );
        assertEquals(defaultYaw, outOfRange.yaw(), 1e-3f);
        assertEquals(0.0f, outOfRange.pitch(), 1e-3f);

        NpcRotation nearestPicked = NpcManager.computeTargetRotation(
                npcX, npcY, npcZ, npcEyeY, defaultYaw,
                List.of(
                        new LookTarget(4.5, 77.0, 0.0, 78.62),
                        new LookTarget(-2.0, 77.0, 0.0, 78.62)
                )
        );
        assertEquals(90.0f, nearestPicked.yaw(), 1e-3f);
        assertEquals(0.0f, nearestPicked.pitch(), 1e-3f);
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
