package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.slayer.SlayerType;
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

    private record TierSpec(int tier, String roman, ChatFormatting color, String hp, String dps, String coins, int slayerXp, int combatXpReq) {
    }

    private static final List<TierSpec> ENDERMAN_TIERS = List.of(
            new TierSpec(1, "I", ChatFormatting.GREEN, "300,000", "1,200", "2,000", 5, 2_750),
            new TierSpec(2, "II", ChatFormatting.YELLOW, "12,000,000", "5,000", "10,000", 25, 6_600),
            new TierSpec(3, "III", ChatFormatting.RED, "50,000,000", "12,000", "50,000", 100, 11_000),
            new TierSpec(4, "IV", ChatFormatting.DARK_RED, "210,000,000", "21,000", "100,000", 500, 22_000)
    );

    private static final List<TierSpec> BLAZE_TIERS = List.of(
            new TierSpec(1, "I", ChatFormatting.GREEN, "2,500,000", "1,500", "2,000", 5, 3_600),
            new TierSpec(2, "II", ChatFormatting.YELLOW, "15,000,000", "5,500", "10,000", 25, 7_200),
            new TierSpec(3, "III", ChatFormatting.RED, "45,000,000", "13,000", "50,000", 100, 14_400),
            new TierSpec(4, "IV", ChatFormatting.DARK_RED, "150,000,000", "24,000", "100,000", 500, 28_800)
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
        setBossCard(gui, 10, Items.ROTTEN_FLESH, "Revenant Horror",
                SkyblockIcons.UNDEAD + " Undead", ChatFormatting.DARK_GREEN,
                List.of("Abhorrent Zombie stuck between", "life and death for an eternity."),
                "Zombie Slayer: LVL 0", "Click to view boss!", ChatFormatting.YELLOW, null);

        setBossCard(gui, 11, Items.COBWEB, "Tarantula Broodfather",
                SkyblockIcons.ARTHROPOD + " Arthropod", ChatFormatting.DARK_RED,
                List.of("Monstrous Spider who poisons", "and devours its victims."),
                "Spider Slayer: LVL 0", "Click to view boss!", ChatFormatting.YELLOW, null);

        setBossCard(gui, 12, Items.MUTTON, "Sven Packmaster",
                SkyblockIcons.ANIMAL + " Animal", ChatFormatting.GREEN,
                List.of("Rabid Wolf genetically modified", "by a famous mad scientist. Eats", "bones and flesh."),
                "Wolf Slayer: LVL 0", "Click to view boss!", ChatFormatting.YELLOW, null);

        int endLvl = profile.getSlayerLevel(SlayerType.ENDERMAN);
        setBossCard(gui, 13, Items.ENDER_PEARL, "Voidgloom Seraph",
                SkyblockIcons.ENDER + " Ender", ChatFormatting.DARK_PURPLE,
                List.of("\"If Necron is the right-hand of the", "Wither King, this dark demigod is the", "left-hand.\" — Maddox"),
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
            gui.setSlot(27, MenuIcons.backButton("Combat Skill"), (p, s, a) -> SkillsGui.openCombatSkill(p, 0));
        }

        gui.setSlot(28, MenuIcons.button(
                Items.GRAY_DYE,
                "Auto-Slayer",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Upon defeating a boss, automatically", ChatFormatting.GRAY),
                        MenuIcons.plain("completes the quest and starts", ChatFormatting.GRAY),
                        MenuIcons.plain("another of the same type if you", ChatFormatting.GRAY),
                        MenuIcons.plain("have enough coins in your purse or", ChatFormatting.GRAY),
                        MenuIcons.plain("bank.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Currently", "Disabled", ChatFormatting.RED)
                )
        ));

        gui.setSlot(29, MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                "Slayer Leaderboards",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Ultimate bragging rights", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Revenant Horror", "N/A", ChatFormatting.GRAY),
                        MenuIcons.kv("Tarantula Broodfather", "N/A", ChatFormatting.GRAY),
                        MenuIcons.kv("Sven Packmaster", "N/A", ChatFormatting.GRAY),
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
                        MenuIcons.kv("Voidgloom Seraph", endLvl > 0 ? "Unlocked" : "None", endLvl > 0 ? ChatFormatting.DARK_RED : ChatFormatting.GRAY),
                        MenuIcons.kv("Inferno Demonlord", blazeLvl > 0 ? "Unlocked" : "None", blazeLvl > 0 ? ChatFormatting.DARK_RED : ChatFormatting.GRAY)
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
                        MenuIcons.plain("Earn +3 of any boss's main token", ChatFormatting.GRAY),
                        MenuIcons.plain("drop when slaying its mini-bosses.", ChatFormatting.GRAY)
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
            gui.setSlot(11 + i, MenuIcons.button(
                    icon,
                    t.tier(),
                    MenuIcons.line(
                            MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.DARK_GRAY),
                            MenuIcons.text(type.getBossName() + " " + t.roman(), t.color())
                    ),
                    List.of(
                            MenuIcons.kv("Health", t.hp() + SkyblockIcons.HEALTH, ChatFormatting.RED),
                            MenuIcons.kv("Damage", t.dps() + " per second", ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("Reward: ", ChatFormatting.GRAY),
                                    MenuIcons.text(t.slayerXp() + " " + type.getDisplayName() + " XP", ChatFormatting.LIGHT_PURPLE)
                            ),
                            MenuIcons.line(
                                    MenuIcons.text("  ", ChatFormatting.GRAY),
                                    MenuIcons.text("+Boss drops", ChatFormatting.DARK_GRAY)
                            ),
                            Component.empty(),
                            MenuIcons.kv("Combat XP to spawn", String.format(Locale.ROOT, "%,d", t.combatXpReq()), ChatFormatting.DARK_AQUA),
                            MenuIcons.kv("Cost to start", t.coins() + " coins", ChatFormatting.GOLD),
                            Component.empty(),
                            MenuIcons.plain("Click to slay!", ChatFormatting.YELLOW)
                    ),
                    false
            ), (p, s, a) -> {
                p.closeContainer();
                p.sendSystemMessage(MenuIcons.plain(
                        "Slayer quests for " + type.getBossName() + " " + t.roman()
                                + " activate in Phases 6–7! Adjust XP in /centauri or /slayer.",
                        ChatFormatting.YELLOW));
            });
        }

        gui.setSlot(15, MenuIcons.button(
                Items.COAL_BLOCK,
                MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.SKULL + " ", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(type.getBossName() + " V", ChatFormatting.DARK_PURPLE)
                ),
                List.of(MenuIcons.plain("This tier is not released yet!", ChatFormatting.GRAY))
        ));

        int lvl = profile.getSlayerLevel(type);
        long xp = profile.getSlayerXp(type);

        // Row 3 (slots 28, 30, 32, 34)
        gui.setSlot(28, MenuIcons.button(
                Items.GOLD_BLOCK,
                "Boss Leveling Rewards",
                ChatFormatting.DARK_PURPLE,
                List.of(
                        MenuIcons.kv(type.getDisplayName() + " LVL", Integer.toString(lvl), ChatFormatting.YELLOW),
                        MenuIcons.kv("Slayer XP", String.format(Locale.ROOT, "%,d XP", xp), ChatFormatting.LIGHT_PURPLE),
                        Component.empty(),
                        MenuIcons.plain("Click to view levels!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(30, MenuIcons.button(
                Items.GOLD_NUGGET,
                "Boss Drops",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("View every drop from this", ChatFormatting.GRAY),
                        MenuIcons.plain("Slayer boss and their odds.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view drops!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(32, MenuIcons.button(
                Items.BOOK,
                "Slayer Recipes",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("View special recipes unlocked", ChatFormatting.GRAY),
                        MenuIcons.plain("from leveling this Slayer boss.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view recipes!", ChatFormatting.YELLOW)
                )
        ));

        gui.setSlot(34, MenuIcons.button(
                icon,
                "RNG Meter",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.plain("Select a rare drop to guarantee", ChatFormatting.GRAY),
                        MenuIcons.plain("it after accumulating Slayer XP.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.skyblockBar(0.0, 20, ChatFormatting.LIGHT_PURPLE, ChatFormatting.WHITE,
                                MenuIcons.text("0%", ChatFormatting.LIGHT_PURPLE)),
                        Component.empty(),
                        MenuIcons.plain("Click to open RNG Meter!", ChatFormatting.YELLOW)
                )
        ));

        MenuIcons.addNavigationRow(gui, 5, "Slayer", p -> open(p, fromCombatSkill));
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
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
