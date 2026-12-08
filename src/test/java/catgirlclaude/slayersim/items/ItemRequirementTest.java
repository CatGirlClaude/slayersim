package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.armor.FinalDestinationArmorItem;
import catgirlclaude.slayersim.items.armor.ShadowAssassinArmorItem;
import catgirlclaude.slayersim.items.armor.SkeletonMasterArmorItem;
import catgirlclaude.slayersim.items.utility.WandOfAtonementItem;
import catgirlclaude.slayersim.items.weapons.AtomsplitKatanaItem;
import catgirlclaude.slayersim.items.weapons.JujuShortbowItem;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.stats.TuningStat;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemRequirementTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ItemRegistry.registerDefaults();
        CollectionRegistry.loadDefaults();
    }

    @Test
    void parsesAllSupportedRequirementLorePatternsAndIgnoresUnsupportedOnes() {
        ItemRequirement combatReq = ItemRequirement.parseLoreLine("§4❣ §cRequires §aCombat Skill 22§c.");
        assertNotNull(combatReq);
        assertEquals(ItemRequirement.Type.SKILL, combatReq.type());
        assertEquals(SkillType.COMBAT, combatReq.skill());
        assertEquals(22, combatReq.level());

        ItemRequirement cataReq = ItemRequirement.parseLoreLine("❣ Requires Catacombs Skill 12.");
        assertNotNull(cataReq);
        assertEquals(ItemRequirement.Type.SKILL, cataReq.type());
        assertEquals(SkillType.DUNGEONEERING, cataReq.skill());
        assertEquals(12, cataReq.level());

        for (SlayerType type : SlayerType.values()) {
            ItemRequirement slayerReq = ItemRequirement.parseLoreLine("☠ Requires " + type.getDisplayName() + " 6.");
            assertNotNull(slayerReq, "Expected parsed slayer req for " + type);
            assertEquals(ItemRequirement.Type.SLAYER, slayerReq.type());
            assertEquals(type, slayerReq.slayer());
            assertEquals(6, slayerReq.level());
        }

        ItemRequirement hardStone = ItemRequirement.parseLoreLine("❣ Requires Hard Stone Collection V.");
        assertNotNull(hardStone);
        assertEquals(ItemRequirement.Type.COLLECTION, hardStone.type());
        assertEquals(5, hardStone.level());

        ItemRequirement umber = ItemRequirement.parseLoreLine("❣ Requires Umber Collection IX.");
        assertNotNull(umber);
        assertEquals(9, umber.level());

        ItemRequirement lotus = ItemRequirement.parseLoreLine("❣ Requires Lotus Collection VIII.");
        assertNotNull(lotus);
        assertEquals(8, lotus.level());

        ItemRequirement honeycomb = ItemRequirement.parseLoreLine("❣ Requires Honeycomb Collection III.");
        assertNotNull(honeycomb);
        assertEquals(3, honeycomb.level());

        ItemRequirement floor5 = ItemRequirement.parseLoreLine("❣ Requires The Catacombs Floor V Completion.");
        assertNotNull(floor5);
        assertEquals(ItemRequirement.Type.DUNGEON_FLOOR, floor5.type());
        assertEquals(DungeonFloor.F5, floor5.dungeonFloor());

        assertNull(ItemRequirement.parseLoreLine("Requires Efficiency V!"));
        assertNull(ItemRequirement.parseLoreLine("❣ Requires Heart of the Mountain Tier 6."));
        assertNull(ItemRequirement.parseLoreLine("❣ Requires Profile older than 7 days."));
    }

    @Test
    void handCodedAndCollectionItemsExposeAndEvaluateRequirements() {
        SkyblockProfile profile = SkyblockProfile.createDefault();

        ItemDef fdHelmet = itemDef(FinalDestinationArmorItem.SET_ID + "_HELMET");
        ItemDef atomsplit = itemDef(AtomsplitKatanaItem.ID);
        ItemDef juju = itemDef(JujuShortbowItem.ID);
        ItemDef wand = itemDef(WandOfAtonementItem.ID);
        ItemDef skelMaster = itemDef("SKELETON_MASTER_HELMET");
        ItemDef shadowAssassin = itemDef(ShadowAssassinArmorItem.BASE_SET_ID + "_CHESTPLATE");
        ItemDef blazeHelmet = itemDef("BLAZE_HELMET");
        ItemDef mastiffHelmet = itemDef("MASTIFF_HELMET");
        ItemDef reaperMask = itemDef("REAPER_MASK");
        ItemDef umberella = itemDef("UMBERELLA");
        ItemDef magmaUrchin = itemDef("MAGMA_URCHIN");

        assertFalse(fdHelmet.meetsRequirements(profile));
        assertFalse(atomsplit.meetsRequirements(profile));
        assertFalse(juju.meetsRequirements(profile));
        assertFalse(wand.meetsRequirements(profile));
        assertFalse(skelMaster.meetsRequirements(profile));
        assertFalse(shadowAssassin.meetsRequirements(profile));
        assertFalse(blazeHelmet.meetsRequirements(profile));
        assertFalse(mastiffHelmet.meetsRequirements(profile));
        assertFalse(reaperMask.meetsRequirements(profile));
        assertFalse(umberella.meetsRequirements(profile));
        assertFalse(magmaUrchin.meetsRequirements(profile));

        profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(6));
        profile.setSlayerXp(SlayerType.ZOMBIE, SlayerType.ZOMBIE.getXpForLevel(7));
        profile.setSlayerXp(SlayerType.WOLF, SlayerType.WOLF.getXpForLevel(4));
        profile.setSkillXp(SkillType.COMBAT, SkillType.COMBAT.getXpForLevel(25));
        profile.setSkillXp(SkillType.DUNGEONEERING, SkillType.DUNGEONEERING.getXpForLevel(12));
        profile.setHighestCompletedDungeonFloor(DungeonFloor.F5);

        CollectionDef umberDef = CollectionRegistry.get("UMBER");
        assertNotNull(umberDef);
        profile.setCollectionAmount("UMBER", umberDef.getTier(9).amountRequired());

        assertTrue(fdHelmet.meetsRequirements(profile));
        assertTrue(atomsplit.meetsRequirements(profile));
        assertTrue(juju.meetsRequirements(profile));
        assertTrue(wand.meetsRequirements(profile));
        assertTrue(skelMaster.meetsRequirements(profile));
        assertTrue(shadowAssassin.meetsRequirements(profile));
        assertTrue(blazeHelmet.meetsRequirements(profile));
        assertTrue(mastiffHelmet.meetsRequirements(profile));
        assertTrue(reaperMask.meetsRequirements(profile));
        assertTrue(umberella.meetsRequirements(profile));
        assertTrue(magmaUrchin.meetsRequirements(profile));
    }

    @Test
    void statPipelineZerosUnusableItemsAndGrantsFullReforgeStatsAtMiningZero() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(0, profile.getSkillLevel(SkillType.MINING));

        ItemDef fdHelmet = reforgedDef(FinalDestinationArmorItem.SET_ID + "_HELMET", Reforge.RENOWNED);
        ItemDef fdChest = reforgedDef(FinalDestinationArmorItem.SET_ID + "_CHESTPLATE", Reforge.LOVING);
        ItemDef atomsplit = reforgedDef(AtomsplitKatanaItem.ID, Reforge.WITHERED);
        ItemDef magmaNecklace = reforgedDef("VANQUISHED_MAGMA_NECKLACE", Reforge.WAXED);

        // Without requirements met, items grant zero stats and zero Renowned/Loving bonuses
        StatPipeline.Accumulator lockedAcc = new StatPipeline.Accumulator();
        StatPipeline.contributeItemStats(profile, atomsplit, List.of(fdHelmet, fdChest), List.of(magmaNecklace), lockedAcc);
        StatBlock lockedStats = StatPipeline.compute(StatBlock.basePlayerStats(), lockedAcc.getModifiers());
        assertEquals(StatBlock.basePlayerStats().get(Stat.HEALTH), lockedStats.get(Stat.HEALTH), 1e-6);
        assertEquals(0.0, lockedStats.get(Stat.DAMAGE), 1e-6);
        assertEquals(0.0, lockedStats.get(Stat.STRENGTH), 1e-6);
        assertEquals(0.0, lockedStats.get(Stat.DEFENSE), 1e-6);
        assertEquals(0.0, lockedStats.get(Stat.ABILITY_DAMAGE), 1e-6);

        // Meet item requirements while Mining Skill stays at 0 -> all item stats + reforge stats + Renowned/Loving apply!
        profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(6));
        profile.setSkillXp(SkillType.COMBAT, SkillType.COMBAT.getXpForLevel(22));

        StatPipeline.Accumulator unlockedAcc = new StatPipeline.Accumulator();
        StatPipeline.contributeItemStats(profile, atomsplit, List.of(fdHelmet, fdChest), List.of(magmaNecklace), unlockedAcc);
        StatBlock unlockedStats = StatPipeline.compute(StatBlock.basePlayerStats(), unlockedAcc.getModifiers());

        // Base HP 100 + FD Helm (140 + 8 Renowned) + FD Chest (200 + 10 Loving) + Vanquished Magma Necklace (20 + 10 Waxed) = 488, * 1.01 Renowned
        assertEquals((100.0 + 148.0 + 210.0 + 30.0) * 1.01, unlockedStats.get(Stat.HEALTH), 1e-4);
        // Atomsplit 305 damage
        assertEquals(305.0 * 1.01, unlockedStats.get(Stat.DAMAGE), 1e-4);
        // Withered (135 at Leg) + Atomsplit base (100) + Renowned (10) = 245, * 1.01
        assertEquals(245.0 * 1.01, unlockedStats.get(Stat.STRENGTH), 1e-4);
        // Loving (+5 flat Ability Damage) * 1.01 Renowned
        assertEquals(5.0 * 1.01, unlockedStats.get(Stat.ABILITY_DAMAGE), 1e-4);
    }

    @Test
    void reforgeApplyRequirementsGateOnlyApplicationNotUsage() {
        SkyblockProfile profile = SkyblockProfile.createDefault();

        assertTrue(Reforge.HEROIC.canBeAppliedBy(profile));
        assertTrue(Reforge.SPICY.canBeAppliedBy(profile));
        assertTrue(Reforge.RAPID.canBeAppliedBy(profile));
        assertTrue(Reforge.HASTY.canBeAppliedBy(profile));
        assertTrue(Reforge.UNREAL.canBeAppliedBy(profile));

        assertFalse(Reforge.NECROTIC.canBeAppliedBy(profile));
        assertFalse(Reforge.LOVING.canBeAppliedBy(profile));
        assertFalse(Reforge.FABLED.canBeAppliedBy(profile));
        assertFalse(Reforge.PRECISE.canBeAppliedBy(profile));
        assertFalse(Reforge.SPIRITUAL.canBeAppliedBy(profile));
        assertFalse(Reforge.STRENGTHENED.canBeAppliedBy(profile));
        assertFalse(Reforge.WAXED.canBeAppliedBy(profile));
        assertFalse(Reforge.RENOWNED.canBeAppliedBy(profile));
        assertFalse(Reforge.WITHERED.canBeAppliedBy(profile));
        assertFalse(Reforge.ANCIENT.canBeAppliedBy(profile));

        profile.setSkillXp(SkillType.MINING, SkillType.MINING.getXpForLevel(19));
        assertTrue(Reforge.NECROTIC.canBeAppliedBy(profile));
        assertFalse(Reforge.LOVING.canBeAppliedBy(profile));

        profile.setSkillXp(SkillType.MINING, SkillType.MINING.getXpForLevel(24));
        assertTrue(Reforge.SPIRITUAL.canBeAppliedBy(profile));
        assertTrue(Reforge.STRENGTHENED.canBeAppliedBy(profile));
        assertTrue(Reforge.WAXED.canBeAppliedBy(profile));
        assertTrue(Reforge.FABLED.canBeAppliedBy(profile));
        assertFalse(Reforge.RENOWNED.canBeAppliedBy(profile));

        profile.setSkillXp(SkillType.MINING, SkillType.MINING.getXpForLevel(30));
        assertTrue(Reforge.WITHERED.canBeAppliedBy(profile));
        assertTrue(Reforge.ANCIENT.canBeAppliedBy(profile));
        assertTrue(Reforge.RENOWNED.canBeAppliedBy(profile));
    }

    @Test
    void powerStoneRequirementGatesStoneStatsButKeepsTuningPointsAndDungeonFloorsWork() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        AccessoryBag bag = profile.getAccessoryBag();
        bag.setSandboxMagicalPowerOverride(1000);
        bag.setSelectedPowerStone(PowerStone.HURTFUL.getId());
        bag.adjustTuningPoints(TuningStat.STRENGTH, 10, 100);

        // Hurtful requires Combat 25; at Combat 0 only Tuning Points (+10 Strength) apply
        assertFalse(PowerStone.HURTFUL.meetsRequirement(profile));
        StatBlock lockedThaum = MagicalPower.computeTotalThaumaturgyStats(bag, profile);
        assertEquals(10.0, lockedThaum.get(Stat.STRENGTH), 1e-6);
        assertEquals(0.0, lockedThaum.get(Stat.CRIT_DAMAGE), 1e-6);

        profile.setSkillXp(SkillType.COMBAT, SkillType.COMBAT.getXpForLevel(25));
        assertTrue(PowerStone.HURTFUL.meetsRequirement(profile));
        StatBlock unlockedThaum = MagicalPower.computeTotalThaumaturgyStats(bag, profile);
        assertTrue(unlockedThaum.get(Stat.CRIT_DAMAGE) > 700.0);
        assertTrue(unlockedThaum.get(Stat.STRENGTH) > 190.0);

        profile.setHighestCompletedDungeonFloor(DungeonFloor.F5);
        assertTrue(profile.hasCompletedDungeonFloor(DungeonFloor.ENTRANCE));
        assertTrue(profile.hasCompletedDungeonFloor(DungeonFloor.F5));
        assertFalse(profile.hasCompletedDungeonFloor(DungeonFloor.F6));
        assertEquals(5, SlayerType.values().length);
    }

    private static ItemDef itemDef(String id) {
        SkyblockItem item = ItemRegistry.get(id);
        assertNotNull(item, "Missing item " + id);
        return new ItemDef(item, item.createDefaultData());
    }

    private static ItemDef reforgedDef(String id, Reforge reforge) {
        SkyblockItem item = ItemRegistry.get(id);
        assertNotNull(item, "Missing item " + id);
        return new ItemDef(item, item.createDefaultData().toBuilder().reforge(reforge).build());
    }
}
