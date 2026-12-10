package catgirlclaude.slayersim.slayer;

import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.SlayerStorage;
import catgirlclaude.slayersim.data.SlayerStorage.ActiveQuest;
import catgirlclaude.slayersim.data.SlayerStorage.SlayerQuestPhase;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlayerSystemTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
    }

    @Test
    void slayerStorageAndProfileCodecRoundTripAndLegacyDefaults() {
        SlayerStorage storage = new SlayerStorage(
                true,
                Map.of(SlayerType.ENDERMAN, 4, SlayerType.BLAZE, 2),
                Map.of(SlayerType.ENDERMAN, 215_500L),
                Map.of(SlayerType.ENDERMAN, "JUDGEMENT_CORE"),
                Optional.of(new ActiveQuest(SlayerType.ENDERMAN, 4, 12_450.0, SlayerQuestPhase.GATHERING_XP))
        );

        JsonElement encoded = SlayerStorage.CODEC.encodeStart(JsonOps.INSTANCE, storage).getOrThrow();
        SlayerStorage decoded = SlayerStorage.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

        assertTrue(decoded.isAutoSlayerEnabled());
        assertEquals(4, decoded.getHighestSlainTier(SlayerType.ENDERMAN));
        assertEquals(2, decoded.getHighestSlainTier(SlayerType.BLAZE));
        assertEquals(0, decoded.getHighestSlainTier(SlayerType.ZOMBIE));
        assertEquals(215_500L, decoded.getRngMeterXp(SlayerType.ENDERMAN));
        assertEquals("JUDGEMENT_CORE", decoded.getSelectedRngDrop(SlayerType.ENDERMAN));
        assertNotNull(decoded.getActiveQuest());
        assertEquals(SlayerType.ENDERMAN, decoded.getActiveQuest().type());
        assertEquals(4, decoded.getActiveQuest().tier());
        assertEquals(12_450.0, decoded.getActiveQuest().combatXpProgress(), 1e-6);
        assertEquals(SlayerQuestPhase.GATHERING_XP, decoded.getActiveQuest().phase());

        // Legacy empty JSON decodes cleanly
        SlayerStorage empty = SlayerStorage.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
        assertFalse(empty.isAutoSlayerEnabled());
        assertNull(empty.getActiveQuest());

        // SkyblockProfile round-trip preserves slayer_data
        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.getSlayerStorage().setAutoSlayerEnabled(true);
        profile.getSlayerStorage().recordSlainTier(SlayerType.ENDERMAN, 4);
        profile.getSlayerStorage().setSelectedRngDrop(SlayerType.ENDERMAN, "JUDGEMENT_CORE");
        profile.getSlayerStorage().addRngMeterXp(SlayerType.ENDERMAN, 50_000L);
        profile.getSlayerStorage().setActiveQuest(new ActiveQuest(SlayerType.ENDERMAN, 4, 22_000.0, SlayerQuestPhase.BOSS_ACTIVE));

        JsonElement profJson = SkyblockProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow();
        SkyblockProfile profDecoded = SkyblockProfile.CODEC.parse(JsonOps.INSTANCE, profJson).getOrThrow();
        assertTrue(profDecoded.getSlayerStorage().isAutoSlayerEnabled());
        assertEquals(4, profDecoded.getSlayerStorage().getHighestSlainTier(SlayerType.ENDERMAN));
        assertEquals(50_000L, profDecoded.getSlayerStorage().getRngMeterXp(SlayerType.ENDERMAN));
        assertEquals("JUDGEMENT_CORE", profDecoded.getSlayerStorage().getSelectedRngDrop(SlayerType.ENDERMAN));
        assertNotNull(profDecoded.getSlayerStorage().getActiveQuest());
        assertEquals(SlayerQuestPhase.BOSS_ACTIVE, profDecoded.getSlayerStorage().getActiveQuest().phase());
    }

    @Test
    void tierDefsAndStartCostDiscountMatchSkyblock() {
        List<SlayerTierDef> endermanTiers = SlayerTierDef.getTiers(SlayerType.ENDERMAN);
        List<SlayerTierDef> blazeTiers = SlayerTierDef.getTiers(SlayerType.BLAZE);
        assertEquals(4, endermanTiers.size());
        assertEquals(4, blazeTiers.size());

        SlayerTierDef t1 = SlayerTierDef.get(SlayerType.ENDERMAN, 1);
        SlayerTierDef t4 = SlayerTierDef.get(SlayerType.ENDERMAN, 4);
        assertNotNull(t1);
        assertNotNull(t4);
        assertEquals(300_000.0, t1.maxHealth(), 1e-6);
        assertEquals(15, t1.hitshieldHits());
        assertEquals(210_000_000.0, t4.maxHealth(), 1e-6);
        assertEquals(11_000.0, t4.dps(), 1e-6);
        assertEquals(22_000.0, t4.combatXpRequired(), 1e-6);
        assertEquals(50_000L, t4.baseCost());
        assertEquals(500L, t4.slayerXpReward());
        assertEquals(100, t4.hitshieldHits());

        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(2_000L, t1.computeStartCost(profile));
        assertEquals(50_000L, t4.computeStartCost(profile));

        // Slayer Bonus LVL 7: Zombie, Spider, Wolf all >= 7 -> 4% cheaper
        profile.setSlayerXp(SlayerType.ZOMBIE, SlayerType.ZOMBIE.getXpForLevel(7));
        profile.setSlayerXp(SlayerType.SPIDER, SlayerType.SPIDER.getXpForLevel(7));
        profile.setSlayerXp(SlayerType.WOLF, SlayerType.WOLF.getXpForLevel(7));
        assertEquals(1_920L, t1.computeStartCost(profile));
        assertEquals(48_000L, t4.computeStartCost(profile));
    }

    @Test
    void slayerRewardsGlobalCombatWisdomAndStatPipelineIntegration() {
        assertEquals(0, SlayerRewards.combatWisdomForHighestTier(0));
        assertEquals(1, SlayerRewards.combatWisdomForHighestTier(1));
        assertEquals(2, SlayerRewards.combatWisdomForHighestTier(2));
        assertEquals(3, SlayerRewards.combatWisdomForHighestTier(3));
        assertEquals(5, SlayerRewards.combatWisdomForHighestTier(4));
        assertEquals(7, SlayerRewards.combatWisdomForHighestTier(5));

        SkyblockProfile profile = SkyblockProfile.createDefault();
        profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(9));
        profile.getSlayerStorage().recordSlainTier(SlayerType.ENDERMAN, 4);
        profile.getSlayerStorage().recordSlainTier(SlayerType.BLAZE, 3);

        // Enderman LVL 9: +15 Health, +13 Intelligence, +5 Tracking, +10 Voidgloom Magic Find
        StatBlock perm = SlayerRewards.computePermanentSlayerStats(profile);
        assertEquals(15.0, perm.get(Stat.HEALTH), 1e-6);
        assertEquals(13.0, perm.get(Stat.INTELLIGENCE), 1e-6);
        assertEquals(5.0, perm.get(Stat.TRACKING), 1e-6);
        assertEquals(10.0, SlayerRewards.getBossMagicFindBonus(SlayerType.ENDERMAN, 9), 1e-6);
        assertEquals(8, SlayerRewards.computeGlobalCombatWisdom(profile.getSlayerStorage()));

        StatPipeline.Accumulator acc = new StatPipeline.Accumulator();
        StatPipeline.contributeSlayerStats(profile, acc);
        StatBlock computed = StatPipeline.compute(StatBlock.basePlayerStats(), acc.getModifiers());
        assertEquals(115.0, computed.get(Stat.HEALTH), 1e-6);
        assertEquals(13.0, computed.get(Stat.INTELLIGENCE), 1e-6);
        assertEquals(5.0, computed.get(Stat.TRACKING), 1e-6);
        assertEquals(8.0, computed.get(Stat.COMBAT_WISDOM), 1e-6);
    }

    @Test
    void dropTableRngMeterMultiplierMagicFindAndGuaranteeReset() {
        List<SlayerDropTable.DropDef> allEnderman = SlayerDropTable.getDrops(SlayerType.ENDERMAN);
        List<SlayerDropTable.DropDef> rngDrops = SlayerDropTable.getRngMeterDrops(SlayerType.ENDERMAN);
        assertEquals(21, allEnderman.size());
        assertEquals(20, rngDrops.size());

        // RNG Meter multiplier: 1.0x at 0%, 2.0x at 50%, 3.0x at 100%
        assertEquals(1.0, SlayerDropTable.computeRngMeterMultiplier(0L, 666_666L), 1e-6);
        assertEquals(2.0, SlayerDropTable.computeRngMeterMultiplier(333_333L, 666_666L), 1e-6);
        assertEquals(3.0, SlayerDropTable.computeRngMeterMultiplier(666_666L, 666_666L), 1e-6);
        assertEquals(3.0, SlayerDropTable.computeRngMeterMultiplier(1_000_000L, 666_666L), 1e-6);

        SlayerDropTable.DropDef nullSphere = SlayerDropTable.getDrop(SlayerType.ENDERMAN, "NULL_SPHERE");
        SlayerDropTable.DropDef core = SlayerDropTable.getDrop(SlayerType.ENDERMAN, "JUDGEMENT_CORE");
        assertNotNull(nullSphere);
        assertNotNull(core);

        // 100% Common drop is unaffected by Magic Find; rare drop scales with (1 + MF / 100)
        assertEquals(1.0, SlayerDropTable.computeEffectiveChance(nullSphere, 200.0, 1.0), 1e-9);
        assertEquals(0.00075 * 3.0 * 2.0, SlayerDropTable.computeEffectiveChance(core, 200.0, 2.0), 1e-9);

        // Guaranteed drop at 100% RNG Meter triggers and deducts required XP
        SlayerStorage storage = SlayerStorage.empty();
        storage.setSelectedRngDrop(SlayerType.ENDERMAN, "JUDGEMENT_CORE");
        storage.setRngMeterXp(SlayerType.ENDERMAN, 700_000L);
        SlayerDropTable.RollOutcome outcome = SlayerDropTable.rollDrops(
                SlayerType.ENDERMAN, 4, 7, 100.0, storage, () -> 0.999999);
        assertTrue(outcome.rngMeterTriggered());
        assertTrue(outcome.drops().stream().anyMatch(d -> d.drop().id().equals("JUDGEMENT_CORE") && d.fromRngMeter()));
        assertTrue(outcome.drops().stream().anyMatch(d -> d.drop().id().equals("NULL_SPHERE")));
        assertEquals(700_000L - 666_666L, storage.getRngMeterXp(SlayerType.ENDERMAN));

        // Drop stack creation attaches slayersim.id
        ItemStack coreStack = SlayerDropTable.createDropStack(core, 1);
        assertFalse(coreStack.isEmpty());
        ItemData read = ItemData.readFrom(coreStack);
        assertNotNull(read);
        assertEquals("JUDGEMENT_CORE", read.id());
    }

    @Test
    void sidebarStatusFormatsAllFourQuestPhases() {
        assertNull(SlayerQuestManager.buildSidebarStatus(null));

        ScoreboardManager.SlayerSidebarStatus gather = SlayerQuestManager.buildSidebarStatus(
                new ActiveQuest(SlayerType.ENDERMAN, 4, 12_450.0, SlayerQuestPhase.GATHERING_XP));
        assertNotNull(gather);
        assertEquals("Voidgloom Seraph IV", gather.header());
        assertEquals("(12,450/22,000) Combat XP", gather.progress());

        ScoreboardManager.SlayerSidebarStatus active = SlayerQuestManager.buildSidebarStatus(
                new ActiveQuest(SlayerType.ENDERMAN, 4, 22_000.0, SlayerQuestPhase.BOSS_ACTIVE));
        assertEquals("Slay the boss!", active.progress());

        ScoreboardManager.SlayerSidebarStatus slain = SlayerQuestManager.buildSidebarStatus(
                new ActiveQuest(SlayerType.ENDERMAN, 4, 22_000.0, SlayerQuestPhase.BOSS_SLAIN));
        assertEquals("Boss slain!", slain.progress());

        ScoreboardManager.SlayerSidebarStatus failed = SlayerQuestManager.buildSidebarStatus(
                new ActiveQuest(SlayerType.ENDERMAN, 4, 5_000.0, SlayerQuestPhase.FAILED));
        assertEquals("Quest failed!", failed.progress());
    }
}
