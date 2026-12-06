package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.world.SkyblockWorldScope;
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

class SkyblockWorldListHelperTest {

    private record FakeWorld(String id, boolean skyblock, boolean dedicated) {}

    @Test
    void partitionWorldsPinsDedicatedThenOptedInBeforeNormalPreservingOrder() {
        FakeWorld normalA = new FakeWorld("New World", false, false);
        FakeWorld optedIn1 = new FakeWorld("CustomSkyblock1", true, false);
        FakeWorld normalB = new FakeWorld("Survival", false, false);
        FakeWorld dedicated = new FakeWorld(SkyblockWorldScope.DEDICATED_WORLD_FOLDER, true, true);
        FakeWorld optedIn2 = new FakeWorld("CustomSkyblock2", true, false);

        SkyblockWorldListHelper.PartitionedWorlds<FakeWorld> partitioned =
                SkyblockWorldListHelper.partitionWorlds(
                        List.of(normalA, optedIn1, normalB, dedicated, optedIn2),
                        FakeWorld::skyblock,
                        FakeWorld::dedicated
                );

        assertEquals(List.of(dedicated, optedIn1, optedIn2), partitioned.pinned());
        assertEquals(List.of(normalA, normalB), partitioned.normal());
        assertTrue(partitioned.hasDivider());
    }

    @Test
    void partitionWorldsDisablesDividerWhenEitherSideIsEmpty() {
        FakeWorld dedicated = new FakeWorld(SkyblockWorldScope.DEDICATED_WORLD_FOLDER, true, true);
        FakeWorld normal = new FakeWorld("Vanilla", false, false);

        SkyblockWorldListHelper.PartitionedWorlds<FakeWorld> onlyPinned =
                SkyblockWorldListHelper.partitionWorlds(
                        List.of(dedicated),
                        FakeWorld::skyblock,
                        FakeWorld::dedicated
                );
        assertFalse(onlyPinned.hasDivider());

        SkyblockWorldListHelper.PartitionedWorlds<FakeWorld> onlyNormal =
                SkyblockWorldListHelper.partitionWorlds(
                        List.of(normal),
                        FakeWorld::skyblock,
                        FakeWorld::dedicated
                );
        assertFalse(onlyNormal.hasDivider());

        SkyblockWorldListHelper.PartitionedWorlds<FakeWorld> empty =
                SkyblockWorldListHelper.partitionWorlds(
                        List.of(),
                        FakeWorld::skyblock,
                        FakeWorld::dedicated
                );
        assertFalse(empty.hasDivider());
    }

    @Test
    void resolveDisplayNameNormalizesDefaultDedicatedNamesAndPreservesCustomNames() {
        assertEquals("SkyBlock", SkyblockWorldListHelper.resolveDisplayName(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "SlayerSim SkyBlock"));
        assertEquals("SkyBlock", SkyblockWorldListHelper.resolveDisplayName(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, SkyblockWorldScope.DEDICATED_WORLD_FOLDER));
        assertEquals("SkyBlock", SkyblockWorldListHelper.resolveDisplayName(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "SkyBlock"));
        assertEquals("SkyBlock", SkyblockWorldListHelper.resolveDisplayName(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, ""));
        assertEquals("SkyBlock", SkyblockWorldListHelper.resolveDisplayName(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, null));

        assertEquals("My Renamed SkyBlock", SkyblockWorldListHelper.resolveDisplayName(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "My Renamed SkyBlock"));
        assertEquals("My Sandbox", SkyblockWorldListHelper.resolveDisplayName(
                "custom_folder", "My Sandbox"));
        assertEquals("custom_folder", SkyblockWorldListHelper.resolveDisplayName(
                "custom_folder", "  "));
    }

    @Test
    void formatSubtitleTextReplacesDedicatedFolderIdWithSlayerSim() {
        assertEquals("SlayerSim (12/06/2026 13:15)", SkyblockWorldListHelper.formatSubtitleText(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "12/06/2026 13:15"));
        assertEquals("SlayerSim", SkyblockWorldListHelper.formatSubtitleText(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, null));
        assertEquals("SlayerSim", SkyblockWorldListHelper.formatSubtitleText(
                SkyblockWorldScope.DEDICATED_WORLD_FOLDER, ""));

        assertEquals("CustomWorld (12/06/2026 13:15)", SkyblockWorldListHelper.formatSubtitleText(
                "CustomWorld", "12/06/2026 13:15"));
        assertEquals("CustomWorld", SkyblockWorldListHelper.formatSubtitleText(
                "CustomWorld", null));
    }

    @Test
    void matchesExtraFilterMatchesSkyblockKeywordsCaseInsensitively() {
        assertTrue(SkyblockWorldListHelper.matchesExtraFilter(
                "sky", SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "SlayerSim SkyBlock", true));
        assertTrue(SkyblockWorldListHelper.matchesExtraFilter(
                "slayer", "OptedInWorld", "My World", true));
        assertTrue(SkyblockWorldListHelper.matchesExtraFilter(
                "block", "OptedInWorld", "My World", true));

        assertFalse(SkyblockWorldListHelper.matchesExtraFilter(
                "sky", "NormalWorld", "My Sky World", false));
        assertFalse(SkyblockWorldListHelper.matchesExtraFilter(
                "", SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "SkyBlock", true));
        assertFalse(SkyblockWorldListHelper.matchesExtraFilter(
                "vanilla", SkyblockWorldScope.DEDICATED_WORLD_FOLDER, "SkyBlock", true));
    }

    @Test
    void bundledSkyblockWorldIconIsExact64By64Png() throws IOException {
        try (InputStream stream = SkyblockWorldListHelperTest.class.getResourceAsStream(
                "/assets/slayersim/textures/gui/skyblock_world_icon.png")) {
            assertNotNull(stream, "Bundled SkyBlock world icon resource must exist on classpath");
            BufferedImage image = ImageIO.read(stream);
            assertNotNull(image, "Bundled SkyBlock world icon must decode as an image");
            assertEquals(64, image.getWidth(), "FaviconTexture requires exact width 64");
            assertEquals(64, image.getHeight(), "FaviconTexture requires exact height 64");
        }
    }
}
