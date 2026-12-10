package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.crafting.RecipeRegistry;
import catgirlclaude.slayersim.crafting.SkyblockRecipe;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.SlayerStorage;
import catgirlclaude.slayersim.data.SlayerStorage.ActiveQuest;
import catgirlclaude.slayersim.data.SlayerStorage.SlayerQuestPhase;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.slayer.SlayerDropTable;
import catgirlclaude.slayersim.slayer.SlayerDropTable.DropDef;
import catgirlclaude.slayersim.slayer.SlayerQuestManager;
import catgirlclaude.slayersim.slayer.SlayerRewards;
import catgirlclaude.slayersim.slayer.SlayerRewards.LevelRewardDef;
import catgirlclaude.slayersim.slayer.SlayerTierDef;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.ServerSignInput;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * 1:1 Hypixel SkyBlock Maddox "Slayer" menu ({@code reference/guis/338_slayer.md}),
 * boss tier selection ({@code 339_voidgloom_seraph.md}),
 * boss leveling rewards ({@code 344_enderman_slayer_lvl_rewards.md}),
 * boss drops ({@code 347_voidgloom_seraph_drops.md}),
 * slayer recipes ({@code 350_voidgloom_seraph_recipes.md}),
 * and RNG Meter ({@code 353_voidgloom_seraph_rng_meter.md}).
 */
public final class MaddoxGui {

    private static final String TEX_RESET_RNG_DROP =
            "7c8489c03357d6d6abd9f4a3bd8824eb0f2841685ade95ff987ebe15b2e65fad";

