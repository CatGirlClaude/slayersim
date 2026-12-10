package catgirlclaude.slayersim.ui;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import catgirlclaude.slayersim.ui.menu.SkillsGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuGui;
import catgirlclaude.slayersim.ui.menu.SkyblockMenuItem;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyblockMenuLayoutTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void skyblockMenuSlotIndicesMatchReferenceLayout() {
        assertEquals(13, SkyblockMenuGui.SLOT_PROFILE);

        assertEquals(19, SkyblockMenuGui.SLOT_SKILLS);
        assertEquals(20, SkyblockMenuGui.SLOT_COLLECTIONS);
        assertEquals(21, SkyblockMenuGui.SLOT_RECIPE_BOOK);
        assertEquals(22, SkyblockMenuGui.SLOT_SKYBLOCK_LEVEL);
        assertEquals(23, SkyblockMenuGui.SLOT_QUEST_LOG);
        assertEquals(24, SkyblockMenuGui.SLOT_CALENDAR);
        assertEquals(25, SkyblockMenuGui.SLOT_STORAGE);

        assertEquals(29, SkyblockMenuGui.SLOT_BAGS);
        assertEquals(30, SkyblockMenuGui.SLOT_PETS);
        assertEquals(31, SkyblockMenuGui.SLOT_CRAFTING_TABLE);
        assertEquals(32, SkyblockMenuGui.SLOT_LOADOUTS);
        assertEquals(33, SkyblockMenuGui.SLOT_BANK);

        assertEquals(47, SkyblockMenuGui.SLOT_PRIVATE_ISLAND);
        assertEquals(48, SkyblockMenuGui.SLOT_PROFILES);
        assertEquals(49, SkyblockMenuGui.SLOT_CLOSE);
        assertEquals(50, SkyblockMenuGui.SLOT_SETTINGS);
        assertEquals(51, SkyblockMenuGui.SLOT_BOOSTER_COOKIE);

        Set<Integer> allSlots = Set.of(
                SkyblockMenuGui.SLOT_PROFILE,
                SkyblockMenuGui.SLOT_SKILLS,
                SkyblockMenuGui.SLOT_COLLECTIONS,
                SkyblockMenuGui.SLOT_RECIPE_BOOK,
                SkyblockMenuGui.SLOT_SKYBLOCK_LEVEL,
                SkyblockMenuGui.SLOT_QUEST_LOG,
                SkyblockMenuGui.SLOT_CALENDAR,
                SkyblockMenuGui.SLOT_STORAGE,
                SkyblockMenuGui.SLOT_BAGS,
                SkyblockMenuGui.SLOT_PETS,
                SkyblockMenuGui.SLOT_CRAFTING_TABLE,
                SkyblockMenuGui.SLOT_LOADOUTS,
                SkyblockMenuGui.SLOT_BANK,
                SkyblockMenuGui.SLOT_PRIVATE_ISLAND,
                SkyblockMenuGui.SLOT_PROFILES,
                SkyblockMenuGui.SLOT_CLOSE,
                SkyblockMenuGui.SLOT_SETTINGS,
                SkyblockMenuGui.SLOT_BOOSTER_COOKIE
        );
        assertEquals(18, allSlots.size());
        for (int slot : allSlots) {
            int row = slot / 9;
            assertTrue(row != 0 && row != 4, "Row 0 and Row 4 must remain empty filler panes, found slot " + slot);
        }
    }

    @Test
    void glassPaneFillerHidesTooltipAndMobIconsStayInRange() {
        assertTrue(ServerGui.HIDDEN_TOOLTIP.hideTooltip());

        for (char c : new char[]{
                SkyblockIcons.Pua.MOB_ANIMAL,
                SkyblockIcons.Pua.MOB_ARTHROPOD,
                SkyblockIcons.Pua.MOB_ENDER,
                SkyblockIcons.Pua.MOB_INFERNAL,
                SkyblockIcons.Pua.MOB_UNDEAD
        }) {
            assertTrue(c >= SkyblockIcons.Pua.MOB_RANGE_START && c <= SkyblockIcons.Pua.MOB_RANGE_END);
        }
    }

    @Test
    void skyblockLevelAndStackCountScaleProperly() {
        SkyblockProfile profile = SkyblockProfile.createDefault();
        assertEquals(0, SkyblockMenuGui.computeSkyblockXp(profile));
        assertEquals(0, SkyblockMenuGui.computeSkyblockLevel(profile));
        assertEquals(1, SkyblockMenuGui.levelStackCount(0));

        // Combat 60 (10*5 + 15*10 + 25*20 + 10*30 = 1000 XP) + Slayer 9 x2 (345*2 = 690 XP) = 1690 XP -> Level 16
        profile.setCombatXp(CombatXpManager.getXpForLevel(CombatXpManager.MAX_LEVEL));
        profile.setSlayerXp(SlayerType.ENDERMAN, SlayerType.ENDERMAN.getXpForLevel(9));
        profile.setSlayerXp(SlayerType.BLAZE, SlayerType.BLAZE.getXpForLevel(9));
        assertEquals(1690, SkyblockMenuGui.computeSkyblockXp(profile));
        assertEquals(16, SkyblockMenuGui.computeSkyblockLevel(profile));
        assertEquals(16, SkyblockMenuGui.levelStackCount(16));
        assertEquals(99, SkyblockMenuGui.levelStackCount(250));
    }

    @Test
    void encodeSkinTextureBase64ProducesValidMojangTexturePayload() {
        String encoded = MenuIcons.encodeSkinTextureBase64(MenuIcons.TEX_GLOBE);
        String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        assertEquals(
                "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + MenuIcons.TEX_GLOBE + "\"}}}",
                decoded
        );

        String[] extraHashes = {
                MenuIcons.TEX_TRICK_OR_TREAT_BAG,
                MenuIcons.TEX_RECOMBOBULATOR,
                MenuIcons.TEX_PET_ENDERMAN,
                MenuIcons.TEX_PET_ENDER_DRAGON,
                MenuIcons.TEX_PET_GOLDEN_DRAGON,
                MenuIcons.TEX_PET_BLAZE,
                MenuIcons.TEX_PET_SUBZERO_WISP,
                MenuIcons.TEX_PET_BLACK_CAT
        };
        for (String hash : extraHashes) {
            String json = new String(Base64.getDecoder().decode(MenuIcons.encodeSkinTextureBase64(hash)), StandardCharsets.UTF_8);
            assertEquals("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}", json);
        }
    }

    @Test
    void skillAverageProgressBarLevelColorsAndArrowTypesWork() {
        assertEquals(0.0, SkillsGui.computeSkillAverage(0), 1e-9);
        assertEquals(60.0 / 10.0, SkillsGui.computeSkillAverage(60), 1e-9);

        String bar0 = MenuIcons.progressBar(0.0, MenuIcons.text("0/100 XP", ChatFormatting.AQUA)).getString();
        assertEquals(" ".repeat(25) + " 0/100 XP", bar0);
        String bar50 = MenuIcons.progressBar(50.0, MenuIcons.text("50%", ChatFormatting.YELLOW)).getString();
        assertEquals(" ".repeat(25) + " 50%", bar50);

        assertEquals(ChatFormatting.GRAY, MenuIcons.skyblockLevelColor(0));
        assertEquals(ChatFormatting.WHITE, MenuIcons.skyblockLevelColor(40));
        assertEquals(ChatFormatting.YELLOW, MenuIcons.skyblockLevelColor(80));
        assertEquals(ChatFormatting.GREEN, MenuIcons.skyblockLevelColor(120));
        assertEquals(ChatFormatting.DARK_GREEN, MenuIcons.skyblockLevelColor(160));
        assertEquals(ChatFormatting.AQUA, MenuIcons.skyblockLevelColor(200));
        assertEquals(ChatFormatting.DARK_PURPLE, MenuIcons.skyblockLevelColor(360));
        assertEquals(ChatFormatting.GOLD, MenuIcons.skyblockLevelColor(400));
        assertEquals(ChatFormatting.RED, MenuIcons.skyblockLevelColor(440));
        assertEquals(ChatFormatting.DARK_RED, MenuIcons.skyblockLevelColor(480));

        assertEquals("Bouncy!", ArrowType.BOUNCY.getPassiveName());
        assertEquals("Muscle Freeze", ArrowType.ICY.getPassiveName());
        assertEquals("Defense Reduction", ArrowType.ARMORSHRED.getPassiveName());
        assertEquals("Explosive", ArrowType.EXPLOSIVE.getPassiveName());
        assertEquals("Stuck in goo", ArrowType.GLUE.getPassiveName());
        assertEquals("Skewer", ArrowType.NANSORB.getPassiveName());
        assertTrue(ArrowType.BOUNCY.getPassiveLoreLines().size() >= 3);

        AccessoryBag bag = AccessoryBag.empty();
        bag.saveTuningTemplate(1, Map.of("strength", 50, "crit_damage", 25));
        assertEquals(50, bag.getTuningTemplate(1).get("strength"));
        assertEquals(25, bag.getTuningTemplate(1).get("crit_damage"));
    }

    @Test
    void powerStoneSubtitlesScaledBaseStatsAndUniqueBonusesMatchSkyblock() {
        assertEquals("Starter Power", PowerStone.NONE.getTierSubtitle());
        assertEquals("Intermediate Stone Power", PowerStone.SIGHTED.getTierSubtitle());
        assertEquals("Master Stone Power", PowerStone.HURTFUL.getTierSubtitle());
        assertEquals("Grandiose Stone Power", PowerStone.SLENDER.getTierSubtitle());
        assertEquals("Marvelous Stone Power", PowerStone.SCORCHING.getTierSubtitle());

        StatBlock scaledBase = PowerStone.HURTFUL.computeScaledBaseStats(1000);
        StatBlock total = PowerStone.HURTFUL.computeStats(1000);
        assertEquals(0.0, scaledBase.get(Stat.BONUS_ATTACK_SPEED), 1e-6);
        assertEquals(15.0, total.get(Stat.BONUS_ATTACK_SPEED), 1e-6);
        assertEquals(scaledBase.get(Stat.STRENGTH), total.get(Stat.STRENGTH), 1e-6);
        assertEquals(scaledBase.get(Stat.CRIT_DAMAGE), total.get(Stat.CRIT_DAMAGE), 1e-6);
        assertTrue(total.get(Stat.CRIT_DAMAGE) > total.get(Stat.STRENGTH));

        assertEquals(5.0, PowerStone.SWEET.getUniqueBonus().get(Stat.SPEED), 1e-6);
        assertEquals("+5 Speed", PowerStone.SWEET.getUniqueBonusDescription());
    }

    @Test
    void menuStarSlotDetectionAndClickInputsMatchExpectedBehavior() {
        assertTrue(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.PICKUP));
        assertTrue(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.QUICK_MOVE));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.THROW));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.SWAP));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.CLONE));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.QUICK_CRAFT));
        assertFalse(SkyblockMenuItem.shouldOpenMenuOnClick(ContainerInput.PICKUP_ALL));

        assertFalse(SkyblockMenuItem.isMenuStarSlot(null, null));

        SimpleContainer playerInv = new SimpleContainer(36);
        Slot hotbar8 = new Slot(playerInv, SkyblockMenuItem.HOTBAR_SLOT, 0, 0);
        Slot hotbar0 = new Slot(playerInv, 0, 0, 0);
        hotbar0.set(new ItemStack(Items.STONE));

        assertTrue(SkyblockMenuItem.isMenuStarSlot(hotbar8, playerInv));
        assertFalse(SkyblockMenuItem.isMenuStarSlot(hotbar0, playerInv));

        SimpleContainer chestInv = new SimpleContainer(27);
        Slot chestSlot8 = new Slot(chestInv, SkyblockMenuItem.HOTBAR_SLOT, 0, 0);
        assertFalse(SkyblockMenuItem.isMenuStarSlot(chestSlot8, playerInv));
        chestSlot8.set(SkyblockMenuItem.createMenuStar());
        assertTrue(SkyblockMenuItem.isMenuStarSlot(chestSlot8, playerInv));
    }
}
