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
 * Centralized SkyBlock Skill level-up reward notification and chat/GUI reward line formatting,
 * delegating all reward math to {@link SkillRewards}.
 */
public final class SkillLevelUpNotifier {

    private static final String DIVIDER = "\u25AC".repeat(64);
    private static final String CHAT_INDENT = "    ";
    private static final String GUI_INDENT = "  ";

    public record RewardLines(int topLevelCount, List<Component> lines) {
    }

    private SkillLevelUpNotifier() {
    }

    public static double getCoinsRewardForLevel(SkillType skill, int level) {
        return SkillRewards.getCoinsForLevel(skill, level);
    }

    public static double sumCoinsReward(SkillType skill, int oldLevel, int newLevel) {
        return SkillRewards.sumCoins(skill, oldLevel, newLevel);
    }

    public static int getSkyblockXpRewardForLevel(SkillType skill, int level) {
        return SkillRewards.getSkyblockXpForLevel(skill, level);
    }

    public static int sumSkyblockXpReward(SkillType skill, int oldLevel, int newLevel) {
        return SkillRewards.sumSkyblockXp(skill, oldLevel, newLevel);
    }

    public static double getCombatMagicFindForLevel(int level) {
        return SkillRewards.getCombatMagicFindForLevel(level);
    }

    public static double sumCombatMagicFind(int oldLevel, int newLevel) {
        return SkillRewards.sumCombatMagicFind(oldLevel, newLevel);
    }

    public static int getHealthBonusForLevel(SkillType skill, int level) {
        return SkillRewards.getHealthBonusForLevel(skill, level);
    }

    public static int sumHealthBonus(SkillType skill, int oldLevel, int newLevel) {
        return SkillRewards.sumHealthBonus(skill, oldLevel, newLevel);
    }

    public static int getSingleOrDoubleStatForLevel(int level) {
        return SkillRewards.getSingleOrDoubleStatForLevel(level);
    }

    public static int sumSingleOrDoubleStat(int oldLevel, int newLevel, int maxLevel) {
        return SkillRewards.sumSingleOrDoubleStat(oldLevel, newLevel, maxLevel);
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

        int gainedSbXp = sumSkyblockXpReward(skill, oldLevel, newLevel);
        if (gainedSbXp > 0) {
            int newTotal = SkyblockLevelRewards.computeSkyblockXp(profile);
            int oldTotal = Math.max(0, newTotal - gainedSbXp);
            SkyblockLevelNotifier.onSkyblockXpGained(player, profile, oldTotal, newTotal, skill.getDisplayName() + " Level Up");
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
        int topLevelRewards = appendSkillRewards(skill, clampedOld, clampedNew, newRoman, CHAT_INDENT, rewardLines);

        if (!rewardLines.isEmpty()) {
            lines.add(Component.empty());
            lines.add(MenuIcons.bold(topLevelRewards == 1 ? "  REWARD" : "  REWARDS", ChatFormatting.GREEN));
            lines.addAll(rewardLines);
        }

        lines.add(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_AQUA));
        return lines;
    }

    /**
     * Builds GUI-formatted reward lines (2-space base indent) for a single level {@code level}
     * of {@code skill}, shared across {@code Your Skills} previews and per-skill progression GUIs.
     */
    public static RewardLines buildRewardLinesForLevel(SkillType skill, int level) {
        if (skill == null || level <= 0 || level > skill.getMaxLevel()) {
            return new RewardLines(0, List.of());
        }
        List<Component> out = new ArrayList<>();
        int count = appendSkillRewards(skill, level - 1, level, Enchant.toRoman(level), GUI_INDENT, out);
        return new RewardLines(count, List.copyOf(out));
    }