    private static final int[] LEVEL_REWARD_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20};

    private static final int[] DROPS_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private static final int[] RECIPES_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40
    };

    private static final int[] RNG_METER_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private record SlayerRecipeEntry(
            String itemId,
            String displayName,
            ChatFormatting nameColor,
            Supplier<Item> fallbackIcon,
            int requiredSlayerLevel
    ) {
    }

    private static final List<SlayerRecipeEntry> ENDERMAN_RECIPES = List.of(
            new SlayerRecipeEntry("NULL_OVOID", "Null Ovoid", ChatFormatting.BLUE, () -> Items.PAPER, 2),
            new SlayerRecipeEntry("SOULFLOW", "Soulflow", ChatFormatting.BLUE, () -> Items.PAPER, 2),
            new SlayerRecipeEntry("SOULFLOW_PILE", "Soulflow Pile", ChatFormatting.GREEN, () -> Items.PLAYER_HEAD, 2),
            new SlayerRecipeEntry("LESSER_SOULFLOW_ENGINE", "Lesser Soulflow Engine", ChatFormatting.BLUE, () -> Items.PLAYER_HEAD, 2),
            new SlayerRecipeEntry("VOIDEDGE_KATANA", "Voidedge Katana", ChatFormatting.BLUE, () -> Items.BLAZE_ROD, 3),
            new SlayerRecipeEntry("FINAL_DESTINATION_HELMET", "Final Destination Helmet", ChatFormatting.GOLD, () -> Items.PLAYER_HEAD, 3),
            new SlayerRecipeEntry("FINAL_DESTINATION_CHESTPLATE", "Final Destination Chestplate", ChatFormatting.GOLD, () -> Items.LEATHER_CHESTPLATE, 3),
            new SlayerRecipeEntry("FINAL_DESTINATION_LEGGINGS", "Final Destination Leggings", ChatFormatting.GOLD, () -> Items.LEATHER_LEGGINGS, 3),
            new SlayerRecipeEntry("FINAL_DESTINATION_BOOTS", "Final Destination Boots", ChatFormatting.GOLD, () -> Items.LEATHER_BOOTS, 3),
            new SlayerRecipeEntry("SOUL_ESOWARD", "Soul Esoward", ChatFormatting.BLUE, () -> Items.BIRCH_SAPLING, 3),
            new SlayerRecipeEntry("TRAVEL_SCROLL_VOID_SEPULTURE", "Travel Scroll to the Void Sepulture", ChatFormatting.DARK_PURPLE, () -> Items.MAP, 4),
            new SlayerRecipeEntry("VOIDLING_GENERATOR_1", "Voidling Minion I", ChatFormatting.BLUE, () -> Items.PLAYER_HEAD, 4),
            new SlayerRecipeEntry("VORPAL_KATANA", "Vorpal Katana", ChatFormatting.DARK_PURPLE, () -> Items.BLAZE_ROD, 5),
            new SlayerRecipeEntry("JUJU_SHORTBOW", "Juju Shortbow", ChatFormatting.DARK_PURPLE, () -> Items.BOW, 5),
            new SlayerRecipeEntry("SOULFLOW_BATTERY", "Soulflow Battery", ChatFormatting.BLUE, () -> Items.PLAYER_HEAD, 5),
            new SlayerRecipeEntry("SOULFLOW_ENGINE", "Soulflow Engine", ChatFormatting.DARK_PURPLE, () -> Items.PLAYER_HEAD, 5),
            new SlayerRecipeEntry("GLOOMLOCK_GRIMOIRE", "Gloomlock Grimoire", ChatFormatting.DARK_PURPLE, () -> Items.BOOK, 5),
            new SlayerRecipeEntry("ATOMSPLIT_KATANA", "Atomsplit Katana", ChatFormatting.GOLD, () -> Items.BLAZE_ROD, 6),
            new SlayerRecipeEntry("ASPECT_OF_THE_VOID", "Aspect of the Void", ChatFormatting.DARK_PURPLE, () -> Items.DIAMOND_SHOVEL, 6),
            new SlayerRecipeEntry("GYROKINETIC_WAND", "Gyrokinetic Wand", ChatFormatting.DARK_PURPLE, () -> Items.BLAZE_ROD, 6),
            new SlayerRecipeEntry("SINSEEKER_SCYTHE", "Sinseeker Scythe", ChatFormatting.DARK_PURPLE, () -> Items.GOLDEN_HOE, 6),
            new SlayerRecipeEntry("ETHERWARP_CONDUIT", "Etherwarp Conduit", ChatFormatting.DARK_PURPLE, () -> Items.PLAYER_HEAD, 7),
            new SlayerRecipeEntry("SOULFLOW_SUPERCELL", "Soulflow Supercell", ChatFormatting.DARK_PURPLE, () -> Items.PLAYER_HEAD, 7),
            new SlayerRecipeEntry("ENDER_RELIC", "Ender Relic", ChatFormatting.GOLD, () -> Items.PLAYER_HEAD, 7),
            new SlayerRecipeEntry("TERMINATOR", "Terminator", ChatFormatting.GOLD, () -> Items.BOW, 7)
    );

    private MaddoxGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, false);
    }

    public static void open(ServerPlayer player, boolean fromCombatSkill) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        ServerGui gui = new ServerGui(4, Component.literal("Slayer"));

        ActiveQuest activeQuest = storage.getActiveQuest();
        if (activeQuest != null) {
            populateActiveQuestRow(gui, activeQuest, fromCombatSkill);
        } else {
            populateBossCardsRow(gui, profile, fromCombatSkill);
        }

        // Row 3 (slots 27..35)
        if (fromCombatSkill) {
            gui.setSlot(27, MenuIcons.backButton("Combat Skill"), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                SkillsGui.openSkill(p, SkillType.COMBAT);
            });
        }

        boolean autoUnlocked = SlayerRewards.isAutoSlayerUnlocked(profile);
        boolean autoEnabled = storage.isAutoSlayerEnabled();
        List<Component> autoLore = new ArrayList<>();
        autoLore.add(MenuIcons.line(
                MenuIcons.text("Upon defeating a boss, ", ChatFormatting.GRAY),
                MenuIcons.text("automatically", ChatFormatting.GREEN)
        ));
        autoLore.add(MenuIcons.plain("completes the quest and starts", ChatFormatting.GRAY));
        autoLore.add(MenuIcons.plain("another of the same type if you", ChatFormatting.GRAY));
        autoLore.add(MenuIcons.line(
                MenuIcons.text("have enough ", ChatFormatting.GRAY),
                MenuIcons.text("coins ", ChatFormatting.GOLD),
                MenuIcons.text("in your purse or", ChatFormatting.GRAY)
        ));
        autoLore.add(MenuIcons.plain("bank.", ChatFormatting.GRAY));
        autoLore.add(Component.empty());
        autoLore.add(MenuIcons.kv(
                "Currently",
                autoEnabled ? "Enabled" : "Disabled",
                autoEnabled ? ChatFormatting.GREEN : ChatFormatting.RED
        ));
        autoLore.add(Component.empty());
        if (!autoUnlocked) {
            autoLore.add(MenuIcons.plain("Requires Slayer Bonus LVL 6!", ChatFormatting.RED));
        } else {
            autoLore.add(MenuIcons.plain(autoEnabled ? "Click to disable!" : "Click to enable!", ChatFormatting.YELLOW));
        }

        gui.setSlot(28, MenuIcons.button(
                autoEnabled ? Items.DYE.lime() : Items.DYE.gray(),
                "Auto-Slayer",
                ChatFormatting.AQUA,
                autoLore
        ), (p, s, a) -> {
            SkyblockProfile pProfile = ProfileManager.getProfile(p);
            if (!SlayerRewards.isAutoSlayerUnlocked(pProfile)) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(MenuIcons.plain(
                        "Reach LVL 6 in Zombie, Spider, and Wolf Slayers (or enable Sandbox Mode) to use Auto-Slayer!",
                        ChatFormatting.RED));
                return;
            }
            MenuIcons.playClickSound(p);
            SlayerStorage pStorage = pProfile.getSlayerStorage();
            pStorage.setAutoSlayerEnabled(!pStorage.isAutoSlayerEnabled());
            pProfile.markDirty();
            open(p, fromCombatSkill);
        });

        gui.setSlot(29, MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                "Slayer Leaderboards",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Ultimate bragging rights", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Revenant Horror", String.format(Locale.ROOT, "%,d XP", profile.getSlayerXp(SlayerType.ZOMBIE)), ChatFormatting.GREEN),
                        MenuIcons.kv("Tarantula Broodfather", String.format(Locale.ROOT, "%,d XP", profile.getSlayerXp(SlayerType.SPIDER)), ChatFormatting.GREEN),
                        MenuIcons.kv("Sven Packmaster", String.format(Locale.ROOT, "%,d XP", profile.getSlayerXp(SlayerType.WOLF)), ChatFormatting.GREEN),
                        MenuIcons.kv("Voidgloom Seraph", String.format(Locale.ROOT, "%,d XP", profile.getSlayerXp(SlayerType.ENDERMAN)), ChatFormatting.GREEN),
                        MenuIcons.kv("Riftstalker Bloodfiend", "N/A", ChatFormatting.GRAY),
                        MenuIcons.kv("Inferno Demonlord", String.format(Locale.ROOT, "%,d XP", profile.getSlayerXp(SlayerType.BLAZE)), ChatFormatting.GREEN)
                )
        ));

        gui.setSlot(31, MenuIcons.closeButton(), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            p.closeContainer();
        });

        int combatWisdomBonus = SlayerRewards.computeGlobalCombatWisdom(storage);
        gui.setSlot(32, MenuIcons.button(
                Items.WHEAT,
                MenuIcons.line(
                        MenuIcons.text("Global Combat Wisdom ", ChatFormatting.GREEN),
                        MenuIcons.text("Buff", ChatFormatting.GRAY)
                ),
                List.of(
                        MenuIcons.plain("Slayer Bonus", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Total buff: ", ChatFormatting.GRAY),
                                MenuIcons.text("+" + combatWisdomBonus + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Earn extra Combat XP based on your", ChatFormatting.GRAY),
                        MenuIcons.plain("unique slayer boss kills.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Highest slain tiers", ChatFormatting.DARK_GRAY),
                        highestTierLine("Revenant Horror", storage.getHighestSlainTier(SlayerType.ZOMBIE)),
                        highestTierLine("Tarantula Broodfather", storage.getHighestSlainTier(SlayerType.SPIDER)),
                        highestTierLine("Sven Packmaster", storage.getHighestSlainTier(SlayerType.WOLF)),
                        highestTierLine("Voidgloom Seraph", storage.getHighestSlainTier(SlayerType.ENDERMAN)),
                        highestTierLine("Riftstalker Bloodfiend", 0),
                        highestTierLine("Inferno Demonlord", storage.getHighestSlainTier(SlayerType.BLAZE)),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Tier I, II, III: ", ChatFormatting.GRAY),
                                MenuIcons.text("+1" + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Tier IV, Tier V: ", ChatFormatting.GRAY),
                                MenuIcons.text("+2" + SkyblockIcons.WISDOM + " Combat Wisdom", ChatFormatting.DARK_AQUA),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        )
                )
        ));

        boolean bonus6 = SlayerRewards.hasSlayerBonusLvl6(profile);
        boolean bonus7 = SlayerRewards.hasSlayerBonusLvl7(profile);
        gui.setSlot(33, MenuIcons.button(
                Items.POWERED_RAIL,
                "Slayer Bonus Rewards",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Unlock bonuses by reaching a LVL", ChatFormatting.GRAY),
                        MenuIcons.plain("on the first 3 bosses.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain((bonus6 ? SkyblockIcons.CHECK : SkyblockIcons.CROSS) + " LVL 6",
                                bonus6 ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MenuIcons.line(
                                MenuIcons.text("Earn ", ChatFormatting.GRAY),
                                MenuIcons.text("+3 ", ChatFormatting.GREEN),
                                MenuIcons.text("of any boss's main token", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("drop when slaying its mini-bosses.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain((bonus7 ? SkyblockIcons.CHECK : SkyblockIcons.CROSS) + " LVL 7",
                                bonus7 ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MenuIcons.line(
                                MenuIcons.text("Slayers are ", ChatFormatting.GRAY),
                                MenuIcons.text("4% cheaper", ChatFormatting.GOLD),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        )
                )
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void populateBossCardsRow(ServerGui gui, SkyblockProfile profile, boolean fromCombatSkill) {
        int zomLvl = profile.getSlayerLevel(SlayerType.ZOMBIE);
        setBossCard(gui, 10, Items.ROTTEN_FLESH, "Revenant Horror",
                SkyblockIcons.UNDEAD + " Undead", ChatFormatting.DARK_GREEN,
                List.of("Abhorrent Zombie stuck between", "life and death for an eternity."),
                "Zombie Slayer: LVL " + zomLvl, "Not implemented yet!", ChatFormatting.RED,
                (p, s, a) -> MenuIcons.playErrorSound(p));

        int spiLvl = profile.getSlayerLevel(SlayerType.SPIDER);
        setBossCard(gui, 11, Items.COBWEB, "Tarantula Broodfather",
                SkyblockIcons.ARTHROPOD + " Arthropod", ChatFormatting.DARK_RED,
                List.of("Monstrous Spider who poisons", "and devours its victims."),
                "Spider Slayer: LVL " + spiLvl, "Not implemented yet!", ChatFormatting.RED,
                (p, s, a) -> MenuIcons.playErrorSound(p));

        int wolfLvl = profile.getSlayerLevel(SlayerType.WOLF);
        setBossCard(gui, 12, Items.MUTTON, "Sven Packmaster",
                SkyblockIcons.ANIMAL + " Animal", ChatFormatting.GREEN,
                List.of("Rabid Wolf genetically modified", "by a famous mad scientist. Eats", "bones and flesh."),
                "Wolf Slayer: LVL " + wolfLvl, "Not implemented yet!", ChatFormatting.RED,
                (p, s, a) -> MenuIcons.playErrorSound(p));

        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        setBossCard(gui, 13, Items.ENDER_PEARL, "Voidgloom Seraph",
                SkyblockIcons.ENDER + " Ender", ChatFormatting.DARK_PURPLE,
                List.of("If Necron is the right-hand of", "the Wither King, this dark", "demigod is the left-hand."),
                "Enderman Slayer: LVL " + endLvl, "Click to view boss!", ChatFormatting.YELLOW,
                (p, s, a) -> {
                    MenuIcons.playClickSound(p);
                    openBossMenu(p, SlayerType.ENDERMAN, fromCombatSkill);
                });

        setBossCard(gui, 14, Items.REDSTONE, "Riftstalker Bloodfiend",
                null, ChatFormatting.GRAY,
                List.of("A half-vampire, half-thrall,", "immortal golem creation", "representing the multiverse", "coven in combat."),
                "Vampire Slayer: LVL 0", "Only inside The Rift!", ChatFormatting.RED,
                (p, s, a) -> MenuIcons.playErrorSound(p));

        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);
        setBossCard(gui, 15, Items.BLAZE_POWDER, "Inferno Demonlord",
                SkyblockIcons.INFERNAL + " Infernal", ChatFormatting.DARK_RED,
                List.of("Even demons fear this", "incarnation of pure evil,", "constantly feeding on its", "burning desire for destruction."),
                "Blaze Slayer: LVL " + blazeLvl, "Click to view boss!", ChatFormatting.YELLOW,
                (p, s, a) -> {
                    MenuIcons.playClickSound(p);
                    openBossMenu(p, SlayerType.BLAZE, fromCombatSkill);
                });

        gui.setSlot(16, MenuIcons.button(
                Items.COAL_BLOCK,
                "Not released yet!",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("This boss is still in development!", ChatFormatting.GRAY))
        ));
    }

    private static void populateActiveQuestRow(ServerGui gui, ActiveQuest quest, boolean fromCombatSkill) {
        SlayerTierDef tierDef = SlayerTierDef.get(quest.type(), quest.tier());
        String bossTitle = tierDef != null ? tierDef.bossTitle() : quest.type().getBossName();
        ChatFormatting bossColor = tierDef != null ? tierDef.color() : ChatFormatting.DARK_PURPLE;

        if (quest.phase() == SlayerQuestPhase.BOSS_SLAIN) {
            gui.setSlot(13, MenuIcons.button(
                    Items.EMERALD_BLOCK,
                    "Slayer Quest Complete!",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.kv("Boss", bossTitle, bossColor),
                            Component.empty(),
                            MenuIcons.plain("You defeated the boss!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Click to claim rewards!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                SlayerQuestManager.claimQuest(p);
                open(p, fromCombatSkill);
            });
        } else if (quest.phase() == SlayerQuestPhase.FAILED) {
            gui.setSlot(13, MenuIcons.button(
                    Items.REDSTONE_BLOCK,
                    "Slayer Quest Failed!",
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.kv("Boss", bossTitle, bossColor),
                            Component.empty(),
                            MenuIcons.plain("Your previous Slayer quest failed.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain("Click to clear and start a new quest!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                SlayerQuestManager.claimQuest(p);
                open(p, fromCombatSkill);
            });
        } else {
            double reqXp = tierDef != null ? tierDef.combatXpRequired() : 0.0;
            String statusText = quest.phase() == SlayerQuestPhase.BOSS_ACTIVE
                    ? "Slay the boss!"
                    : String.format(Locale.ROOT, "(%,.0f/%,.0f) Combat XP", quest.combatXpProgress(), reqXp);
            gui.setSlot(13, MenuIcons.button(
                    quest.type() == SlayerType.ENDERMAN ? Items.ENDER_PEARL : Items.BLAZE_POWDER,
                    "Ongoing Slayer Quest",
                    ChatFormatting.YELLOW,
                    List.of(
                            MenuIcons.kv("Boss", bossTitle, bossColor),
                            MenuIcons.kv("Status", statusText, ChatFormatting.LIGHT_PURPLE),
                            Component.empty(),
                            MenuIcons.plain("Click to cancel this quest!", ChatFormatting.RED)
                    )
            ), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                SlayerQuestManager.cancelQuest(p);
                open(p, fromCombatSkill);
            });
        }
    }

    /**
     * 1:1 Boss Tier selection sub-GUI matching {@code reference/guis/339_voidgloom_seraph.md}.
     */
    public static void openBossMenu(ServerPlayer player, SlayerType type, boolean fromCombatSkill) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        ServerGui gui = new ServerGui(6, Component.literal(type.getBossName()));

        Item icon = type == SlayerType.ENDERMAN ? Items.ENDER_PEARL : Items.BLAZE_POWDER;
        List<SlayerTierDef> tiers = SlayerTierDef.getTiers(type);

        // Row 1 (slots 11..14): Tier I..IV, slot 15 Tier V locked
        for (int i = 0; i < tiers.size(); i++) {
            SlayerTierDef t = tiers.get(i);
            long cost = t.computeStartCost(profile);
            List<Component> tierLore = new ArrayList<>();
            tierLore.add(MenuIcons.plain(t.difficulty(), ChatFormatting.DARK_GRAY));
            tierLore.add(Component.empty());
            tierLore.add(MenuIcons.kv("Health", String.format(Locale.ROOT, "%,.0f", t.maxHealth()) + SkyblockIcons.HEALTH, ChatFormatting.RED));
            tierLore.add(MenuIcons.line(
                    MenuIcons.text("Damage: ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f ", t.dps()), ChatFormatting.RED),
                    MenuIcons.text("per second", ChatFormatting.GRAY)
            ));
            tierLore.add(Component.empty());
            appendBossAbilitiesLore(type, t.tier(), tierLore);
            tierLore.add(MenuIcons.line(
                    MenuIcons.text("Reward: ", ChatFormatting.GRAY),
                    MenuIcons.text(t.slayerXpReward() + " " + type.getDisplayName() + " XP", ChatFormatting.LIGHT_PURPLE)
            ));
            tierLore.add(MenuIcons.plain("  + Boss drops", ChatFormatting.DARK_GRAY));
            tierLore.add(Component.empty());
            tierLore.add(MenuIcons.kv("Cost to start", String.format(Locale.ROOT, "%,d Coins", cost), ChatFormatting.GOLD));
            tierLore.add(Component.empty());
            tierLore.add(MenuIcons.plain("Right-Click to spawn immediately!", ChatFormatting.AQUA));
            tierLore.add(MenuIcons.plain("Click to slay!", ChatFormatting.YELLOW));

            gui.setSlot(11 + i, MenuIcons.button(
                    icon,
                    t.tier(),
                    MenuIcons.text(t.bossTitle(), t.color()),
                    tierLore,
                    false
            ), (p, s, action) -> {
                MenuIcons.playClickSound(p);
                p.closeContainer();
                if (action == ServerGui.ClickAction.RIGHT && ProfileManager.getProfile(p).isSandboxMode()) {
                    SlayerQuestManager.spawnBossDirect(p, type, t.tier());
                } else {
                    SlayerQuestManager.startQuest(p, type, t.tier());
                }
            });
        }

        gui.setSlot(15, MenuIcons.button(
                Items.COAL_BLOCK,
                MenuIcons.text(type.getBossName() + " V", ChatFormatting.DARK_PURPLE),
                List.of(
                        MenuIcons.plain("This excruciatingly difficult boss", ChatFormatting.GRAY),
                        MenuIcons.plain("tier will release at a later date.", ChatFormatting.GRAY)
                )
        ));

        int lvl = profile.getSlayerLevel(type);
        long xp = profile.getSlayerXp(type);
        int nextLvl = Math.min(9, lvl + 1);
        long nextXp = type.getXpForLevel(nextLvl);
        double pct = nextXp > 0 ? Math.min(100.0, (xp * 100.0) / nextXp) : 100.0;

        // Row 3 (slots 28, 30, 32, 34)
        gui.setSlot(28, MenuIcons.button(
                Items.GOLD_BLOCK,
                "Boss Leveling Rewards",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.plain(type.getDisplayName() + " LVL", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.line(MenuIcons.text("1. ", ChatFormatting.DARK_PURPLE), MenuIcons.text("Kill boss to get XP", ChatFormatting.GRAY)),
                        MenuIcons.line(MenuIcons.text("2. ", ChatFormatting.DARK_PURPLE), MenuIcons.text("Gain LVL from XP", ChatFormatting.GRAY)),
                        MenuIcons.line(MenuIcons.text("3. ", ChatFormatting.DARK_PURPLE), MenuIcons.text("Unlock rewards per LVL", ChatFormatting.GRAY)),
                        Component.empty(),
                        MenuIcons.kv("Current LVL", Integer.toString(lvl), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain(type.getDisplayName() + " XP to LVL " + nextLvl + ":", ChatFormatting.GRAY),
                        MenuIcons.skyblockBar(pct, 20, ChatFormatting.DARK_PURPLE, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text(MenuIcons.formatStatNumber(xp), ChatFormatting.LIGHT_PURPLE),
                                        MenuIcons.text("/", ChatFormatting.DARK_PURPLE),
                                        MenuIcons.text(MenuIcons.formatCompactNumber(nextXp), ChatFormatting.LIGHT_PURPLE)
                                )),
                        Component.empty(),
                        MenuIcons.plain("Click to view levels!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openLevelRewardsMenu(p, type, fromCombatSkill);
        });

        List<DropDef> drops = SlayerDropTable.getDrops(type);
        String dropExample = type == SlayerType.ENDERMAN ? "Byzantium Dye" : "Wilson's Engineering Plans";
        gui.setSlot(30, MenuIcons.button(
                Items.GOLD_NUGGET,
                "Boss Drops",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain(type.getBossName(), ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Usually, the boss will drop", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text(dropExample + " ", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text("which are used", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("for slayer crafts.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("If you're lucky, you may get one", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("out of ", ChatFormatting.GRAY),
                                MenuIcons.text(drops.size() + " ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("possible drops from", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("this boss!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view drops!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openDropsMenu(p, type, fromCombatSkill);
        });

        int totalRecipes = type == SlayerType.ENDERMAN ? ENDERMAN_RECIPES.size() : 0;
        int unlockedRecipes = type == SlayerType.ENDERMAN ? countUnlockedRecipes(lvl) : 0;
        gui.setSlot(32, MenuIcons.button(
                Items.BOOK,
                "Slayer Recipes",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(type.getBossName(), ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("There are ", ChatFormatting.GRAY),
                                MenuIcons.text(Integer.toString(totalRecipes), ChatFormatting.YELLOW),
                                MenuIcons.text(" recipes related to the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain((type == SlayerType.ENDERMAN ? "Enderman" : "Blaze") + " boss.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Unlock recipes and collect rare", ChatFormatting.GRAY),
                        MenuIcons.plain("drops in order to craft powerful", ChatFormatting.GRAY),
                        MenuIcons.plain("items.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Unlocked", unlockedRecipes + " recipes", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to view recipes!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openRecipesMenu(p, type, fromCombatSkill);
        });

        String selectedId = storage.getSelectedRngDrop(type);
        DropDef selectedDrop = SlayerDropTable.getDrop(type, selectedId);
        long storedRngXp = storage.getRngMeterXp(type);
        long reqRngXp = selectedDrop != null ? selectedDrop.rngMeterXpRequired() : 0L;
        double rngPct = reqRngXp > 0L ? Math.min(100.0, (storedRngXp * 100.0) / reqRngXp) : 0.0;

        gui.setSlot(34, MenuIcons.button(
                icon,
                type.getBossName() + " RNG Meter",
                ChatFormatting.LIGHT_PURPLE,
                buildRngMeterSummaryLore(type, selectedDrop, storedRngXp, reqRngXp, rngPct, true)
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openRngMeterMenu(p, type, fromCombatSkill, "");
        });

        MenuIcons.addNavigationRow(gui, 5, "Slayer", p -> open(p, fromCombatSkill));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 Boss Leveling Rewards GUI matching {@code reference/guis/344_enderman_slayer_lvl_rewards.md}.
     */
    public static void openLevelRewardsMenu(ServerPlayer player, SlayerType type, boolean fromCombatSkill) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int currentLvl = profile.getSlayerLevel(type);
        long currentXp = profile.getSlayerXp(type);
        ServerGui gui = new ServerGui(4, Component.literal(type.getDisplayName() + " LVL Rewards"));

        List<LevelRewardDef> rewards = SlayerRewards.getLevelRewards(type);
        for (int i = 0; i < rewards.size() && i < LEVEL_REWARD_SLOTS.length; i++) {
            LevelRewardDef def = rewards.get(i);
            boolean reached = currentLvl >= def.level();
            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain(def.subtitle(), ChatFormatting.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Rewards:", ChatFormatting.GRAY));
            lore.addAll(SlayerRewards.buildRewardLines(type, def, " "));
            lore.add(Component.empty());
            if (reached) {
                lore.add(MenuIcons.plain("Rewards claimed!", ChatFormatting.GREEN));
            } else {
                long reqXp = type.getXpForLevel(def.level());
                double pct = reqXp > 0L ? Math.min(100.0, (currentXp * 100.0) / reqXp) : 0.0;
                lore.add(MenuIcons.plain("Progress:", ChatFormatting.GRAY));
                lore.add(MenuIcons.skyblockBar(pct, 21, ChatFormatting.DARK_PURPLE, ChatFormatting.WHITE,
                        MenuIcons.line(
                                MenuIcons.text(MenuIcons.formatStatNumber(currentXp), ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("/", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text(MenuIcons.formatCompactNumber(reqXp), ChatFormatting.LIGHT_PURPLE)
                        )));
                lore.add(MenuIcons.plain("Kill the boss to gain XP.", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("Higher tiers reward more XP.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Level not reached!", ChatFormatting.RED));
            }

            gui.setSlot(LEVEL_REWARD_SLOTS[i], MenuIcons.button(
                    def.icon(),
                    type.getDisplayName() + " LVL " + def.level(),
                    ChatFormatting.GOLD,
                    lore
            ));
        }

        gui.setSlot(21, MenuIcons.button(
                Items.CLOCK,
                "More to come!",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("More rewards will be added with new", ChatFormatting.GRAY),
                        MenuIcons.plain("items in the future.", ChatFormatting.GRAY)
                )
        ));

        gui.setSlot(31, MenuIcons.backButton(type.getBossName()), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openBossMenu(p, type, fromCombatSkill);
        });
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 Boss Drops GUI matching {@code reference/guis/347_voidgloom_seraph_drops.md}.
     */
    public static void openDropsMenu(ServerPlayer player, SlayerType type, boolean fromCombatSkill) {
        ServerGui gui = new ServerGui(5, Component.literal(type.getBossName() + " Drops"));
        List<DropDef> drops = SlayerDropTable.getDrops(type);

        for (int i = 0; i < drops.size() && i < DROPS_SLOTS.length; i++) {
            DropDef drop = drops.get(i);
            List<Component> lore = buildDropInfoLore(drop, 0L, 1.0, false, false);
            gui.setSlot(DROPS_SLOTS[i], buildDropDisplayStack(drop, lore));
        }

        MenuIcons.addNavigationRow(gui, 4, type.getBossName(), p -> openBossMenu(p, type, fromCombatSkill));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 Slayer Recipes GUI matching {@code reference/guis/350_voidgloom_seraph_recipes.md}.
     */
    public static void openRecipesMenu(ServerPlayer player, SlayerType type, boolean fromCombatSkill) {
        RecipeRegistry.loadDefaults();
        SkyblockProfile profile = ProfileManager.getProfile(player);
        int slayerLvl = profile.getSlayerLevel(type);
        ServerGui gui = new ServerGui(6, Component.literal(type.getBossName() + " Recipes"));

        if (type == SlayerType.ENDERMAN) {
            for (int i = 0; i < ENDERMAN_RECIPES.size() && i < RECIPES_SLOTS.length; i++) {
                SlayerRecipeEntry entry = ENDERMAN_RECIPES.get(i);
                boolean unlocked = slayerLvl >= entry.requiredSlayerLevel();
                SkyblockRecipe recipe = RecipeRegistry.getPrimaryByOutputItem(entry.itemId());
                SkyblockItem sbItem = ItemRegistry.get(entry.itemId());

                ItemStack stack;
                if (sbItem != null) {
                    stack = sbItem.createItemStack();
                } else {
                    stack = MenuIcons.button(
                            entry.fallbackIcon().get(),
                            MenuIcons.plain(entry.displayName(), entry.nameColor()),
                            List.of()
                    );
                }

                List<Component> lore = new ArrayList<>();
                ItemLore existingLore = stack.get(DataComponents.LORE);
                if (existingLore != null) {
                    lore.addAll(existingLore.lines());
                    lore.add(Component.empty());
                }
                lore.add(MenuIcons.kv("Required LVL", Integer.toString(entry.requiredSlayerLevel()),
                        unlocked ? ChatFormatting.GREEN : ChatFormatting.RED));
                lore.add(Component.empty());
                if (recipe != null) {
                    lore.add(MenuIcons.plain("Click to view recipe!", ChatFormatting.YELLOW));
                } else {
                    lore.add(MenuIcons.plain(unlocked ? "Unlocked!" : "Reach LVL " + entry.requiredSlayerLevel() + " to unlock!",
                            unlocked ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
                stack.set(DataComponents.LORE, new ItemLore(lore));

                gui.setSlot(RECIPES_SLOTS[i], stack, (p, s, a) -> {
                    if (recipe != null) {
                        MenuIcons.playClickSound(p);
                        RecipeBookGui.openRecipe(p, recipe, type.getBossName() + " Recipes",
                                back -> openRecipesMenu(back, type, fromCombatSkill));
                    } else {
                        MenuIcons.playErrorSound(p);
                        p.sendSystemMessage(MenuIcons.plain(
                                entry.displayName() + " crafting recipe will be added with its item phase.",
                                ChatFormatting.YELLOW));
                    }
                });
            }
        }

        gui.setSlot(49, MenuIcons.backButton(type.getBossName()), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            openBossMenu(p, type, fromCombatSkill);
        });
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 RNG Meter GUI matching {@code reference/guis/353_voidgloom_seraph_rng_meter.md}.
     */
    public static void openRngMeterMenu(
            ServerPlayer player,
            SlayerType type,
            boolean fromCombatSkill,
            String searchQuery
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        SlayerStorage storage = profile.getSlayerStorage();
        String query = searchQuery == null ? "" : searchQuery.trim();
        String queryLower = query.toLowerCase(Locale.ROOT);

        ServerGui gui = new ServerGui(6, Component.literal(type.getBossName() + " RNG Meter"));

        String selectedId = storage.getSelectedRngDrop(type);
        DropDef selectedDrop = SlayerDropTable.getDrop(type, selectedId);
        long storedXp = storage.getRngMeterXp(type);
        long reqXp = selectedDrop != null ? selectedDrop.rngMeterXpRequired() : 0L;
        double summaryPct = reqXp > 0L ? Math.min(100.0, (storedXp * 100.0) / reqXp) : 0.0;

        gui.setSlot(4, MenuIcons.button(
                type == SlayerType.ENDERMAN ? Items.ENDER_PEARL : Items.BLAZE_POWDER,
                type.getBossName() + " RNG Meter",
                ChatFormatting.LIGHT_PURPLE,
                buildRngMeterSummaryLore(type, selectedDrop, storedXp, reqXp, summaryPct, false)
        ));

        List<DropDef> rngDrops = SlayerDropTable.getRngMeterDrops(type).stream()
                .filter(d -> queryLower.isEmpty() || d.displayName().toLowerCase(Locale.ROOT).contains(queryLower))
                .toList();

        double playerMf = StatPipeline.getStats(player).get(Stat.MAGIC_FIND)
                + SlayerRewards.getBossMagicFindBonus(type, profile.getSlayerLevel(type));

        for (int i = 0; i < rngDrops.size() && i < RNG_METER_SLOTS.length; i++) {
            DropDef drop = rngDrops.get(i);
            boolean selected = drop.id().equalsIgnoreCase(selectedId);
            double mult = selected
                    ? SlayerDropTable.computeRngMeterMultiplier(storedXp, drop.rngMeterXpRequired())
                    : 1.0;
            double effectiveChance = SlayerDropTable.computeEffectiveChance(drop, playerMf, mult);

            List<Component> lore = buildDropInfoLore(drop, storedXp, effectiveChance, selected, true);
            gui.setSlot(RNG_METER_SLOTS[i], buildDropDisplayStack(drop, lore), (p, s, a) -> {
                MenuIcons.playClickSound(p);
                SkyblockProfile pp = ProfileManager.getProfile(p);
                SlayerStorage ps = pp.getSlayerStorage();
                if (drop.id().equalsIgnoreCase(ps.getSelectedRngDrop(type))) {
                    ps.setSelectedRngDrop(type, "");
                } else {
                    ps.setSelectedRngDrop(type, drop.id());
                }
                pp.markDirty();
                openRngMeterMenu(p, type, fromCombatSkill, query);
            });
        }

        MenuIcons.addNavigationRow(gui, 5, type.getBossName(), p -> openBossMenu(p, type, fromCombatSkill));

        List<Component> searchLore = new ArrayList<>();
        searchLore.add(MenuIcons.plain("Find drops by name!", ChatFormatting.GRAY));
        if (!query.isEmpty()) {
            searchLore.add(Component.empty());
            searchLore.add(MenuIcons.kv("Filter", query, ChatFormatting.AQUA));
        }
        searchLore.add(Component.empty());
        searchLore.add(MenuIcons.plain("Click to search!", ChatFormatting.YELLOW));
        gui.setSlot(50, MenuIcons.button(Items.OAK_SIGN, "Search", ChatFormatting.GREEN, searchLore),
                (p, s, a) -> {
                    MenuIcons.playClickSound(p);
                    ServerSignInput.open(p, query, "^^^^^^^^^^^^^^^", "Enter drop name", "Leave blank = all",
                            input -> openRngMeterMenu(p, type, fromCombatSkill, input));
                });

        gui.setSlot(51, MenuIcons.texturedHead(
                TEX_RESET_RNG_DROP,
                "Reset RNG Drop",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Resets the selected drop for this", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("RNG Meter", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text(". You still earn progress", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("without a drop selected.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Selected Drop", ChatFormatting.GRAY),
                        selectedDrop != null
                                ? MenuIcons.plain(selectedDrop.displayName(), selectedDrop.nameColor())
                                : MenuIcons.plain("None", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to reset!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            MenuIcons.playClickSound(p);
            SkyblockProfile pp = ProfileManager.getProfile(p);
            pp.getSlayerStorage().setSelectedRngDrop(type, "");
            pp.markDirty();
            openRngMeterMenu(p, type, fromCombatSkill, query);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static List<Component> buildRngMeterSummaryLore(
            SlayerType type,
            DropDef selectedDrop,
            long storedXp,
            long reqXp,
            double pct,
            boolean includeFooter
    ) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.line(
                MenuIcons.text("Your ", ChatFormatting.GRAY),
                MenuIcons.text("RNG Meter ", ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text("fills with ", ChatFormatting.GRAY),
                MenuIcons.text(type.getDisplayName(), ChatFormatting.LIGHT_PURPLE)
        ));
        lore.add(MenuIcons.line(
                MenuIcons.text("XP ", ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text("every time you defeat", ChatFormatting.GRAY)
        ));
        lore.add(MenuIcons.line(
                MenuIcons.text(type.getBossName() + " III ", ChatFormatting.GREEN),
                MenuIcons.text("or higher!", ChatFormatting.GRAY)
        ));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("When your meter is full, your", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("selected drop will be guaranteed to", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("drop the next time you defeat the", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("boss!", ChatFormatting.GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Selected Drop", ChatFormatting.GRAY));
        lore.add(selectedDrop != null
                ? MenuIcons.plain(selectedDrop.displayName(), selectedDrop.nameColor())
                : MenuIcons.plain("None", ChatFormatting.RED));
        lore.add(Component.empty());
        lore.add(MenuIcons.line(
                MenuIcons.text("Progress: ", ChatFormatting.GRAY),
                MenuIcons.text(String.format(Locale.ROOT, "%.1f", pct), ChatFormatting.LIGHT_PURPLE),
                MenuIcons.text("%", ChatFormatting.DARK_PURPLE)
        ));
        lore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.LIGHT_PURPLE, ChatFormatting.WHITE,
                MenuIcons.line(
                        MenuIcons.text(MenuIcons.formatStatNumber(storedXp), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text("/", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(MenuIcons.formatCompactNumber(reqXp), ChatFormatting.LIGHT_PURPLE)
                )));
        if (includeFooter) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
        }
        return lore;
    }

    private static List<Component> buildDropInfoLore(
            DropDef drop,
            long storedXp,
            double effectiveChance,
            boolean selected,
            boolean rngMeterView
    ) {
        List<Component> lore = new ArrayList<>();
        String[] romans = {"I", "II", "III", "IV"};
        for (int t = 0; t < romans.length; t++) {
            SlayerDropTable.AmountRange range = drop.amountForTier(t + 1);
            if (range != null) {
                lore.add(MenuIcons.kv("Tier " + romans[t] + " amount", range.format(), ChatFormatting.GREEN));
            }
        }
        lore.add(Component.empty());

        ChatFormatting minColor = switch (drop.minTier()) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.YELLOW;
            case 3 -> ChatFormatting.RED;
            default -> ChatFormatting.DARK_RED;
        };
        lore.add(MenuIcons.kv("Minimum", "Tier " + romans[Math.clamp(drop.minTier() - 1, 0, 3)], minColor));

        if (rngMeterView && selected && effectiveChance > drop.baseChance()) {
            lore.add(MenuIcons.line(
                    MenuIcons.text("Odds: ", ChatFormatting.GRAY),
                    MenuIcons.text(drop.category().getLabel() + " ", drop.category().getColor()),
                    MenuIcons.text("(", ChatFormatting.GRAY),
                    MenuIcons.text(drop.formatBaseOddsPercent() + " ", ChatFormatting.DARK_GRAY).withStyle(s -> s.withStrikethrough(true)),
                    MenuIcons.text(drop.formatChancePercent(effectiveChance) + ")", ChatFormatting.GRAY)
            ));
        } else {
            lore.add(MenuIcons.line(
                    MenuIcons.text("Odds: ", ChatFormatting.GRAY),
                    MenuIcons.text(drop.category().getLabel() + " ", drop.category().getColor()),
                    MenuIcons.text("(" + drop.formatBaseOddsPercent() + ")", ChatFormatting.GRAY)
            ));
        }

        if (rngMeterView) {
            lore.add(Component.empty());
            if (selected) {
                long req = drop.rngMeterXpRequired();
                double pct = req > 0L ? Math.min(100.0, (storedXp * 100.0) / req) : 0.0;
                lore.add(MenuIcons.line(
                        MenuIcons.text("Progress: ", ChatFormatting.GRAY),
                        MenuIcons.text(String.format(Locale.ROOT, "%.1f", pct), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text("%", ChatFormatting.DARK_PURPLE)
                ));
                lore.add(MenuIcons.skyblockBar(pct, 25, ChatFormatting.LIGHT_PURPLE, ChatFormatting.WHITE,
                        MenuIcons.line(
                                MenuIcons.text(MenuIcons.formatStatNumber(storedXp), ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("/", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text(MenuIcons.formatCompactNumber(req), ChatFormatting.LIGHT_PURPLE)
                        )));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Filling the meter increases the drop", ChatFormatting.GRAY));
                lore.add(MenuIcons.line(
                        MenuIcons.text("chance of this item. Reaching ", ChatFormatting.GRAY),
                        MenuIcons.text("100%", ChatFormatting.GREEN)
                ));
                lore.add(MenuIcons.plain("will guarantee it to drop!", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.bold("SELECTED", ChatFormatting.GREEN));
            } else {
                lore.add(MenuIcons.line(
                        MenuIcons.text("Slayer XP: ", ChatFormatting.GRAY),
                        MenuIcons.text(MenuIcons.formatStatNumber(storedXp), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text("/", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(MenuIcons.formatStatNumber(drop.rngMeterXpRequired()), ChatFormatting.LIGHT_PURPLE)
                ));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Click to select!", ChatFormatting.YELLOW));
            }
        } else if (drop.requiredSlayerLevel() > 0) {
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("Required LVL", Integer.toString(drop.requiredSlayerLevel()), ChatFormatting.YELLOW));
        }
        return lore;
    }

    private static ItemStack buildDropDisplayStack(DropDef drop, List<Component> lore) {
        ItemStack stack;
        if (drop.skullTextureHash() != null) {
            stack = MenuIcons.texturedHead(
                    drop.skullTextureHash(),
                    1,
                    MenuIcons.plain(drop.displayName(), drop.nameColor()),
                    lore,
                    drop.glint()
            );
        } else {
            stack = MenuIcons.button(
                    drop.icon(),
                    1,
                    MenuIcons.plain(drop.displayName(), drop.nameColor()),
                    lore,
                    drop.glint()
            );
        }
        if (drop.itemModelId() != null) {
            MenuIcons.withItemModel(stack, drop.itemModelId());
        }
        stack.set(DataComponents.TOOLTIP_STYLE, drop.tooltipRarity().getTooltipStyleId());
        return stack;
    }

    private static int countUnlockedRecipes(int slayerLevel) {
        int count = 0;
        for (SlayerRecipeEntry entry : ENDERMAN_RECIPES) {
            if (slayerLevel >= entry.requiredSlayerLevel()) {
                count++;
            }
        }
        return count;
    }

    private static Component highestTierLine(String bossName, int highestTier) {
        String label = switch (highestTier) {
            case 1 -> "Tier I";
            case 2 -> "Tier II";
            case 3 -> "Tier III";
            case 4 -> "Tier IV";
            case 5 -> "Tier V";
            default -> "None";
        };
        ChatFormatting color = switch (highestTier) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.YELLOW;
            case 3 -> ChatFormatting.RED;
            case 4 -> ChatFormatting.DARK_RED;
            case 5 -> ChatFormatting.DARK_PURPLE;
            default -> ChatFormatting.GRAY;
        };
        return MenuIcons.kv(bossName, label, color);
    }

    private static void appendBossAbilitiesLore(SlayerType type, int tier, List<Component> lore) {
        if (type == SlayerType.ENDERMAN) {
            lore.add(MenuIcons.plain("Malevolent Hitshield", ChatFormatting.GREEN));
            lore.add(MenuIcons.plain("At 100%/66%/33% HP", ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.plain("Immunity shield dropped by hits", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain("regardless of damage.", ChatFormatting.GRAY));
            lore.add(MenuIcons.line(
                    MenuIcons.text("Receives ", ChatFormatting.GRAY),
                    MenuIcons.text("-75% " + SkyblockIcons.FEROCITY + " Ferocity ", ChatFormatting.RED),
                    MenuIcons.text("while NOT", ChatFormatting.GRAY)
            ));
            lore.add(MenuIcons.plain("active.", ChatFormatting.GRAY));
            lore.add(Component.empty());
            if (tier >= 2) {
                lore.add(MenuIcons.plain("Yang Glyphs", ChatFormatting.RED));
                lore.add(MenuIcons.plain(tier == 2 ? "Starting at 50% HP" : "Starting at 66% HP", ChatFormatting.DARK_GRAY));
                lore.add(MenuIcons.plain("Throws glyphs down.", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("Stand next to them or die.", ChatFormatting.GRAY));
                lore.add(Component.empty());
            }
            if (tier >= 3) {
                lore.add(MenuIcons.plain("Nukekubi Fixations", ChatFormatting.YELLOW));
                lore.add(MenuIcons.plain("Starting at 33% HP", ChatFormatting.DARK_GRAY));
                lore.add(MenuIcons.plain("Spawns weird heads.", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("Clear them by looking at them or", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("suffer damage.", ChatFormatting.GRAY));
                lore.add(Component.empty());
            }
        } else {
            lore.add(MenuIcons.plain("Hellion Shield", ChatFormatting.GOLD));
            lore.add(MenuIcons.plain("Every 8 hits", ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.plain("Cycles Ashen, Spirit, Auric, and", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain("Crystal attunement shields.", ChatFormatting.GRAY));
            lore.add(Component.empty());
            if (tier >= 2) {
                lore.add(MenuIcons.plain("Demonsplit", ChatFormatting.RED));
                lore.add(MenuIcons.plain("At 66%/33% HP", ChatFormatting.DARK_GRAY));
                lore.add(MenuIcons.plain("Splits into Quazii and Typhoeus.", ChatFormatting.GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Fire Pillar", ChatFormatting.YELLOW));
                lore.add(MenuIcons.plain("Extinguish with 8 hits within 7s.", ChatFormatting.GRAY));
                lore.add(Component.empty());
            }
        }
    }

    private static void setBossCard(
            ServerGui gui,
            int slot,
            Item icon,
            String bossName,
            String mobTypeLine,
            ChatFormatting mobTypeColor,
            List<String> description,
            String levelLine,
            String footerLine,
            ChatFormatting footerColor,
            ServerGui.ClickHandler handler
    ) {
        List<Component> lore = new ArrayList<>();
        if (mobTypeLine != null) {
            lore.add(MenuIcons.plain(mobTypeLine, mobTypeColor));
            lore.add(Component.empty());
        }
        for (String line : description) {
            lore.add(MenuIcons.plain(line, ChatFormatting.GRAY));
        }
        lore.add(Component.empty());
        String[] split = levelLine.split(": ", 2);
        lore.add(MenuIcons.kv(split[0], split.length > 1 ? split[1] : "", ChatFormatting.YELLOW));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain(footerLine, footerColor));

        gui.setSlot(slot, MenuIcons.button(
                icon,
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.RED),
                        MenuIcons.text(bossName, ChatFormatting.YELLOW)
                ),
                lore
        ), handler);
    }
}
