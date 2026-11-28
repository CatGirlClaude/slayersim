package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.LoadoutStorage;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PlayerVitals;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.WarpManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Authentic 6x9 (54-slot) Hypixel SkyBlock Menu opened via the locked 9th hotbar slot or {@code /sb}.
 */
public final class SkyblockMenuGui {

    // Row 1
    public static final int SLOT_PROFILE = 13;
    public static final int SLOT_CHOCOLATE_FACTORY = 16;

    // Row 2
    public static final int SLOT_SKILLS = 19;
    public static final int SLOT_COLLECTIONS = 20;
    public static final int SLOT_RECIPE_BOOK = 21;
    public static final int SLOT_SKYBLOCK_LEVEL = 22;
    public static final int SLOT_QUEST_LOG = 23;
    public static final int SLOT_CALENDAR = 24;
    public static final int SLOT_STORAGE = 25;

    // Row 3
    public static final int SLOT_BAGS = 29;
    public static final int SLOT_PETS = 30;
    public static final int SLOT_CRAFTING_TABLE = 31;
    public static final int SLOT_LOADOUTS = 32;
    public static final int SLOT_BANK = 33;

    // Row 5 (bottom row)
    public static final int SLOT_PRIVATE_ISLAND = 47;
    public static final int SLOT_PROFILES = 48;
    public static final int SLOT_CLOSE = 49;
    public static final int SLOT_SETTINGS = 50;
    public static final int SLOT_BOOSTER_COOKIE = 51;

    private static final int[] SLAYER_CUMULATIVE_SB_XP = {0, 15, 30, 45, 60, 85, 120, 170, 245, 345};

