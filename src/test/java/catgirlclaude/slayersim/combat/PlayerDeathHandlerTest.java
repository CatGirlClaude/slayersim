package catgirlclaude.slayersim.combat;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PlayerDeathHandlerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void unregisteredBrainMemoriesDoNotThrow() {
        Brain<?> emptyBrain = new Brain<>();
        UUID playerId = UUID.randomUUID();
        assertFalse(PlayerDeathHandler.hasMatchingMemory(emptyBrain, MemoryModuleType.ANGRY_AT, playerId::equals));
        assertFalse(PlayerDeathHandler.hasMatchingMemory(emptyBrain, MemoryModuleType.ATTACK_TARGET, e -> false));
        assertFalse(PlayerDeathHandler.hasMatchingMemory(emptyBrain, MemoryModuleType.HURT_BY_ENTITY, e -> false));
    }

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
