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
import java.util.Optional;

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
        double skillAvg = SkillsGui.computeSkillAverage(combatLevel);
        int skyblockXp = computeSkyblockXp(profile);
        int skyblockLevel = skyblockXp / 100;
        int xpIntoLevel = skyblockXp % 100;
        ChatFormatting levelColor = MenuIcons.skyblockLevelColor(skyblockLevel);

        int mp = MagicalPower.computeEffectiveMp(profile.getAccessoryBag());
        PowerStone activeStone = PowerStone.fromId(profile.getAccessoryBag().getSelectedPowerStone());
        Optional<PetStorage.PetRecord> activePet = profile.getPetStorage().getActivePet();
        Component selectedPetLine = activePet
                .map(pet -> MenuIcons.kv("Selected pet",
                        PetsGui.displayName(pet.petTypeId()),
                        PetsGui.rarityColor(pet.rarity())))
                .orElseGet(() -> MenuIcons.kv("Selected pet", "None", ChatFormatting.RED));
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
                        MenuIcons.plain("View your equipment, stats,", ChatFormatting.GRAY),
                        MenuIcons.plain("and more!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text(" " + Stat.HEALTH.getIcon() + " Health ", Stat.HEALTH.getColor()),
                                MenuIcons.text(String.format(Locale.ROOT, "%,.0f", vitals.getCurrentHealth())
                                        + "/" + String.format(Locale.ROOT, "%,.0f", stats.get(Stat.HEALTH)), ChatFormatting.WHITE)
                        ),
                        MenuIcons.statLine(Stat.DEFENSE, stats.get(Stat.DEFENSE)),
                        MenuIcons.statLine(Stat.SPEED, stats.get(Stat.SPEED)),
                        MenuIcons.statLine(Stat.STRENGTH, stats.get(Stat.STRENGTH)),
                        MenuIcons.statLine(Stat.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)),
                        MenuIcons.statLine(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)),
                        MenuIcons.statLine(Stat.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)),
                        MenuIcons.statLine(Stat.BONUS_ATTACK_SPEED, stats.get(Stat.BONUS_ATTACK_SPEED)),
                        MenuIcons.statLine(Stat.ABILITY_DAMAGE, stats.get(Stat.ABILITY_DAMAGE)),
                        MenuIcons.statLine(Stat.TRUE_DEFENSE, stats.get(Stat.TRUE_DEFENSE)),
                        MenuIcons.statLine(Stat.FEROCITY, stats.get(Stat.FEROCITY)),
                        MenuIcons.statLine(Stat.MAGIC_FIND, stats.get(Stat.MAGIC_FIND)),
                        MenuIcons.statLine(Stat.VITALITY, stats.get(Stat.VITALITY)),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> EquipmentGui.open(p));

        gui.setSlot(SLOT_CHOCOLATE_FACTORY, MenuIcons.texturedHead(
                MenuIcons.TEX_CHOCOLATE_RABBIT,
                "Chocolate Factory",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Create your very own chocolate", ChatFormatting.GRAY),
                        MenuIcons.plain("empire by clicking, upgrading,", ChatFormatting.GRAY),
                        MenuIcons.plain("and finding Rabbits!", ChatFormatting.GRAY),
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
                        MenuIcons.line(
                                MenuIcons.text(String.format(Locale.ROOT, "%.2f Skill Avg. ", skillAvg), ChatFormatting.GOLD),
                                MenuIcons.text("(non-cosmetic)", ChatFormatting.DARK_GRAY)
                        ),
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
                        MenuIcons.plain("item to unlock rewards on your", ChatFormatting.GRAY),
                        MenuIcons.plain("way to becoming a master of", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock!", ChatFormatting.GRAY),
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
                        MenuIcons.plain("special items! You can view how", ChatFormatting.GRAY),
                        MenuIcons.plain("to craft these items here.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_SKYBLOCK_LEVEL, MenuIcons.texturedHead(
                MenuIcons.TEX_SKYBLOCK_LEVEL,
                levelStackCount(skyblockLevel),
                MenuIcons.text("SkyBlock Leveling", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Your SkyBlock Level represents", ChatFormatting.GRAY),
                        MenuIcons.plain("your overall progress and grants", ChatFormatting.GRAY),
                        MenuIcons.plain("permanent Health & Strength!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Your SkyBlock Level: ", ChatFormatting.GRAY),
                                MenuIcons.text("[", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(Integer.toString(skyblockLevel), levelColor),
                                MenuIcons.text("]", ChatFormatting.DARK_GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Progress to Level " + (skyblockLevel + 1) + ": ", ChatFormatting.GRAY),
                                MenuIcons.text(xpIntoLevel + "%", ChatFormatting.AQUA)
                        ),
                        MenuIcons.progressBar(xpIntoLevel, MenuIcons.line(
                                MenuIcons.text(Integer.toString(xpIntoLevel), ChatFormatting.AQUA),
                                MenuIcons.text("/", ChatFormatting.DARK_AQUA),
                                MenuIcons.text("100 XP", ChatFormatting.AQUA)
                        )),
                        Component.empty(),
                        MenuIcons.plain("Derived from Combat & Slayer XP.", ChatFormatting.DARK_GRAY)
                ),
                false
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
                        MenuIcons.kv("SkyBlock Date", ScoreboardManager.formatSkyblockDate(clockTime), ChatFormatting.YELLOW),
                        MenuIcons.kv("Time", ScoreboardManager.formatSkyblockTime(clockTime), ChatFormatting.AQUA),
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
                        MenuIcons.plain("as the Accessory Bag, Potion", ChatFormatting.GRAY),
                        MenuIcons.plain("Bag, Quiver, Fishing Bag, and", ChatFormatting.GRAY),
                        MenuIcons.plain("Sack of Sacks!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Magical Power: ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d", mp), ChatFormatting.GOLD),
                                MenuIcons.text(" (" + activeStone.getDisplayName() + ")", ChatFormatting.YELLOW)
                        ),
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
                        MenuIcons.plain("Level up your pets faster by", ChatFormatting.GRAY),
                        MenuIcons.plain("gaining xp in their favorite", ChatFormatting.GRAY),
                        MenuIcons.plain("skill!", ChatFormatting.GRAY),
                        Component.empty(),
                        selectedPetLine,
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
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
                        MenuIcons.plain("Swap between your saved combat", ChatFormatting.GRAY),
                        MenuIcons.plain("setups including Armor,", ChatFormatting.GRAY),
                        MenuIcons.plain("Equipment, Magical Power,", ChatFormatting.GRAY),
                        MenuIcons.plain("and Pets.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Saved Loadouts: ", ChatFormatting.GRAY),
                                MenuIcons.text(Integer.toString(loadouts.size()), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(Integer.toString(LoadoutStorage.MAX_LOADOUTS), ChatFormatting.YELLOW)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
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
                        MenuIcons.kv("Cooldown", "0s", ChatFormatting.YELLOW),
                        MenuIcons.kv("Purse", String.format(Locale.ROOT, "%,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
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
                        MenuIcons.plain("Click to pick location!", ChatFormatting.YELLOW),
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
                        MenuIcons.plain("Each profile has its own island,", ChatFormatting.GRAY),
                        MenuIcons.plain("inventory, quest log,...", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Profile", "Sandbox", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(SLOT_CLOSE, MenuIcons.button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of()
        ), (p, slot, action) -> p.closeContainer());

        gui.setSlot(SLOT_SETTINGS, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and edit your SkyBlock", ChatFormatting.GRAY),
                        MenuIcons.plain("settings.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> SettingsGui.open(p));

        gui.setSlot(SLOT_BOOSTER_COOKIE, MenuIcons.button(
                Items.COOKIE,
                "Booster Cookie",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Obtain the ", ChatFormatting.GRAY),
                                MenuIcons.text("Cookie Buff", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text(" from", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("booster cookies in the hub's", ChatFormatting.GRAY),
                        MenuIcons.plain("community shop.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status", "Not active!", ChatFormatting.RED),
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
