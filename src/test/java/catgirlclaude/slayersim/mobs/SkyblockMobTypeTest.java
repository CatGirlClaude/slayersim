package catgirlclaude.slayersim.mobs;

import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockMobTypeTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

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
    void registersFinalizedIslandSpawnerZones() {
        var zones = MobSpawnerManager.getZones();
        assertEquals(122, zones.size());
        assertTrue(zones.stream().noneMatch(MobSpawnerZone::placeholder));

        List<MobSpawnerZone> endZones = zones.stream()
                .filter(z -> z.island() == IslandId.THE_END)
                .toList();
        assertEquals(119, endZones.size());
        assertEquals(149, endZones.stream().mapToInt(MobSpawnerZone::maxAlive).sum());

        List<MobSpawnerZone> crimsonZones = zones.stream()
                .filter(z -> z.island() == IslandId.CRIMSON_ISLE)
                .toList();
        assertEquals(3, crimsonZones.size());
        assertEquals(12, crimsonZones.stream().mapToInt(MobSpawnerZone::maxAlive).sum());

        List<MobSpawnerZone> nestZones = MobSpawnerManager.getZonesByGroup("dragons_nest");
        assertEquals(28, nestZones.size());
        Map<SkyblockMobType, Long> nestByMob = nestZones.stream()
                .collect(Collectors.groupingBy(MobSpawnerZone::mobType, Collectors.counting()));
        assertEquals(16L, nestByMob.get(SkyblockMobType.ZEALOT));
        assertEquals(6L, nestByMob.get(SkyblockMobType.SEER));
        assertEquals(6L, nestByMob.get(SkyblockMobType.OBSIDIAN_DEFENDER));

        List<MobSpawnerZone> bruiserZones = MobSpawnerManager.getZonesByGroup("bruiser_hideout");
        assertEquals(20, bruiserZones.size());
        assertTrue(bruiserZones.stream().allMatch(z -> z.mobType() == SkyblockMobType.ZEALOT_BRUISER));

        List<MobSpawnerZone> outerZones = MobSpawnerManager.getZonesByGroup("outer_end");
        assertEquals(64, outerZones.size());
        Map<SkyblockMobType, Long> outerByMob = outerZones.stream()
                .collect(Collectors.groupingBy(MobSpawnerZone::mobType, Collectors.counting()));
        assertEquals(15L, outerByMob.get(SkyblockMobType.ENDERMAN));
        assertEquals(21L, outerByMob.get(SkyblockMobType.ENDERMAN_MID));
        assertEquals(28L, outerByMob.get(SkyblockMobType.ENDERMAN_LOWER));

        List<MobSpawnerZone> sepultureZones = MobSpawnerManager.getZonesByGroup("void_sepulture");
        assertEquals(7, sepultureZones.size());
        assertEquals(37, sepultureZones.stream().mapToInt(MobSpawnerZone::maxAlive).sum());
        for (MobSpawnerZone shelf : sepultureZones) {
            assertEquals(SkyblockMobType.VOIDLING_FANATIC, shelf.pickMobType(() -> 0.0));
            assertEquals(SkyblockMobType.VOIDLING_EXTREMIST, shelf.pickMobType(() -> 0.95));
        }
    }

    @Test
    void alignsWaveTimersWithPhaseOffsets() {
        MobSpawnerZone nestNode = MobSpawnerManager.getZonesByGroup("dragons_nest").getFirst();
        assertEquals(220, nestNode.intervalTicks());
        assertEquals(0, nestNode.phaseOffsetTicks());
        assertEquals(220L, nestNode.nextAlignedWaveTick(100L));
        assertEquals(440L, nestNode.nextAlignedWaveTick(220L));

        MobSpawnerZone bruiserNode = MobSpawnerManager.getZonesByGroup("bruiser_hideout").getFirst();
        assertEquals(220, bruiserNode.intervalTicks());
        assertEquals(100, bruiserNode.phaseOffsetTicks());
        assertEquals(100L, bruiserNode.nextAlignedWaveTick(80L));
        assertEquals(320L, bruiserNode.nextAlignedWaveTick(100L));

        assertEquals(10, nestNode.homeRadius());
        MobSpawnerZone sepultureShelf = MobSpawnerManager.getZonesByGroup("void_sepulture").getFirst();
        assertEquals(
                Math.max(sepultureShelf.halfExtentX(), sepultureShelf.halfExtentZ()) + 6,
                sepultureShelf.homeRadius()
        );
    }

    @Test
    void mobDropTablesResolveInItemRegistryAndScaleWithMagicFind() {
        for (SkyblockMobType type : SkyblockMobType.values()) {
            assertFalse(type.getDrops().isEmpty(), "Expected drops for " + type.getId());
            for (SkyblockMobType.MobDrop drop : type.getDrops()) {
                assertNotNull(
                        ItemRegistry.get(drop.skyblockItemId()),
                        "Missing SkyblockItem for mob drop " + drop.skyblockItemId() + " on " + type.getId()
                );
            }
        }

        // Zealot Summoning Eye scales with Magic Find: (1 / 420) * (1 + 200 / 100) = 3 / 420
        SkyblockMobType.MobDrop eye = SkyblockMobType.ZEALOT.getDrops().stream()
                .filter(d -> d.skyblockItemId().equals("SUMMONING_EYE"))
                .findFirst()
                .orElseThrow();
        assertEquals(1.0 / 420.0, eye.computeEffectiveChance(0.0), 1e-9);
        assertEquals((1.0 / 420.0) * 3.0, eye.computeEffectiveChance(200.0), 1e-9);

        // Guaranteed 100% / non-MF Ender Pearl is unscaled by Magic Find
        SkyblockMobType.MobDrop pearl = SkyblockMobType.ZEALOT.getDrops().stream()
                .filter(d -> d.skyblockItemId().equals("ENDER_PEARL"))
                .findFirst()
                .orElseThrow();
        assertEquals(1.0, pearl.computeEffectiveChance(250.0), 1e-9);

        // At 0 Magic Find, rng roll 0.005 misses Summoning Eye (1/420 ~ 0.00238) and Enchanted Pearl (0.02 -> hits)
        // Wait: roll 0.005 < 0.02 (hits) and >= 0.00238 (misses)
        List<SkyblockMobType.RolledMobDrop> noMf = SkyblockMobType.ZEALOT.rollDrops(0.0, () -> 0.005);
        assertTrue(noMf.stream().anyMatch(r -> r.drop().skyblockItemId().equals("ENDER_PEARL")));
        assertFalse(noMf.stream().anyMatch(r -> r.drop().skyblockItemId().equals("SUMMONING_EYE")));

        // At 200 Magic Find, Summoning Eye chance is 3/420 ~ 0.00714 > 0.005, so it hits
        List<SkyblockMobType.RolledMobDrop> highMf = SkyblockMobType.ZEALOT.rollDrops(200.0, () -> 0.005);
        assertTrue(highMf.stream().anyMatch(r -> r.drop().skyblockItemId().equals("SUMMONING_EYE")));
    }
}
