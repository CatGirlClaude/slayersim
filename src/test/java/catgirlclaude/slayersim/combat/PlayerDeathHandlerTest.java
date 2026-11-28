package catgirlclaude.slayersim.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerDeathHandlerTest {

    @Test
    void deathInvulnerabilityIsThreeSeconds() {
        assertEquals(60L, PlayerDeathHandler.DEATH_INVULNERABILITY_TICKS);
    }

    @Test
    void stripsSkyblockNameplateToBaseMobName() {
        assertEquals("Enderman", PlayerDeathHandler.stripMobNameplate("[Lv42] Enderman 4,500/4,500❤"));
        assertEquals("Enderman", PlayerDeathHandler.stripMobNameplate("[lvl42] Enderman 4500/4500"));
        assertEquals("Voidling Extremist", PlayerDeathHandler.stripMobNameplate("[Lv100] Voidling Extremist 8.0M/8.0M❤"));
        assertEquals("Millennia-Aged Blaze", PlayerDeathHandler.stripMobNameplate("[Lv110] Millennia-Aged Blaze 20.0M/20.0M❤"));
        assertEquals("Zealot Bruiser", PlayerDeathHandler.stripMobNameplate("[Lv100] Zealot Bruiser 65.0k/65.0k❤"));
        assertEquals("Enderman", PlayerDeathHandler.stripMobNameplate("§8[Lv42] §cEnderman §a4,500§f/§a4,500§c❤"));
        assertEquals("Enderman", PlayerDeathHandler.stripMobNameplate("Enderman"));
        assertEquals("Steve", PlayerDeathHandler.stripMobNameplate("Steve"));
        assertEquals("", PlayerDeathHandler.stripMobNameplate(null));
    }
}
