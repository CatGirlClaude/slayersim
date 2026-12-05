package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.crafting.CarpentryManager;
import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.WarpManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 1:1 Hypixel SkyBlock Menu (6x9, 54 slots) opened via the 9th hotbar slot or {@code /sb}.
 */
public final class SkyblockMenuGui {

    // Row 1
    public static final int SLOT_PROFILE = 13;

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

        double skillAvg = SkillsGui.computeSkillAverage(profile);
        int skyblockXp = computeSkyblockXp(profile);
        int skyblockLevel = skyblockXp / 100;
        int xpIntoLevel = skyblockXp % 100;
        ChatFormatting levelColor = MenuIcons.skyblockLevelColor(skyblockLevel);

        Optional<PetStorage.PetRecord> activePet = profile.getPetStorage().getActivePet();
        long clockTime = player.level().getOverworldClockTime();

        ServerGui gui = new ServerGui(6, Component.literal("SkyBlock Menu"));

        // Row 1: Slot 13 — Stats & Equipment
        gui.setSlot(SLOT_PROFILE, MenuIcons.playerHead(
                player,
                "Stats & Equipment",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View your equipment, stats,", ChatFormatting.GRAY),
                        MenuIcons.plain("achievements, and more!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.statLine(Stat.SPEED, stats.get(Stat.SPEED)),
                        MenuIcons.statLine(Stat.STRENGTH, stats.get(Stat.STRENGTH)),
                        MenuIcons.statLine(Stat.DEFENSE, stats.get(Stat.DEFENSE)),
                        MenuIcons.statLine(Stat.CRIT_DAMAGE, stats.get(Stat.CRIT_DAMAGE)),
                        MenuIcons.statLine(Stat.CRIT_CHANCE, stats.get(Stat.CRIT_CHANCE)),
                        MenuIcons.statLine(Stat.HEALTH, stats.get(Stat.HEALTH)),
                        MenuIcons.statLine(Stat.INTELLIGENCE, stats.get(Stat.INTELLIGENCE)),
                        MenuIcons.plain(" and more...", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /stats", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> EquipmentGui.open(p));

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
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f Skill Avg. ", skillAvg), ChatFormatting.GOLD),
                                MenuIcons.text("(non-cosmetic)", ChatFormatting.DARK_GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /skills.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> SkillsGui.open(p));

        CollectionRegistry.loadDefaults();
        List<CollectionDef> regularCollections = CollectionRegistry.allRegular();
        int unlockedCollections = 0;
        for (CollectionDef def : regularCollections) {
            if (profile.getCollectionAmount(def.id()) > 0L) {
                unlockedCollections++;
            }
        }
        double collectionsPct = regularCollections.isEmpty()
                ? 0.0
                : (unlockedCollections * 100.0) / regularCollections.size();

        gui.setSlot(SLOT_COLLECTIONS, MenuIcons.button(
                Items.PAINTING,
                "Collections",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View all of the items available in", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock. Collect more of an item to", ChatFormatting.GRAY),
                        MenuIcons.plain("unlock rewards on your way to", ChatFormatting.GRAY),
                        MenuIcons.plain("becoming a master of SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Collections Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f", collectionsPct), ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.skyblockBar(collectionsPct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text(String.valueOf(unlockedCollections), ChatFormatting.YELLOW),
                                        MenuIcons.text("/", ChatFormatting.GOLD),
                                        MenuIcons.text(String.valueOf(regularCollections.size()), ChatFormatting.YELLOW)
                                )),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /collection.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> CollectionsGui.open(p));

        RecipeRegistry.loadDefaults();
        var allRecipes = RecipeRegistry.all();
        int unlockedRecipes = 0;
        for (SkyblockRecipe r : allRecipes) {
            if (r.isUnlocked(profile)) {
                unlockedRecipes++;
            }
        }
        double recipesPct = allRecipes.isEmpty() ? 0.0 : (unlockedRecipes * 100.0) / allRecipes.size();

        gui.setSlot(SLOT_RECIPE_BOOK, MenuIcons.button(
                Items.BOOK,
                "Recipe Book",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Through your adventure, you will", ChatFormatting.GRAY),
                        MenuIcons.plain("unlock recipes for all kinds of", ChatFormatting.GRAY),
                        MenuIcons.plain("special items! You can view how to", ChatFormatting.GRAY),
                        MenuIcons.plain("craft these items here.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Recipes Unlocked: ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%.1f", recipesPct), ChatFormatting.YELLOW),
                                MenuIcons.text("%", ChatFormatting.GOLD)
                        ),
                        MenuIcons.skyblockBar(recipesPct, 25, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text(String.valueOf(unlockedRecipes), ChatFormatting.YELLOW),
                                        MenuIcons.text("/", ChatFormatting.GOLD),
                                        MenuIcons.text(MenuIcons.formatCompactNumber(allRecipes.size()), ChatFormatting.YELLOW)
                                )),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /recipes.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> RecipeBookGui.open(p));

        gui.setSlot(SLOT_SKYBLOCK_LEVEL, MenuIcons.texturedHead(
                MenuIcons.TEX_SKYBLOCK_LEVEL,
                1,
                MenuIcons.text("SkyBlock Leveling", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Your SkyBlock Level: ", ChatFormatting.GRAY),
                                MenuIcons.text("[", ChatFormatting.DARK_GRAY),
                                MenuIcons.text(Integer.toString(skyblockLevel), levelColor),
                                MenuIcons.text("]", ChatFormatting.DARK_GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Determine how far you've", ChatFormatting.GRAY),
                        MenuIcons.plain("progressed in SkyBlock and earn", ChatFormatting.GRAY),
                        MenuIcons.plain("rewards from completing unique", ChatFormatting.GRAY),
                        MenuIcons.plain("tasks.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Progress to Level " + (skyblockLevel + 1) + ":", ChatFormatting.GRAY),
                        MenuIcons.skyblockBar(xpIntoLevel, 25, ChatFormatting.DARK_AQUA, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text(Integer.toString(xpIntoLevel), ChatFormatting.AQUA),
                                        MenuIcons.text("/", ChatFormatting.DARK_AQUA),
                                        MenuIcons.text("100 XP", ChatFormatting.AQUA)
                                )),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /levels", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                ),
                false
        ));

        gui.setSlot(SLOT_QUEST_LOG, MenuIcons.button(
                Items.WRITABLE_BOOK,
                "Quests & Chapters",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Each island has its own series of", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("Chapters ", ChatFormatting.AQUA),
                                MenuIcons.text("for you to complete!", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Complete tasks within a Chapter to", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("earn small ", ChatFormatting.GRAY),
                                MenuIcons.text("rewards", ChatFormatting.GOLD),
                                MenuIcons.text(", or complete", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("entire Chapters to earn big ones!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Some islands also have ", ChatFormatting.GRAY),
                                MenuIcons.text("Quests ", ChatFormatting.GREEN),
                                MenuIcons.text("for", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("you to complete! Some items can only", ChatFormatting.GRAY),
                        MenuIcons.plain("be obtained through Quests.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(SLOT_CALENDAR, MenuIcons.button(
                Items.CLOCK,
                "Calendar and Events",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View the SkyBlock Calendar, upcoming", ChatFormatting.GRAY),
                        MenuIcons.plain("events, and event rewards!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Date", ScoreboardManager.formatSkyblockDate(clockTime), ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /calendar", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(SLOT_STORAGE, MenuIcons.button(
                Items.CHEST,
                "Storage",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Store global items that you want to", ChatFormatting.GRAY),
                        MenuIcons.plain("access at any time from anywhere", ChatFormatting.GRAY),
                        MenuIcons.plain("here.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /storage", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        // Row 3
        gui.setSlot(SLOT_BAGS, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Your Bags",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Different bags allow you to store", ChatFormatting.GRAY),
                        MenuIcons.plain("many different items inside!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /bags", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> BagsGui.open(p));

        List<Component> petLore = new ArrayList<>();
        petLore.add(MenuIcons.plain("View and manage all of your Pets.", ChatFormatting.GRAY));
        petLore.add(Component.empty());
        petLore.add(MenuIcons.plain("Level up your pets faster by gaining", ChatFormatting.GRAY));
        petLore.add(MenuIcons.plain("XP in their favorite skill!", ChatFormatting.GRAY));
        petLore.add(Component.empty());
        if (activePet.isPresent()) {
            PetStorage.PetRecord pet = activePet.get();
            petLore.add(MenuIcons.kv("Selected pet",
                    PetsGui.displayName(pet.petTypeId()),
                    PetsGui.rarityColor(pet.rarity())));
            petLore.add(Component.empty());
            petLore.add(MenuIcons.bold("MAX LEVEL", ChatFormatting.AQUA));
        } else {
            petLore.add(MenuIcons.kv("Selected pet", "None", ChatFormatting.RED));
        }
        petLore.add(Component.empty());
        petLore.add(MenuIcons.plain("Also accessible via /pets.", ChatFormatting.DARK_GRAY));
        petLore.add(Component.empty());
        petLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

        gui.setSlot(SLOT_PETS, MenuIcons.button(
                Items.BONE,
                "Pets",
                ChatFormatting.GREEN,
                petLore
        ), (p, slot, action) -> PetsGui.open(p));

        gui.setSlot(SLOT_CRAFTING_TABLE, MenuIcons.button(
                Items.CRAFTING_TABLE,
                "Crafting Table",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Opens the crafting grid.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /craft", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> CraftingGui.open(p));

        gui.setSlot(SLOT_LOADOUTS, MenuIcons.button(
                Items.BARREL,
                "Loadouts",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and edit preset armor and", ChatFormatting.GRAY),
                        MenuIcons.plain("equipment sets with other settings to", ChatFormatting.GRAY),
                        MenuIcons.plain("make switching activities easy.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /loadouts", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> LoadoutGui.open(p));

        gui.setSlot(SLOT_BANK, MenuIcons.texturedHead(
                MenuIcons.TEX_PERSONAL_BANK,
                "Personal Bank",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Contact your Banker from anywhere.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("No cooldown!", ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /bank", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ));

        // Row 5 (Bottom Row)
        gui.setSlot(SLOT_PRIVATE_ISLAND, MenuIcons.texturedHead(
                MenuIcons.TEX_FAST_TRAVEL,
                "Fast Travel",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Teleport to islands you've already", ChatFormatting.GRAY),
                        MenuIcons.plain("visited.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /warp", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to pick location!", ChatFormatting.YELLOW)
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
                        MenuIcons.plain("inventory, quest log...", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Profiles: ", ChatFormatting.GRAY),
                                MenuIcons.text("1", ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text("1", ChatFormatting.YELLOW)
                        ),
                        MenuIcons.kv("Playing on", "SkyBlock", ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Play with friends using /coopadd <name>!", ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /profiles", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(SLOT_CLOSE, MenuIcons.closeButton(), (p, slot, action) -> p.closeContainer());

        gui.setSlot(SLOT_SETTINGS, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Settings",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View and edit your SkyBlock settings.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /viewsettings.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> SettingsGui.open(p));

        gui.setSlot(SLOT_BOOSTER_COOKIE, MenuIcons.button(
                Items.COOKIE,
                MenuIcons.text("Booster Cookie", ChatFormatting.GOLD),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Obtain the ", ChatFormatting.GRAY),
                                MenuIcons.text("Cookie Buff", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text(" from Booster", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("Cookies in the hub's Community Shop.", ChatFormatting.GRAY),
                        Component.empty(),
                        profile.isSandboxMode()
                                ? MenuIcons.kv("Duration", "Unlimited", ChatFormatting.GREEN)
                                : MenuIcons.kv("Duration", "Not active!", ChatFormatting.RED),
                        MenuIcons.kv("Bits Available", "0", ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /boostercookie", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                ),
                profile.isSandboxMode()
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
        xp += CarpentryManager.computeTotalSkyblockXp(profile.getSkillLevel(SkillType.CARPENTRY));
        if (!profile.getCollectionStorage().getAmountsView().isEmpty()) {
            CollectionRegistry.loadDefaults();
            for (CollectionDef def : CollectionRegistry.allRegular()) {
                long amt = profile.getCollectionAmount(def.id());
                if (amt > 0L) {
                    xp += def.getUnlockedSkyblockXp(amt);
                }
            }
        }
        return xp;
    }

    public static int computeSkyblockLevel(SkyblockProfile profile) {
        return computeSkyblockXp(profile) / 100;
    }

    public static int levelStackCount(int skyblockLevel) {
        return Math.clamp(Math.max(1, skyblockLevel), 1, 99);
    }
}
