package catgirlclaude.slayersim.mobs;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockMobTypeTest {

    @Test
    void looksUpMobTypesAndValidatesStats() {
        SkyblockMobType fanatic = SkyblockMobType.fromId("voidling_fanatic");
        assertNotNull(fanatic);
        assertEquals(750_000.0, fanatic.getMaxHealth(), 1e-6);
        assertEquals(110.0, fanatic.getCombatXp(), 1e-6);

        for (SkyblockMobType type : SkyblockMobType.values()) {
            assertTrue(type.getMaxHealth() > 0.0);
            assertTrue(type.getAttackDamage() > 0.0);
            assertTrue(type.getCombatXp() > 0.0);
            assertTrue(type.getLevel() > 0);
        }
    }

    @Test
    void registersDefaultPlaceholderSpawnerZones() {
        assertFalse(MobSpawnerManager.getZones().isEmpty());
        assertTrue(MobSpawnerManager.getZones().stream().allMatch(MobSpawnerZone::placeholder));
    }
}