    private static int appendSkillRewards(
            SkillType skill,
            int oldLevel,
            int newLevel,
            String newRoman,
            String indent,
            List<Component> out
    ) {
        String subIndent = indent + "  ";
        int count = 0;
        switch (skill) {
            case COMBAT -> {
                if (oldLevel < 1 && newLevel >= 1) {
                    out.add(accessUnlockLine(indent, "Spider's Den", ChatFormatting.RED));
                    count++;
                }
                if (oldLevel < 12 && newLevel >= 12) {
                    out.add(accessUnlockLine(indent, "The End", ChatFormatting.LIGHT_PURPLE));
                    count++;
                }
                if (oldLevel < 15 && newLevel >= 15) {
                    out.add(MenuIcons.plain(indent + "Intermediate Accessory Bag Powers", ChatFormatting.GRAY));
                    count++;
                }
                if (oldLevel < 20 && newLevel >= 20) {
                    out.add(accessUnlockLine(indent, "Zealot Bruiser Hideout", ChatFormatting.DARK_PURPLE));
                    count++;
                }
                if (oldLevel < 22 && newLevel >= 22) {
                    out.add(accessUnlockLine(indent, "Crimson Isle", ChatFormatting.RED));
                    count++;
                }
                out.add(MenuIcons.plain(indent + "Warrior " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldPct = (int) Math.round(CombatXpManager.getCombatDamageBonusPercent(oldLevel));
                int newPct = (int) Math.round(CombatXpManager.getCombatDamageBonusPercent(newLevel));
                if (oldLevel <= 0) {
                    out.add(MenuIcons.line(
                            MenuIcons.text(subIndent + "Deal ", ChatFormatting.WHITE),
                            MenuIcons.text(newPct + "%", ChatFormatting.GREEN),
                            MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
                    ));
                } else {
                    out.add(MenuIcons.line(
                            MenuIcons.text(subIndent + "Deal ", ChatFormatting.WHITE),
                            MenuIcons.text(oldPct + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                            MenuIcons.text(newPct + "%", ChatFormatting.GREEN),
                            MenuIcons.text(" more damage to mobs.", ChatFormatting.WHITE)
                    ));
                }
                double cc = SkillRewards.roundTwoDecimals((newLevel - oldLevel) * 0.5);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(formatDecimal(cc) + "%", ChatFormatting.BLUE),
                        MenuIcons.text(SkyblockIcons.CRIT_CHANCE + " Crit Chance", ChatFormatting.BLUE)
                ));
                count++;
                double mf = sumCombatMagicFind(oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(formatDecimal(mf), ChatFormatting.AQUA),
                        MenuIcons.text(SkyblockIcons.MAGIC_FIND + " Magic Find", ChatFormatting.AQUA)
                ));
                count++;
            }
            case FARMING -> {
                if (oldLevel < 1 && newLevel >= 1) {
                    out.add(accessUnlockLine(indent, "The Barn", ChatFormatting.AQUA));
                    count++;
                }
                if (oldLevel < 5 && newLevel >= 5) {
                    out.add(accessUnlockLine(indent, "Mushroom Desert", ChatFormatting.YELLOW));
                    count++;
                }
                out.add(MenuIcons.plain(indent + "Farmhand " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldFf = oldLevel * 4;
                int newFf = newLevel * 4;
                out.add(buildFortunePerkLine(subIndent, oldLevel, oldFf, newFf, SkyblockIcons.FARMING_FORTUNE,
                        "Farming Fortune", ", which increases your chance for multiple crops."));
                int hp = sumHealthBonus(SkillType.FARMING, oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;
            }
            case MINING -> {
                if (oldLevel < 1 && newLevel >= 1) {
                    out.add(accessUnlockLine(indent, "Gold Mine", ChatFormatting.GOLD));
                    count++;
                }
                if (oldLevel < 5 && newLevel >= 5) {
                    out.add(accessUnlockLine(indent, "Deep Caverns", ChatFormatting.AQUA));
                    count++;
                }
                if (oldLevel < 12 && newLevel >= 12) {
                    out.add(accessUnlockLine(indent, "Dwarven Mines", ChatFormatting.DARK_GREEN));
                    count++;
                }
                out.add(MenuIcons.plain(indent + "Spelunker " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldMf = oldLevel * 4;
                int newMf = newLevel * 4;
                out.add(buildFortunePerkLine(subIndent, oldLevel, oldMf, newMf, SkyblockIcons.MINING_FORTUNE,
                        "Mining Fortune", ", which increases your chance for multiple ore drops."));
                int def = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.MINING.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(def), ChatFormatting.GREEN),
                        MenuIcons.text(SkyblockIcons.DEFENSE + " Defense", ChatFormatting.GREEN)
                ));
                count++;
            }
            case FORAGING -> {
                if (oldLevel < 1 && newLevel >= 1) {
                    out.add(accessUnlockLine(indent, "The Park", ChatFormatting.DARK_GREEN));
                    count++;
                }
                out.add(MenuIcons.plain(indent + "Logger " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldFf = oldLevel * 4;
                int newFf = newLevel * 4;
                out.add(buildFortunePerkLine(subIndent, oldLevel, oldFf, newFf, SkyblockIcons.FORAGING_FORTUNE,
                        "Foraging Fortune", ", which increases your chance for multiple logs."));
                int str = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.FORAGING.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(str), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.STRENGTH + " Strength", ChatFormatting.RED)
                ));
                count++;
            }
            case FISHING -> {
                out.add(MenuIcons.plain(indent + "Treasure Hunter " + newRoman, ChatFormatting.YELLOW));
                count++;
                double oldTc = SkillRewards.roundTwoDecimals(oldLevel * 0.1);
                double newTc = SkillRewards.roundTwoDecimals(newLevel * 0.1);
                var tcLine = MenuIcons.line(
                        MenuIcons.text(subIndent + "Grants ", ChatFormatting.WHITE),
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
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;
            }
            case ENCHANTING -> {
                out.add(MenuIcons.plain(indent + "Conjurer " + newRoman, ChatFormatting.YELLOW));
                count++;
                int oldPct = oldLevel * 5;
                int newPct = newLevel * 5;
                var xpOrbLine = MenuIcons.line(MenuIcons.text(subIndent + "Earn ", ChatFormatting.GRAY));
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
                double abDmg = SkillRewards.roundTwoDecimals((newLevel - oldLevel) * 0.5);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(formatDecimal(abDmg) + "%", ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.ABILITY_DAMAGE + " Ability Damage", ChatFormatting.RED)
                ));
                count++;
                int intel = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.ENCHANTING.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(intel), ChatFormatting.AQUA),
                        MenuIcons.text(SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA)
                ));
                count++;
            }
            case ALCHEMY -> {
                out.add(MenuIcons.plain(indent + "Brewer " + newRoman, ChatFormatting.YELLOW));
                count++;
                var brewLine = MenuIcons.line(MenuIcons.text(subIndent + "Potions that you brew have a ", ChatFormatting.WHITE));
                if (oldLevel > 0) {
                    brewLine.append(MenuIcons.text(oldLevel + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                brewLine.append(MenuIcons.text(newLevel + "%", ChatFormatting.GREEN));
                brewLine.append(MenuIcons.text(" longer duration.", ChatFormatting.WHITE));
                out.add(brewLine);
                int intel = sumSingleOrDoubleStat(oldLevel, newLevel, SkillType.ALCHEMY.getMaxLevel());
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(intel), ChatFormatting.AQUA),
                        MenuIcons.text(SkyblockIcons.INTELLIGENCE + " Intelligence", ChatFormatting.AQUA)
                ));
                count++;
            }
            case CARPENTRY -> {
                int hp = sumHealthBonus(SkillType.CARPENTRY, oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;
                if (oldLevel < 3 && newLevel >= 3) {
                    out.add(MenuIcons.plain(indent + "Quick Crafting", ChatFormatting.GREEN));
                    count++;
                }
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "Furniture Recipe ", ChatFormatting.GRAY),
                        MenuIcons.text("(", ChatFormatting.DARK_GRAY),
                        MenuIcons.text("COMING SOON", ChatFormatting.DARK_RED),
                        MenuIcons.text(")", ChatFormatting.DARK_GRAY)
                ));
                count++;
            }
            case TAMING -> {
                out.add(MenuIcons.plain(indent + "Zoologist " + newRoman, ChatFormatting.YELLOW));
                count++;
                var petExpLine = MenuIcons.line(MenuIcons.text(subIndent + "Gain ", ChatFormatting.WHITE));
                if (oldLevel > 0) {
                    petExpLine.append(MenuIcons.text(oldLevel + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                petExpLine.append(MenuIcons.text(newLevel + "%", ChatFormatting.GREEN));
                petExpLine.append(MenuIcons.text(" extra pet exp.", ChatFormatting.WHITE));
                out.add(petExpLine);

                double oldShare = SkillRewards.roundTwoDecimals(oldLevel * 0.2);
                double newShare = SkillRewards.roundTwoDecimals(newLevel * 0.2);
                var shareLine = MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text("Gain ", ChatFormatting.WHITE)
                );
                if (oldLevel > 0) {
                    shareLine.append(MenuIcons.text(formatDecimal(oldShare) + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY));
                }
                shareLine.append(MenuIcons.text(formatDecimal(newShare) + "%", ChatFormatting.GREEN));
                shareLine.append(MenuIcons.text(" Exp Share rate.", ChatFormatting.WHITE));
                out.add(shareLine);
                count++;

                int petGrowth = newLevel - oldLevel;
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(petGrowth), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text(SkyblockIcons.PET_GROWTH + " Pet Growth", ChatFormatting.LIGHT_PURPLE)
                ));
                count++;
            }
            case HUNTING -> {
                out.add(MenuIcons.plain(indent + "Charming " + newRoman, ChatFormatting.YELLOW));
                count++;
                double oldCc = SkillRewards.roundTwoDecimals(oldLevel * 0.04);
                double newCc = SkillRewards.roundTwoDecimals(newLevel * 0.04);
                var ccLine = MenuIcons.line(
                        MenuIcons.text(subIndent + "Grants ", ChatFormatting.WHITE),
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
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hf), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text(SkyblockIcons.HUNTING_FORTUNE + " Hunting Fortune", ChatFormatting.LIGHT_PURPLE)
                ));
                count++;
            }
            case RUNECRAFTING -> {
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "Access to Level ", ChatFormatting.GRAY),
                        MenuIcons.text(String.valueOf(newLevel), ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(" Runes", ChatFormatting.GRAY)
                ));
                count++;
            }
            case SOCIAL -> {
                for (int lvl = oldLevel + 1; lvl <= newLevel; lvl++) {
                    SkillRewards.SocialUnlock unlock = SkillRewards.getSocialUnlockForLevel(lvl);
                    if (unlock != null) {
                        var unlockLine = MenuIcons.line(
                                MenuIcons.text(indent + unlock.prefix(), ChatFormatting.WHITE),
                                MenuIcons.text(unlock.highlight(), ChatFormatting.LIGHT_PURPLE)
                        );
                        if (!unlock.suffix().isEmpty()) {
                            unlockLine.append(MenuIcons.text(unlock.suffix(), ChatFormatting.WHITE));
                        }
                        out.add(unlockLine);
                        count++;
                    }
                }
            }
            case DUNGEONEERING -> {
                int hp = sumHealthBonus(SkillType.DUNGEONEERING, oldLevel, newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                        MenuIcons.text(String.valueOf(hp), ChatFormatting.RED),
                        MenuIcons.text(SkyblockIcons.HEALTH + " Health", ChatFormatting.RED)
                ));
                count++;

                int oldBoost = SkillRewards.getCatacombsStatBoostPercent(oldLevel);
                int newBoost = SkillRewards.getCatacombsStatBoostPercent(newLevel);
                out.add(MenuIcons.line(
                        MenuIcons.text(indent + "Increases the base stats of your dungeon items and healing in dungeons by ", ChatFormatting.GRAY),
                        MenuIcons.text(oldBoost + SkyblockIcons.ARROW_RIGHT, ChatFormatting.DARK_GRAY),
                        MenuIcons.text(newBoost + "%", ChatFormatting.RED),
                        MenuIcons.text(" while in ", ChatFormatting.GRAY),
                        MenuIcons.text("The Catacombs", ChatFormatting.RED),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                ));
                count++;
            }
        }

        double coins = sumCoinsReward(skill, oldLevel, newLevel);
        if (coins > 0.0) {
            out.add(MenuIcons.line(
                    MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(MenuIcons.formatStatNumber(coins) + " Coins", ChatFormatting.GOLD)
            ));
            count++;
        }

        int sbXp = sumSkyblockXpReward(skill, oldLevel, newLevel);
        if (sbXp > 0) {
            out.add(MenuIcons.line(
                    MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                    MenuIcons.text(sbXp + " SkyBlock XP", ChatFormatting.AQUA)
            ));
            count++;
        }
        return count;
    }

    private static Component accessUnlockLine(String indent, String areaName, ChatFormatting areaColor) {
        return MenuIcons.line(
                MenuIcons.text(indent + "+", ChatFormatting.DARK_GRAY),
                MenuIcons.text("Access to ", ChatFormatting.GREEN),
                MenuIcons.text(areaName, areaColor)
        );
    }

    private static Component buildFortunePerkLine(
            String subIndent,
            int oldLevel,
            int oldFortune,
            int newFortune,
            String icon,
            String fortuneName,
            String trailingText
    ) {
        var line = MenuIcons.line(
                MenuIcons.text(subIndent + "Grants ", ChatFormatting.WHITE),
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

    static String formatDecimal(double value) {
        double rounded = SkillRewards.roundTwoDecimals(value);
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
