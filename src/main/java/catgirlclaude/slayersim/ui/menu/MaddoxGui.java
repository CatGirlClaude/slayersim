package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock Maddox "Slayer" menu (4x9, {@code reference/guis/046_slayer.md} &amp; {@code 338_slayer.md})
 * and boss tier selection screens ({@code reference/guis/339_voidgloom_seraph.md}).
 */
public final class MaddoxGui {

    private record TierSpec(int tier, String roman, ChatFormatting color, String difficulty, String hp, String dps, String coins, int slayerXp) {
    }

    private static final List<TierSpec> ENDERMAN_TIERS = List.of(
            new TierSpec(1, "I", ChatFormatting.GREEN, "Beginner", "300,000", "800", "2,000", 5),
            new TierSpec(2, "II", ChatFormatting.YELLOW, "Strong", "12,000,000", "2,720", "7,500", 25),
            new TierSpec(3, "III", ChatFormatting.RED, "Challenging", "50,000,000", "7,650", "20,000", 100),
            new TierSpec(4, "IV", ChatFormatting.DARK_RED, "Guaranteed Doom", "210,000,000", "11,000", "50,000", 500)
    );

    private static final List<TierSpec> BLAZE_TIERS = List.of(
            new TierSpec(1, "I", ChatFormatting.GREEN, "Beginner", "2,500,000", "1,500", "2,000", 5),
            new TierSpec(2, "II", ChatFormatting.YELLOW, "Strong", "25,000,000", "5,500", "7,500", 25),
            new TierSpec(3, "III", ChatFormatting.RED, "Challenging", "75,000,000", "13,000", "20,000", 100),
            new TierSpec(4, "IV", ChatFormatting.DARK_RED, "Guaranteed Doom", "150,000,000", "24,000", "50,000", 500)
    );

