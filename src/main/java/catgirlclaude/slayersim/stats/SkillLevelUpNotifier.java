package catgirlclaude.slayersim.stats;

import catgirlclaude.slayersim.combat.CombatXpManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Centralized SkyBlock Skill level-up reward calculation and chat banner formatting,
 * matching live Hypixel SkyBlock skill menus and chat notifications.
 */
public final class SkillLevelUpNotifier {

    private static final String DIVIDER = "\u25AC".repeat(64);

    /**
     * Exact Coins awarded at each skill level (0..60) for standard skills
     * (Combat, Farming, Fishing, Mining, Foraging, Enchanting, Alchemy, Carpentry, Taming, Hunting, Social 1..25).
     */
    private static final double[] STANDARD_LEVEL_COINS = {
            0,
            100, 250, 500, 750, 1_000, 2_000, 3_000, 4_000, 5_000, 7_500,
            10_000, 15_000, 20_000, 25_000, 30_000, 40_000, 50_000, 65_000, 80_000, 100_000,
            125_000, 150_000, 175_000, 200_000, 225_000, 250_000, 275_000, 300_000, 325_000, 350_000,
            375_000, 400_000, 425_000, 450_000, 475_000, 500_000, 550_000, 600_000, 650_000, 700_000,
            750_000, 800_000, 850_000, 900_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000,
            1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000, 1_000_000
    };

    private SkillLevelUpNotifier() {
    }

    public static double getCoinsRewardForLevel(SkillType skill, int level) {
        if (skill == null || level <= 0 || level > skill.getMaxLevel()) {
            return 0.0;
        }
        if (skill == SkillType.RUNECRAFTING || skill == SkillType.DUNGEONEERING) {
            return 0.0;
        }
        return STANDARD_LEVEL_COINS[Math.min(level, STANDARD_LEVEL_COINS.length - 1)];
    }

