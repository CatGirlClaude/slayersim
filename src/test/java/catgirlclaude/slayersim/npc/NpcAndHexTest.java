package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.npc.NpcManager.LookTarget;
import catgirlclaude.slayersim.npc.NpcManager.NpcRotation;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules.HexAction;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.PlayerModelType;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
        assertEquals(0.0, HexUpgradeRules.getBasicReforgeCost(profile), 1e-6);
        assertEquals(0.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.EPIC), 1e-6);
        assertTrue(HexUpgradeRules.canApply(profile, HexAction.MAX_OUT));
        assertTrue(HexUpgradeRules.tryCharge(profile, HexAction.REFORGE));
        assertEquals(0.0, profile.getPurse(), 1e-6);

        profile.setFreeHexMode(false);
        assertEquals(5_000_000.0, HexUpgradeRules.getCost(profile, HexAction.RECOMBOBULATE), 1e-6);
        assertEquals(500.0, HexUpgradeRules.getBasicReforgeCost(profile), 1e-6);
        assertEquals(5_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.COMMON), 1e-6);
        assertEquals(25_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.UNCOMMON), 1e-6);
        assertEquals(100_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.RARE), 1e-6);
        assertEquals(250_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.EPIC), 1e-6);
        assertEquals(500_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.LEGENDARY), 1e-6);
        assertEquals(1_000_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.MYTHIC), 1e-6);
        assertEquals(2_000_000.0, HexUpgradeRules.getReforgeStoneApplyCost(profile, Rarity.DIVINE), 1e-6);
        assertFalse(HexUpgradeRules.canApply(profile, HexAction.MAX_OUT));
        assertFalse(HexUpgradeRules.tryCharge(profile, HexAction.REFORGE));

        profile.setPurse(10_000.0);
        assertTrue(HexUpgradeRules.tryCharge(profile, HexAction.REFORGE));
        assertEquals(9_500.0, profile.getPurse(), 1e-6);
        assertFalse(HexUpgradeRules.tryCharge(profile, HexAction.ENCHANT));
        assertEquals(9_500.0, profile.getPurse(), 1e-6);

        // Reforge Stone charge uses stone rarity (Dragon Claw = RARE -> 100k) when stone is owned
        profile.setPurse(150_000.0);
        assertTrue(HexUpgradeRules.tryChargeReforgeStone(profile, Reforge.FABLED, true));
        assertEquals(50_000.0, profile.getPurse(), 1e-6);
        assertFalse(HexUpgradeRules.tryChargeReforgeStone(profile, Reforge.FABLED, true));
        assertEquals(50_000.0, profile.getPurse(), 1e-6);
    }

    @Test
    void npcNametagConfigurationTargets32BlocksAndStacksBottomUp() {
        assertEquals(32.0, NpcManager.NAMETAG_VIEW_RANGE_BLOCKS, 1e-6);
        assertEquals(0.5f, NpcManager.NAMETAG_VIEW_RANGE, 1e-6f);
        assertEquals(Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND, NpcManager.NAMETAG_FLAGS);
        assertEquals(0, NpcManager.NAMETAG_FLAGS & Display.TextDisplay.FLAG_SEE_THROUGH);

        assertEquals(0.0f, NpcManager.computeNametagLineOffset(0), 1e-6f);
        assertEquals(0.27f, NpcManager.computeNametagLineOffset(1), 1e-6f);
        assertEquals(0.54f, NpcManager.computeNametagLineOffset(2), 1e-6f);
    }

    @Test
    void hubNpcsHaveExpectedProfessionsNamesAndClickLines() {
        NpcManager.registerDefaults();

        SkyblockNpc maxwell = NpcManager.get("maxwell");
        assertNotNull(maxwell);
        assertTrue(maxwell.hasProfession());
        assertTrue(maxwell.showClick());
        List<Component> maxwellLines = maxwell.nametagLinesBottomUp();
        assertEquals(List.of("CLICK", "Maxwell", "Thaumaturgist"),
                maxwellLines.stream().map(Component::getString).toList());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW), maxwellLines.get(0).getStyle().getColor());
        assertTrue(maxwellLines.get(0).getStyle().isBold());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), maxwellLines.get(1).getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), maxwellLines.get(2).getStyle().getColor());

        SkyblockNpc jax = NpcManager.get("jax");
        assertNotNull(jax);
        assertFalse(jax.hasProfession());
        assertNull(jax.profession());
        assertTrue(jax.showClick());
        assertEquals(List.of("CLICK", "Jax"),
                jax.nametagLinesBottomUp().stream().map(Component::getString).toList());

        SkyblockNpc vincent = NpcManager.get("vincent");
        assertNotNull(vincent);
        List<Component> vincentLines = vincent.nametagLinesBottomUp();
        assertEquals(3, vincentLines.size());
        assertEquals("⚑ DYE GUIDE", vincentLines.get(2).getString());
        assertEquals(5, vincentLines.get(2).getSiblings().size());

        SkyblockNpc udium = NpcManager.get("udium");
        assertNotNull(udium);
        assertEquals(ChatFormatting.AQUA, udium.nameColor());

        Map<String, String> expectedProfessions = Map.ofEntries(
                Map.entry("maxwell", "Thaumaturgist"),
                Map.entry("angler_angus", "⚑ BAIT GUIDE"),
                Map.entry("biblio", "⚑ GUIDES"),
                Map.entry("enchantment_nerd", "⚑ ENCHANTMENT GUIDE"),
                Map.entry("gavin", "⚑ SEA CREATURE GUIDE"),
                Map.entry("malik", "BLACKSMITH"),
                Map.entry("mort", "GATE KEEPER"),
                Map.entry("ophelia", "SHOP"),
                Map.entry("richard", "STONKS AUCTION"),
                Map.entry("rosetta", "Starter Gear"),
                Map.entry("taylor", "COSMETIC SHOP"),
                Map.entry("vincent", "⚑ DYE GUIDE")
        );

        int professionCount = 0;
        for (SkyblockNpc npc : NpcManager.all()) {
            assertTrue(npc.showClick(), "Expected CLICK line enabled for Hub NPC: " + npc.id());
            if (npc.hasProfession()) {
                professionCount++;
                assertEquals(expectedProfessions.get(npc.id()), npc.profession().getString(),
                        "Unexpected profession for NPC: " + npc.id());
            } else {
                assertFalse(expectedProfessions.containsKey(npc.id()),
                        "Missing profession for NPC: " + npc.id());
            }
        }
        assertEquals(expectedProfessions.size(), professionCount);
    }

    @Test
    void customNpcWithoutClickOmitsClickLine() {
        SkyblockNpc withoutProfession = new SkyblockNpc(
                "silent_npc", null, "Silent NPC", ChatFormatting.GRAY, false,
                Slayersim.id("entity/npc/jax"), PlayerModelType.WIDE,
                IslandId.HUB, 0.0, 70.0, 0.0, 0.0f, p -> { }
        );
        assertEquals(List.of("Silent NPC"),
                withoutProfession.nametagLinesBottomUp().stream().map(Component::getString).toList());

        SkyblockNpc withProfession = new SkyblockNpc(
                "guide_npc", Component.literal("GUIDE").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                "Guide NPC", ChatFormatting.AQUA, false,
                Slayersim.id("entity/npc/jax"), PlayerModelType.WIDE,
                IslandId.HUB, 0.0, 70.0, 0.0, 0.0f, p -> { }
        );
        assertEquals(List.of("Guide NPC", "GUIDE"),
                withProfession.nametagLinesBottomUp().stream().map(Component::getString).toList());
    }
}