    private SkyblockMenuGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        StatBlock stats = StatPipeline.getStats(player);
        PlayerVitals.State vitals = PlayerVitals.getOrCreate(player, stats);

        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());
        int skyblockXp = computeSkyblockXp(profile);
        int skyblockLevel = skyblockXp / 100;
        int xpIntoLevel = skyblockXp % 100;

        int mp = MagicalPower.computeEffectiveMp(profile.getAccessoryBag());
        PowerStone activeStone = PowerStone.fromId(profile.getAccessoryBag().getSelectedPowerStone());
        PetStorage petStorage = profile.getPetStorage();
        String activePet = petStorage.getActivePetId().orElse("None");
        LoadoutStorage loadouts = profile.getLoadoutStorage();
        long clockTime = player.level().getOverworldClockTime();
        IslandId currentIsland = IslandId.fromDimension(player.level().dimension());

        ServerGui gui = new ServerGui(6, Component.literal("SkyBlock Menu"));

        // Row 1
        gui.setSlot(SLOT_PROFILE, MenuIcons.playerHead(
                player,
                "Your SkyBlock Profile",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your equipment, stats, and more!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Health %.0f/%,.0f", SkyblockIcons.HEALTH, vitals.getCurrentHealth(), stats.get(Stat.HEALTH)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Defense %,.0f", SkyblockIcons.DEFENSE, stats.get(Stat.DEFENSE)), ChatFormatting.GREEN),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Strength %,.0f", SkyblockIcons.STRENGTH, stats.get(Stat.STRENGTH)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Speed %.0f", SkyblockIcons.SPEED, stats.get(Stat.SPEED)), ChatFormatting.WHITE),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Crit Chance %.0f%%", SkyblockIcons.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)), ChatFormatting.BLUE),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Crit Damage %,.0f%%", SkyblockIcons.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)), ChatFormatting.BLUE),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Intelligence %,.0f", SkyblockIcons.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)), ChatFormatting.AQUA),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Bonus Attack Speed %.0f%%", SkyblockIcons.ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED)), ChatFormatting.YELLOW),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Ferocity %.0f", SkyblockIcons.FEROCITY, stats.get(Stat.FEROCITY)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Ability Damage %.0f%%", SkyblockIcons.ABILITY_DAMAGE, stats.get(Stat.ABILITY_DAMAGE)), ChatFormatting.RED),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s True Defense %,.0f", SkyblockIcons.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE)), ChatFormatting.WHITE),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Magic Find %.0f", SkyblockIcons.MAGIC_FIND, stats.get(Stat.MAGIC_FIND)), ChatFormatting.AQUA),
                        MenuIcons.plain(String.format(Locale.ROOT, " %s Vitality %.0f", SkyblockIcons.VITALITY, stats.get(Stat.VITALITY)), ChatFormatting.DARK_RED),
                        Component.empty(),
                        MenuIcons.plain("Click to view equipment & stats!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> EquipmentGui.open(p));

        gui.setSlot(SLOT_CHOCOLATE_FACTORY, MenuIcons.texturedHead(
                MenuIcons.TEX_CHOCOLATE_RABBIT,
                "Chocolate Factory",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Build your Chocolate empire and", ChatFormatting.GRAY),
                        MenuIcons.plain("collect Hoppity's Rabbits!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        // Row 2
        gui.setSlot(SLOT_SKILLS, MenuIcons.button(
                Items.DIAMOND_SWORD,
                "Your Skills",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your Skill progression and", ChatFormatting.GRAY),
                        MenuIcons.plain("rewards.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Combat Level: " + combatLevel + "/" + CombatXpManager.MAX_LEVEL, ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> SkillsGui.open(p));

        gui.setSlot(SLOT_COLLECTIONS, MenuIcons.button(
                Items.PAINTING,
                "Collections",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View all of the items available", ChatFormatting.GRAY),
                        MenuIcons.plain("in SkyBlock. Collect more of an", ChatFormatting.GRAY),
                        MenuIcons.plain("item to unlock rewards!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_RECIPE_BOOK, MenuIcons.button(
                Items.BOOK,
                "Recipe Book",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Through your adventure, you will", ChatFormatting.GRAY),
                        MenuIcons.plain("unlock recipes for all kinds of", ChatFormatting.GRAY),
                        MenuIcons.plain("special items!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_SKYBLOCK_LEVEL, MenuIcons.texturedHead(
                MenuIcons.TEX_SKYBLOCK_LEVEL,
                levelStackCount(skyblockLevel),
                "SkyBlock Leveling",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Your SkyBlock Level: [" + skyblockLevel + "]", ChatFormatting.GRAY),
                        MenuIcons.plain("Progress: " + xpIntoLevel + "/100 XP", ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Derived from Combat & Slayer levels.", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_QUEST_LOG, MenuIcons.button(
                Items.WRITABLE_BOOK,
                "Quest Log",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your active quests,", ChatFormatting.GRAY),
                        MenuIcons.plain("progress, and rewards.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_CALENDAR, MenuIcons.button(
                Items.CLOCK,
                "Calendar and Events",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View the SkyBlock Calendar,", ChatFormatting.GRAY),
                        MenuIcons.plain("upcoming events, and seasons!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Date: " + ScoreboardManager.formatSkyblockDate(clockTime), ChatFormatting.YELLOW),
                        MenuIcons.plain("Time: " + ScoreboardManager.formatSkyblockTime(clockTime), ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_STORAGE, MenuIcons.button(
                Items.CHEST,
                "Storage",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Store global items that you want", ChatFormatting.GRAY),
                        MenuIcons.plain("to access at any time from", ChatFormatting.GRAY),
                        MenuIcons.plain("anywhere here.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        // Row 3
        gui.setSlot(SLOT_BAGS, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Your Bags",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Open your specialized bags, such", ChatFormatting.GRAY),
                        MenuIcons.plain("as the Accessory Bag and Quiver.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(String.format(Locale.ROOT, "Magical Power: %,d (%s)", mp, activeStone.getDisplayName()), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> BagsGui.open(p));

        gui.setSlot(SLOT_PETS, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and manage all of your", ChatFormatting.GRAY),
                        MenuIcons.plain("Pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Selected Pet: " + activePet, ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> PetsGui.open(p));

        gui.setSlot(SLOT_CRAFTING_TABLE, MenuIcons.button(
                Items.CRAFTING_TABLE,
                "Crafting Table",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Opens the crafting grid.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> openPortableCraftingTable(p));

        gui.setSlot(SLOT_LOADOUTS, MenuIcons.button(
                Items.BARREL,
                "Loadouts",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Save and swap complete combat", ChatFormatting.GRAY),
                        MenuIcons.plain("setups across armor, equipment,", ChatFormatting.GRAY),
                        MenuIcons.plain("hotbar, Magical Power, and pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Saved Loadouts: " + loadouts.size() + "/" + LoadoutStorage.MAX_LOADOUTS, ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> LoadoutGui.open(p));

        gui.setSlot(SLOT_BANK, MenuIcons.texturedHead(
                MenuIcons.TEX_PERSONAL_BANK,
                "Personal Bank",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Contact your Banker from", ChatFormatting.GRAY),
                        MenuIcons.plain("anywhere.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(String.format(Locale.ROOT, "Purse: %,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        // Row 5 (Bottom Row)
        String warpShortcutTarget = currentIsland == IslandId.PRIVATE_ISLAND ? "Hub" : "Private Island";
        gui.setSlot(SLOT_PRIVATE_ISLAND, MenuIcons.texturedHead(
                MenuIcons.TEX_GLOBE,
                "Fast Travel",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Teleport to islands you've", ChatFormatting.GRAY),
                        MenuIcons.plain("already unlocked.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click to open Fast Travel!", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-Click to warp to " + warpShortcutTarget + "!", ChatFormatting.AQUA)
                )
        ), (p, slot, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                p.closeContainer();
                IslandId island = IslandId.fromDimension(p.level().dimension());
                WarpManager.warp(p, island == IslandId.PRIVATE_ISLAND ? "hub" : "is");
            } else {
                WarpGui.open(p);
            }
        });

        gui.setSlot(SLOT_PROFILES, MenuIcons.button(
                Items.NAME_TAG,
                "Profile Management",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("You can have multiple SkyBlock", ChatFormatting.GRAY),
                        MenuIcons.plain("profiles at the same time.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_CLOSE, MenuIcons.button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Close this menu", ChatFormatting.GRAY))
        ), (p, slot, action) -> p.closeContainer());

        gui.setSlot(SLOT_SETTINGS, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and edit your SkyBlock", ChatFormatting.GRAY),
                        MenuIcons.plain("settings.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> SettingsGui.open(p));

        gui.setSlot(SLOT_BOOSTER_COOKIE, MenuIcons.button(
                Items.COOKIE,
                "Booster Cookie",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Obtain the Cookie Buff from", ChatFormatting.GRAY),
                        MenuIcons.plain("Elizabeth in the Hub!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static int computeSkyblockXp(SkyblockProfile profile) {
        int combatLevel = CombatXpManager.getLevelForXp(profile.getCombatXp());
        int xp = 0;
        for (int lvl = 1; lvl <= combatLevel; lvl++) {
            if (lvl <= 10) {
                xp += 5;
            } else if (lvl <= 25) {
                xp += 10;
            } else if (lvl <= 50) {
                xp += 20;
            } else {
                xp += 30;
            }
        }
        for (SlayerType type : SlayerType.values()) {
            int slayerLvl = Math.clamp(profile.getSlayerLevel(type), 0, SLAYER_CUMULATIVE_SB_XP.length - 1);
            xp += SLAYER_CUMULATIVE_SB_XP[slayerLvl];
        }
        return xp;
    }

    public static int computeSkyblockLevel(SkyblockProfile profile) {
        return computeSkyblockXp(profile) / 100;
    }

    public static int levelStackCount(int skyblockLevel) {
        return Math.clamp(Math.max(1, skyblockLevel), 1, 99);
    }

    private static void openPortableCraftingTable(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new CraftingMenu(
                        containerId,
                        playerInventory,
                        ContainerLevelAccess.create(p.level(), p.blockPosition())
                ) {
                    @Override
                    public boolean stillValid(Player p) {
                        return true;
                    }
                },
                Component.literal("Crafting Table")
        ));
    }
}