    public static double sumCoinsReward(SkillType skill, int oldLevel, int newLevel) {
        if (skill == null || newLevel <= oldLevel) {
            return 0.0;
        }
        double total = 0.0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, skill.getMaxLevel()); lvl++) {
            total += getCoinsRewardForLevel(skill, lvl);
        }
        return total;
    }

    public static int getSkyblockXpRewardForLevel(SkillType skill, int level) {
        if (skill == null || !skill.countsForSkillAverage() || level <= 0 || level > skill.getMaxLevel()) {
            return 0;
        }
        if (level <= 10) {
            return 5;
        }
        if (level <= 25) {
            return 10;
        }
        if (level <= 50) {
            return 20;
        }
        return 30;
    }

    public static int sumSkyblockXpReward(SkillType skill, int oldLevel, int newLevel) {
        if (skill == null || newLevel <= oldLevel) {
            return 0;
        }
        int total = 0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, skill.getMaxLevel()); lvl++) {
            total += getSkyblockXpRewardForLevel(skill, lvl);
        }
        return total;
    }

    public static double getCombatMagicFindForLevel(int level) {
        if (level <= 0) {
            return 0.0;
        }
        if (level <= 10) {
            return 0.1;
        }
        if (level <= 25) {
            return 0.2;
        }
        if (level <= 40) {
            return 0.4;
        }
        return 0.5;
    }

    public static double sumCombatMagicFind(int oldLevel, int newLevel) {
        double total = 0.0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, SkillType.COMBAT.getMaxLevel()); lvl++) {
            total += getCombatMagicFindForLevel(lvl);
        }
        return roundTwoDecimals(total);
    }

    public static int getHealthBonusForLevel(SkillType skill, int level) {
        if (level <= 0) {
            return 0;
        }
        if (skill == SkillType.CARPENTRY) {
            return 1;
        }
        if (skill == SkillType.FARMING || skill == SkillType.FISHING) {
            if (level <= 14) {
                return 2;
            }
            if (level <= 19) {
                return 3;
            }
            if (level <= 25) {
                return 4;
            }
            return 5;
        }
        return 0;
    }

    public static int sumHealthBonus(SkillType skill, int oldLevel, int newLevel) {
        int total = 0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, skill.getMaxLevel()); lvl++) {
            total += getHealthBonusForLevel(skill, lvl);
        }
        return total;
    }

    public static int getSingleOrDoubleStatForLevel(int level) {
        if (level <= 0) {
            return 0;
        }
        return level <= 14 ? 1 : 2;
    }

    public static int sumSingleOrDoubleStat(int oldLevel, int newLevel, int maxLevel) {
        int total = 0;
        for (int lvl = Math.max(1, oldLevel + 1); lvl <= Math.min(newLevel, maxLevel); lvl++) {
            total += getSingleOrDoubleStatForLevel(lvl);
        }
        return total;
    }

    /**
     * Grants level-up coin rewards, invalidates cached stats, plays level-up sound,
     * and sends the SkyBlock Skill Level Up chat banner.
     */
    public static void onSkillLevelUp(
            ServerPlayer player,
            SkyblockProfile profile,
            SkillType skill,
            int oldLevel,
            int newLevel
    ) {
        if (player == null || profile == null || skill == null || newLevel <= oldLevel) {
            return;
        }
        double coins = sumCoinsReward(skill, oldLevel, newLevel);
        if (coins > 0.0) {
            profile.addPurse(coins);
        }
        StatPipeline.invalidate(player.getUUID());
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                1.0f, 1.0f
        );
        for (Component line : buildLevelUpMessages(skill, oldLevel, newLevel)) {
            player.sendSystemMessage(line);
        }
    }

    /**
     * Builds the exact multi-line Hypixel SkyBlock Skill Level Up chat message sequence.
     */
    public static List<Component> buildLevelUpMessages(SkillType skill, int oldLevel, int newLevel) {
        if (skill == null || newLevel <= oldLevel) {
            return List.of();
        }
        int clampedOld = Math.max(0, oldLevel);
        int clampedNew = Math.min(newLevel, skill.getMaxLevel());
        if (clampedNew <= clampedOld) {
            return List.of();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_AQUA));

        String newRoman = Enchant.toRoman(clampedNew);
        var header = MenuIcons.line(
                MenuIcons.text("  ", ChatFormatting.AQUA),
                MenuIcons.bold("SKILL LEVEL UP ", ChatFormatting.AQUA),
                MenuIcons.text(skill.getDisplayName() + " ", ChatFormatting.DARK_AQUA)
        );
        if (clampedOld > 0) {
            header.append(MenuIcons.text(Enchant.toRoman(clampedOld), ChatFormatting.DARK_GRAY));
            header.append(MenuIcons.text(SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
        }
        header.append(MenuIcons.text(newRoman, ChatFormatting.DARK_AQUA));
        header.withStyle(s -> s
                .withClickEvent(new ClickEvent.RunCommand("/skills"))
                .withHoverEvent(new HoverEvent.ShowText(MenuIcons.plain("Click to view skills!", ChatFormatting.YELLOW))));
        lines.add(header);

        List<Component> rewardLines = new ArrayList<>();
        int topLevelRewards = appendSkillRewards(skill, clampedOld, clampedNew, newRoman, rewardLines);

        if (!rewardLines.isEmpty()) {
            lines.add(Component.empty());
            lines.add(MenuIcons.bold(topLevelRewards == 1 ? "  REWARD" : "  REWARDS", ChatFormatting.GREEN));
            lines.addAll(rewardLines);
        }

        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_AQUA));
        return lines;
    }

    private static int appendSkillRewards(
            SkillType skill,
            int oldLevel,
            int newLevel,
            String newRoman,
            List<Component> out
    ) {
        int count = 0;
        switch (skill) {
            case COMBAT -> {
                if (oldLevel < 1 && newLevel >= 1) {
                    out.add(MenuIcons.line(
                            MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                            MenuIcons.text("Access to ", ChatFormatting.GREEN),
                            MenuIcons.text("Spider's Den", ChatFormatting.RED)
                    ));
                    count++;
                }
                if (oldLevel < 12 && newLevel >= 12) {
                    out.add(MenuIcons.line(
                            MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                            MenuIcons.text("Access to ", ChatFormatting.GREEN),
                            MenuIcons.text("The End", ChatFormatting.LIGHT_PURPLE)
                    ));
                    count++;
                }
                if (oldLevel < 20 && newLevel >= 20) {
                    out.add(MenuIcons.line(
                            MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                            MenuIcons.text("Access to ", ChatFormatting.GREEN),
                            MenuIcons.text("Zealot Bruiser Hideout", ChatFormatting.DARK_PURPLE)
                    ));
                    count++;
                }
                out.add(MenuIcons.plain("    Warrior " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldPct = (int) Math.round(CombatXpManager.getCombatDamageBonusPercent(oldLevel));
                int newPct = (int) Math.round(CombatXpManager.getCombatDamageBonusPercent(newLevel));
                if (oldLevel <= 0) {
                    out.add(MenuIcons.line(
                            MenuIcons.text("      Deal ", ChatFormatting.WHITE),
                            MenuIcons.text(newPct + "%", ChatFormatting.GREEN),
                            MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
                    ));
                } else {
                    out.add(MenuIcons.line(
                            MenuIcons.text("      Deal ", ChatFormatting.WHITE),
                            MenuIcons.text(oldPct + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                            MenuIcons.text(newPct + "%", ChatFormatting.GREEN),
                            MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
                    ));
                }
                double cc = roundTwoDecimals((newLevel - oldLevel) * 0.5);
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(formatDecimal(cc) + "%", ChatFormatting.BLUE),
                        MenuIcons.text(SkyblockIcons.CRIT_CHANCE + " Crit Chance", ChatFormatting.BLUE)
                ));
                count++;
                double mf = sumCombatMagicFind(oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(formatDecimal(mf), ChatFormatting.AQUA),
                        MenuIcons.text(SkyblockIcons.MAGIC_FIND + " Magic Find", ChatFormatting.AQUA)
                ));
                count++;
            }
            case FARMING -> {
                out.add(MenuIcons.plain("    Farmhand " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldFf = oldLevel * 4;
                int newFf = newLevel * 4;
                out.add(buildFortunePerkLine(oldLevel, oldFf, newFf, SkyblockIcons.FARMING_FORTUNE,
                        "Farming Fortune", ", which increases your chance for multiple crops."));
                int hp = sumHealthBonus(SkillType.FARMING, oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;
            }
            case MINING -> {
                out.add(MenuIcons.plain("    Spelunker " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldMf = oldLevel * 4;
                int newMf = newLevel * 4;
                out.add(buildFortunePerkLine(oldLevel, oldMf, newMf, SkyblockIcons.MINING_FORTUNE,
                        "Mining Fortune", ", which increases your chance for multiple ore drops."));
                int def = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.MINING.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(def), ChatFormatting.GREEN),
                        MenuIcons.text(SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN)
                ));
                count++;
            }
            case FORAGING -> {
                out.add(MenuIcons.plain("    Logger " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldFf = oldLevel * 4;
                int newFf = newLevel * 4;
                out.add(buildFortunePerkLine(oldLevel, oldFf, newFf, SkyblockIcons.FORAGING_FORTUNE,
                        "Foraging Fortune", ", which increases your chance for multiple logs."));
                int str = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.FORAGING.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(str), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED)
                ));
                count++;
            }
            case FISHING -> {
                out.add(MenuIcons.plain("    Treasure Hunter " + newRoman, ChatFormatting.YELLOW));
                count++;
                double oldTc = roundTwoDecimals(oldLevel * 0.1);
                double newTc = roundTwoDecimals(newLevel * 0.1);
                var tcLine = MenuIcons.line(
                        MenuIcons.text("      Grants ", ChatFormatting.WHITE),
                        MenuIcons.text("+", ChatFormatting.GREEN)
                );
                if (oldLevel > 0) {
                    tcLine.append(MenuIcons.text(formatDecimal(oldTc) + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                tcLine.append(MenuIcons.text(formatDecimal(newTc), ChatFormatting.GREEN));
                tcLine.append(MenuIcons.text(" ", ChatFormatting.WHITE));
                tcLine.append(MenuIcons.text(SkyblockIcons.TREASURE_CHANCE + " Treasure Chance", ChatFormatting.GOLD));
                tcLine.append(MenuIcons.text(".", ChatFormatting.WHITE));
                out.add(tcLine);
                int hp = sumHealthBonus(SkillType.FISHING, oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;
            }
            case ENCHANTING -> {
                out.add(MenuIcons.plain("    Conjurer " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldPct = oldLevel * 5;
                int newPct = newLevel * 5;
                var xpOrbLine = MenuIcons.line(MenuIcons.text("      Earn ", ChatFormatting.GRAY));
                if (oldLevel <= 0) {
                    xpOrbLine.append(MenuIcons.text("+" + newPct + "%", ChatFormatting.GREEN));
                } else {
                    xpOrbLine.append(MenuIcons.text(oldPct + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                    xpOrbLine.append(MenuIcons.text("+" + newPct + "%", ChatFormatting.GREEN));
                }
                xpOrbLine.append(MenuIcons.text(" ", ChatFormatting.WHITE));
                xpOrbLine.append(MenuIcons.text("XP Orbs", ChatFormatting.GREEN));
                xpOrbLine.append(MenuIcons.text(" from all sources.", ChatFormatting.GRAY));
                out.add(xpOrbLine);
                double abDmg = roundTwoDecimals((newLevel - oldLevel) * 0.5);
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(formatDecimal(abDmg) + "%", ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.ABILITY_DAMAGE + " Ability Damage", ChatFormatting.RED)
                ));
                count++;
                int intel = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.ENCHANTING.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(intel), ChatFormatting.AQUA),
                        MenuIcons.text(SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA)
                ));
                count++;
            }
            case ALCHEMY -> {
                out.add(MenuIcons.plain("    Brewer " + newRoman, ChatFormatting.YELLOW));
                count++;
                var brewLine = MenuIcons.line(MenuIcons.text("      Potions that you brew have a ", ChatFormatting.WHITE));
                if (oldLevel > 0) {
                    brewLine.append(MenuIcons.text(oldLevel + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                brewLine.append(MenuIcons.text(newLevel + "%", ChatFormatting.GREEN));
                brewLine.append(MenuIcons.text(" longer duration.", ChatFormatting.WHITE));
                out.add(brewLine);
                int intel = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.ALCHEMY.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(intel), ChatFormatting.AQUA),
                        MenuIcons.text(SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA)
                ));
                count++;
            }
            case CARPENTRY -> {
                int hp = sumHealthBonus(SkillType.CARPENTRY, oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;
                if (oldLevel < 3 && newLevel >= 3) {
                    out.add(MenuIcons.plain("    Quick Crafting", ChatFormatting.GREEN));
                    count++;
                }
                out.add(MenuIcons.line(
                        MenuIcons.text("    Furniture Recipe ", ChatFormatting.GRAY),
                        MenuIcons.text("(", ChatFormatting.DARK_GRAY),
                        MenuIcons.text("COMING SOON", ChatFormatting.DARK_RED),
                        MenuIcons.text(")", ChatFormatting.DARK_GRAY)
                ));
                count++;
            }
            case TAMING -> {
                out.add(MenuIcons.plain("    Zoologist " + newRoman, ChatFormatting.YELLOW));
                count++;
                var petExpLine = MenuIcons.line(MenuIcons.text("      Gain ", ChatFormatting.WHITE));
                if (oldLevel > 0) {
                    petExpLine.append(MenuIcons.text(oldLevel + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                petExpLine.append(MenuIcons.text(newLevel + "%", ChatFormatting.GREEN));
                petExpLine.append(MenuIcons.text(" extra pet exp.", ChatFormatting.WHITE));
                out.add(petExpLine);

                double oldShare = roundTwoDecimals(oldLevel * 0.2);
                double newShare = roundTwoDecimals(newLevel * 0.2);
                var shareLine = MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text("Gain ", ChatFormatting.WHITE)
                );
                if (oldLevel > 0) {
                    shareLine.append(MenuIcons.text(formatDecimal(oldShare) + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                shareLine.append(MenuIcons.text(formatDecimal(newShare) + "%", ChatFormatting.GREEN));
                shareLine.append(MenuIcons.text(" Exp Share rate.", ChatFormatting.WHITE));
                out.add(shareLine);
                count++;

                int petLuck = newLevel - oldLevel;
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(petLuck), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text(SkyblockIcons.PET_LUCK + " Pet Luck", ChatFormatting.LIGHT_PURPLE)
                ));
                count++;
            }
            case HUNTING -> {
                out.add(MenuIcons.plain("    Charming " + newRoman, ChatFormatting.YELLOW));
                count++;
                double oldCc = roundTwoDecimals(oldLevel * 0.04);
                double newCc = roundTwoDecimals(newLevel * 0.04);
                var ccLine = MenuIcons.line(
                        MenuIcons.text("      Grants ", ChatFormatting.WHITE),
                        MenuIcons.text("+", ChatFormatting.GREEN)
                );
                if (oldLevel > 0) {
                    ccLine.append(MenuIcons.text(formatDecimal(oldCc) + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                ccLine.append(MenuIcons.text(formatDecimal(newCc), ChatFormatting.GREEN));
                ccLine.append(MenuIcons.text(" ", ChatFormatting.WHITE));
                ccLine.append(MenuIcons.text(SkyblockIcons.HEART_EXCLAMATION + " Charm Chance", ChatFormatting.AQUA));
                ccLine.append(MenuIcons.text(".", ChatFormatting.WHITE));
                out.add(ccLine);

                int hf = newLevel - oldLevel;
                out.add(MenuIcons.line(
                        MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hf), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text(SkyblockIcons.HUNTING_FORTUNE + " Hunting Fortune", ChatFormatting.LIGHT_PURPLE)
                ));
                count++;
            }
            case RUNECRAFTING -> {
                out.add(MenuIcons.line(
                        MenuIcons.text("    Access to Level ", ChatFormatting.GRAY),
                        MenuIcons.text(String.valueOf(newLevel), ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(" Runes", ChatFormatting.GRAY)
                ));
                count++;
            }
            case DUNGEONEERING -> {
                out.add(MenuIcons.plain("    Dungeon Stat Boost", ChatFormatting.GRAY));
                count++;
            }
            case SOCIAL -> {
                // Social awards Coins only (appended below).
            }
        }

        double coins = sumCoinsReward(skill, oldLevel, newLevel);
        if (coins > 0.0) {
            out.add(MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(MenuIcons.formatStatNumber(coins) + " Coins", ChatFormatting.GOLD)
            ));
            count++;
        }

        int sbXp = sumSkyblockXpReward(skill, oldLevel, newLevel);
        if (sbXp > 0) {
            out.add(MenuIcons.line(
                    MenuIcons.text("    +", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(sbXp + " SkyBlock XP", ChatFormatting.AQUA)
            ));
            count++;
        }
        return count;
    }

    private static Component buildFortunePerkLine(
            int oldLevel,
            int oldFortune,
            int newFortune,
            String icon,
            String fortuneName,
            String trailingText
    ) {
        var line = MenuIcons.line(
                MenuIcons.text("      Grants ", ChatFormatting.WHITE),
                MenuIcons.text("+", ChatFormatting.GREEN)
        );
        if (oldLevel > 0) {
            line.append(MenuIcons.text(oldFortune + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
        }
        line.append(MenuIcons.text(String.valueOf(newFortune), ChatFormatting.GREEN));
        line.append(MenuIcons.text(" ", ChatFormatting.WHITE));
        line.append(MenuIcons.text(icon + " " + fortuneName, ChatFormatting.GOLD));
        line.append(MenuIcons.text(trailingText, ChatFormatting.WHITE));
        return line;
    }

    private static double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    static String formatDecimal(double value) {
        double rounded = roundTwoDecimals(value);
        if (Math.abs(rounded - Math.rint(rounded)) < 1e-9) {
            return String.format(Locale.ROOT, "%.0f", rounded);
        }
        String formatted = String.format(Locale.ROOT, "%.2f", rounded);
        if (formatted.endsWith("0")) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        return formatted;
    }
}