    private MaddoxGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, false);
    }

    public static void open(ServerPlayer player, boolean fromCombatSkill) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(4, Component.literal("Slayer"));

        // Row 1 (slots 10..16): 6 Slayer bosses + slot 16 unreleased
        int zomLvl = profile.getSlayerLevel(SlayerType.ZOMBIE);
        setBossCard(gui, 10, Items.ROTTEN_FLESH, "Revenant Horror",
                SkyblockIcons.UNDEAD + " Undead", ChatFormatting.DARK_GREEN,
                List.of("Abhorrent Zombie stuck between", "life and death for an eternity."),
                "Zombie Slayer: LVL " + zomLvl, "Click to view boss!", ChatFormatting.YELLOW, null);

        int spiLvl = profile.getSlayerLevel(SlayerType.SPIDER);
        setBossCard(gui, 11, Items.COBWEB, "Tarantula Broodfather",
                SkyblockIcons.ARTHROPOD + " Arthropod", ChatFormatting.DARK_RED,
                List.of("Monstrous Spider who poisons", "and devours its victims."),
                "Spider Slayer: LVL " + spiLvl, "Click to view boss!", ChatFormatting.YELLOW, null);

        int wolfLvl = profile.getSlayerLevel(SlayerType.WOLF);
        setBossCard(gui, 12, Items.MUTTON, "Sven Packmaster",
                SkyblockIcons.ANIMAL + " Animal", ChatFormatting.GREEN,
                List.of("Rabid Wolf genetically modified", "by a famous mad scientist. Eats", "bones and flesh."),
                "Wolf Slayer: LVL " + wolfLvl, "Click to view boss!", ChatFormatting.YELLOW, null);

        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        setBossCard(gui, 13, Items.ENDER_PEARL, "Voidgloom Seraph",
                SkyblockIcons.ENDER + " Ender", ChatFormatting.DARK_PURPLE,
                List.of("If Necron is the right-hand of", "the Wither King, this dark", "demigod is the left-hand."),
                "Enderman Slayer: LVL " + endLvl, "Click to view boss!", ChatFormatting.YELLOW,
                (p, s, a) -> openBossMenu(p, SlayerType.ENDERMAN, fromCombatSkill));

        setBossCard(gui, 14, Items.REDSTONE, "Riftstalker Bloodfiend",
                null, ChatFormatting.GRAY,
                List.of("A half-vampire, half-thrall,", "immortal golem creation", "representing the multiverse", "coven in combat."),
                "Vampire Slayer: LVL 0", "Only inside The Rift!", ChatFormatting.RED, null);

        int blazeLvl = profile.getSlayerLevel(SlayerType.BLAZE);
        setBossCard(gui, 15, Items.BLAZE_POWDER, "Inferno Demonlord",
                SkyblockIcons.INFERNAL + " Infernal", ChatFormatting.DARK_RED,
                List.of("Even demons fear this", "incarnation of pure evil,", "constantly feeding on its", "burning desire for destruction."),
                "Blaze Slayer: LVL " + blazeLvl, "Click to view boss!", ChatFormatting.YELLOW,
                (p, s, a) -> openBossMenu(p, SlayerType.BLAZE, fromCombatSkill));

        gui.setSlot(16, MenuIcons.button(
                Items.COAL_BLOCK,
                "Not released yet!",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("This boss is still in development!", ChatFormatting.GRAY))
        ));

        // Row 3 (slots 27..35)
        if (fromCombatSkill) {
            gui.setSlot(27, MenuIcons.backButton("Combat Skill"), (p, s, a) -> SkillsGui.openSkill(p, SkillType.COMBAT));
        }

        gui.setSlot(28, MenuIcons.button(
                Items.DYE.gray(),
                "Auto-Slayer",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Upon defeating a boss, ", ChatFormatting.GRAY),
                                MenuIcons.text("automatically", ChatFormatting.GREEN)
                        ),
                        MenuIcons.plain("completes the quest and starts", ChatFormatting.GRAY),
                        MenuIcons.plain("another of the same type if you", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("have enough ", ChatFormatting.GRAY),
                                MenuIcons.text("coins ", ChatFormatting.GOLD),
                                MenuIcons.text("in your purse or", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("bank.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Currently", "Disabled", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to enable!", ChatFormatting.YELLOW)
                )
        ));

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

        gui.setSlot(31, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());

        int combatWisdomBonus = (endLvl > 0 ? 1 : 0) + (blazeLvl > 0 ? 1 : 0);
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
                        MenuIcons.kv("Revenant Horror", "None", ChatFormatting.GRAY),
                        MenuIcons.kv("Tarantula Broodfather", "None", ChatFormatting.GRAY),
                        MenuIcons.kv("Sven Packmaster", "None", ChatFormatting.GRAY),
                        MenuIcons.kv("Voidgloom Seraph", endLvl > 0 ? "Unlocked" : "None", endLvl > 0 ? ChatFormatting.DARK_RED : ChatFormatting.GRAY),
                        MenuIcons.kv("Riftstalker Bloodfiend", "None", ChatFormatting.GRAY),
                        MenuIcons.kv("Inferno Demonlord", blazeLvl > 0 ? "Unlocked" : "None", blazeLvl > 0 ? ChatFormatting.DARK_RED : ChatFormatting.GRAY),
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

        gui.setSlot(33, MenuIcons.button(
                Items.POWERED_RAIL,
                "Slayer Bonus Rewards",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Unlock bonuses by reaching a LVL", ChatFormatting.GRAY),
                        MenuIcons.plain("on the first 3 bosses.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(SkyblockIcons.CROSS + " LVL 6", ChatFormatting.RED),
                        MenuIcons.line(
                                MenuIcons.text("Earn ", ChatFormatting.GRAY),
                                MenuIcons.text("+3 ", ChatFormatting.GREEN),
                                MenuIcons.text("of any boss's main token", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("drop when slaying its mini-bosses.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(SkyblockIcons.CROSS + " LVL 7", ChatFormatting.RED),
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

    /**
     * 1:1 Boss Tier selection sub-GUI matching {@code reference/guis/339_voidgloom_seraph.md}.
     */
    public static void openBossMenu(ServerPlayer player, SlayerType type, boolean fromCombatSkill) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ServerGui gui = new ServerGui(6, Component.literal(type.getBossName()));

        Item icon = type == SlayerType.ENDERMAN ? Items.ENDER_PEARL : Items.BLAZE_POWDER;
        List<TierSpec> tiers = type == SlayerType.ENDERMAN ? ENDERMAN_TIERS : BLAZE_TIERS;

        // Row 1 (slots 11..14): Tier I..IV, slot 15 Tier V locked
        for (int i = 0; i < tiers.size(); i++) {
            TierSpec t = tiers.get(i);
            List<Component> tierLore = new java.util.ArrayList<>();
            tierLore.add(MenuIcons.plain(t.difficulty(), ChatFormatting.DARK_GRAY));
            tierLore.add(Component.empty());
            tierLore.add(MenuIcons.kv("Health", t.hp() + SkyblockIcons.HEALTH, ChatFormatting.RED));
            tierLore.add(MenuIcons.line(
                    MenuIcons.text("Damage: ", ChatFormatting.GRAY),
                    MenuIcons.text(t.dps() + " ", ChatFormatting.RED),
                    MenuIcons.text("per second", ChatFormatting.GRAY)
            ));
            tierLore.add(Component.empty());
            appendBossAbilitiesLore(type, t.tier(), tierLore);
            tierLore.add(MenuIcons.line(
                    MenuIcons.text("Reward: ", ChatFormatting.GRAY),
                    MenuIcons.text(t.slayerXp() + " " + type.getDisplayName() + " XP", ChatFormatting.LIGHT_PURPLE)
            ));
            tierLore.add(MenuIcons.plain("  + Boss drops", ChatFormatting.DARK_GRAY));
            tierLore.add(Component.empty());
            tierLore.add(MenuIcons.kv("Cost to start", t.coins() + " Coins", ChatFormatting.GOLD));
            tierLore.add(Component.empty());
            tierLore.add(MenuIcons.plain("Right-Click to learn more!", ChatFormatting.AQUA));
            tierLore.add(MenuIcons.plain("Click to slay!", ChatFormatting.YELLOW));

            gui.setSlot(11 + i, MenuIcons.button(
                    icon,
                    t.tier(),
                    MenuIcons.text(type.getBossName() + " " + t.roman(), t.color()),
                    tierLore,
                    false
            ), (p, s, a) -> {
                p.closeContainer();
                p.sendSystemMessage(MenuIcons.plain(
                        "Use /slayer to manage active quests or /mob to spawn "
                                + type.getBossName() + " " + t.roman() + ".",
                        ChatFormatting.YELLOW));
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
        ));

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
                        MenuIcons.plain("from the rare drops of this boss!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view drops!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(32, MenuIcons.button(
                Items.BOOK,
                "Slayer Recipes",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(type.getBossName(), ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Unlock recipes and collect rare", ChatFormatting.GRAY),
                        MenuIcons.plain("drops in order to craft powerful", ChatFormatting.GRAY),
                        MenuIcons.plain("items.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view recipes!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(34, MenuIcons.button(
                icon,
                type.getBossName() + " RNG Meter",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Your ", ChatFormatting.GRAY),
                                MenuIcons.text("RNG Meter ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("fills with ", ChatFormatting.GRAY),
                                MenuIcons.text(type.getDisplayName(), ChatFormatting.LIGHT_PURPLE)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("XP ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("every time you defeat", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(type.getBossName() + " III ", ChatFormatting.GREEN),
                                MenuIcons.text("or higher!", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("When your meter is full, your", ChatFormatting.GRAY),
                        MenuIcons.plain("selected drop will be guaranteed to", ChatFormatting.GRAY),
                        MenuIcons.plain("drop the next time you defeat the", ChatFormatting.GRAY),
                        MenuIcons.plain("boss!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Selected Drop", ChatFormatting.GRAY),
                        MenuIcons.plain("None", ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Progress: ", ChatFormatting.GRAY),
                                MenuIcons.text("0", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("%", ChatFormatting.DARK_PURPLE)
                        ),
                        MenuIcons.skyblockBar(0.0, 25, ChatFormatting.LIGHT_PURPLE, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text("0", ChatFormatting.LIGHT_PURPLE),
                                        MenuIcons.text("/", ChatFormatting.DARK_PURPLE),
                                        MenuIcons.text("0", ChatFormatting.LIGHT_PURPLE)
                                )),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ));

        MenuIcons.addNavigationRow(gui, 5, "Slayer", p -> open(p, fromCombatSkill));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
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
        List<Component> lore = new java.util.ArrayList<>();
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
