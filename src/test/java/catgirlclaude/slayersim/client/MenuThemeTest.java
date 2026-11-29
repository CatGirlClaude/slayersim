package catgirlclaude.slayersim.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MenuThemeTest {

    @Test
    void cycleOrderMatchesAllFiveThemesAndWrapsAround() {
        assertEquals(MenuTheme.AQUATIC, MenuTheme.CRIMSON.next());
        assertEquals(MenuTheme.END, MenuTheme.AQUATIC.next());
        assertEquals(MenuTheme.HUB, MenuTheme.END.next());
        assertEquals(MenuTheme.VANILLA, MenuTheme.HUB.next());
        assertEquals(MenuTheme.CRIMSON, MenuTheme.VANILLA.next());
    }

    @Test
    void reverseCycleOrderMatchesAllFiveThemesAndIsInverseOfNext() {
        assertEquals(MenuTheme.VANILLA, MenuTheme.CRIMSON.previous());
        assertEquals(MenuTheme.HUB, MenuTheme.VANILLA.previous());
        assertEquals(MenuTheme.END, MenuTheme.HUB.previous());
        assertEquals(MenuTheme.AQUATIC, MenuTheme.END.previous());
        assertEquals(MenuTheme.CRIMSON, MenuTheme.AQUATIC.previous());

        for (MenuTheme theme : MenuTheme.values()) {
            assertEquals(theme, theme.next().previous());
            assertEquals(theme, theme.previous().next());
        }
    }

    @Test
    void customFlagIsTrueForCustomThemesAndFalseForVanilla() {
        assertTrue(MenuTheme.CRIMSON.isCustom());
        assertTrue(MenuTheme.AQUATIC.isCustom());
        assertTrue(MenuTheme.END.isCustom());
        assertTrue(MenuTheme.HUB.isCustom());
        assertFalse(MenuTheme.VANILLA.isCustom());
    }

    @Test
    void fromIdHandlesCaseWhitespaceAndFallbacks() {
        assertEquals(MenuTheme.AQUATIC, MenuTheme.fromId("aquatic"));
        assertEquals(MenuTheme.AQUATIC, MenuTheme.fromId("  AQUATIC \n"));
        assertEquals(MenuTheme.END, MenuTheme.fromId("End"));
        assertEquals(MenuTheme.HUB, MenuTheme.fromId("hub"));
        assertEquals(MenuTheme.VANILLA, MenuTheme.fromId("VANILLA"));

        assertEquals(MenuTheme.CRIMSON, MenuTheme.fromId(null));
        assertEquals(MenuTheme.CRIMSON, MenuTheme.fromId("   "));
        assertEquals(MenuTheme.CRIMSON, MenuTheme.fromId("unknown_theme"));
    }

    @Test
    void persistenceRoundTripsEveryThemeAndFallsBackWhenMissing(@TempDir Path tempDir) throws IOException {
        Path missingFile = tempDir.resolve("missing_theme.txt");
        assertEquals(MenuTheme.CRIMSON, MenuTheme.readFromPath(missingFile));

        Path nestedFile = tempDir.resolve("nested/slayersim_theme.txt");
        for (MenuTheme theme : MenuTheme.values()) {
            MenuTheme.writeToPath(nestedFile, theme);
            assertTrue(Files.isRegularFile(nestedFile));
            assertEquals(theme, MenuTheme.readFromPath(nestedFile));
        }

        Files.writeString(nestedFile, "invalid-value");
        assertEquals(MenuTheme.CRIMSON, MenuTheme.readFromPath(nestedFile));
    }
}
