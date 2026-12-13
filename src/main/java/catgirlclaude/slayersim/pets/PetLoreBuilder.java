package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.data.PetStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Unidirectional Hypixel-accurate display name and lore builder for pets in menus and items.
 */
public final class PetLoreBuilder {

    private static final Stat[] PET_STAT_ORDER = {
            Stat.HEALTH,
            Stat.DEFENSE,
            Stat.TRUE_DEFENSE,
            Stat.DAMAGE,
            Stat.STRENGTH,
            Stat.CRIT_CHANCE,
            Stat.CRIT_DAMAGE,
            Stat.BONUS_ATTACK_SPEED,
            Stat.INTELLIGENCE,
            Stat.SPEED,
            Stat.HEAT_RESISTANCE,
            Stat.COLD_RESISTANCE,
            Stat.MINING_SPEED,
            Stat.MINING_FORTUNE,
            Stat.PRISTINE,
            Stat.SEA_CREATURE_CHANCE,
            Stat.PET_GROWTH
    };

    private PetLoreBuilder() {
    }

    public static Component buildDisplayName(PetStorage.PetRecord record, boolean includeFavoriteStar) {
        PetType type = PetRegistry.getOrDefault(record.petTypeId());
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        Rarity effectiveRarity = PetStatCalculator.computeEffectiveRarity(record);
        int level = PetLeveling.getLevelForXp(type, baseRarity, record.xp());

        MutableComponent out = MenuIcons.line();
        if (includeFavoriteStar && record.favorite()) {
            out.append(MenuIcons.text("⭐ ", ChatFormatting.YELLOW));
        }
        out.append(MenuIcons.text("[Lvl " + level + "] ", ChatFormatting.GRAY));
        out.append(MenuIcons.text(type.displayName(), effectiveRarity.getColor()));
        return out;
    }

    public static List<Component> buildMenuLore(
            PetStorage.PetRecord record,
            SkyblockProfile profile,
            boolean active,
            boolean inExpShare,
            boolean includeMenuHints
    ) {
        PetType type = PetRegistry.getOrDefault(record.petTypeId());
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        Rarity effectiveRarity = PetStatCalculator.computeEffectiveRarity(record);
        int level = PetLeveling.getLevelForXp(type, baseRarity, record.xp());

        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(type.categoryLabel(), ChatFormatting.DARK_GRAY));

        // Stats block
        StatBlock stats = PetStatCalculator.computePetStats(record, profile);
        List<Component> statLines = new ArrayList<>();
        for (Stat stat : PET_STAT_ORDER) {
            double val = stats.get(stat);
            if (Math.abs(val) > 1e-6) {
                String suffix = stat.isPercentage() ? "%" : "";
                ChatFormatting valColor = statStatValueColor(stat);
                statLines.add(MenuIcons.line(
                        MenuIcons.text(stat.getDisplayName() + ": ", ChatFormatting.GRAY),
                        MenuIcons.text("+" + MenuIcons.formatStatNumber(val) + suffix, valColor)
                ));
            }
        }
        if (!statLines.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(statLines);
        }

        // Perks
        for (List<Component> perkLines : type.renderPerks(effectiveRarity, level)) {
            lore.add(Component.empty());
            lore.addAll(perkLines);
        }

        // Held item
        if (record.heldItemId().isPresent()) {
            PetItemType held = PetItemRegistry.get(record.heldItemId().get());
            if (held != null) {
                lore.add(Component.empty());
                lore.add(MenuIcons.line(
                        MenuIcons.text("Held Item: ", ChatFormatting.GOLD),
                        MenuIcons.text(held.displayName(), held.rarity().getColor())
                ));
                lore.addAll(held.effectLore());
            }
        }

        // Exp Share badge
        if (inExpShare) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Receiving Exp Share!", ChatFormatting.GREEN));
        }

        // Level / XP Progress
        lore.add(Component.empty());
        appendProgressLines(lore, record);

        if (KatUpgradeRegistry.hasUpgrade(type, baseRarity)) {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Can be upgraded at Kat in The Hub!", ChatFormatting.DARK_GRAY));
        }

        if (includeMenuHints) {
            lore.add(Component.empty());
            lore.add(active
                    ? MenuIcons.plain("Click to despawn!", ChatFormatting.RED)
                    : MenuIcons.plain("Left-click to summon!", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Shift Left-click to toggle as favorite!", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Right-click to convert to an item!", ChatFormatting.YELLOW));
        } else {
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Right-click to add this pet to your pet menu!", ChatFormatting.YELLOW));
            lore.add(Component.empty());
            lore.add(MenuIcons.bold(effectiveRarity.getDisplayName() + " PET", effectiveRarity.getColor()));
        }
        return lore;
    }

    public static void appendProgressLines(List<Component> lore, PetStorage.PetRecord record) {
        if (lore == null || record == null) {
            return;
        }
        PetType type = PetRegistry.getOrDefault(record.petTypeId());
        Rarity baseRarity = Optional.ofNullable(Rarity.fromName(record.rarity())).orElse(type.lowestRarity());
        int level = PetLeveling.getLevelForXp(type, baseRarity, record.xp());
        if (PetLeveling.isMaxLevel(type, baseRarity, record.xp())) {
            lore.add(MenuIcons.bold("MAX LEVEL", ChatFormatting.AQUA));
            lore.add(MenuIcons.plain(SkyblockIcons.SMALL_TRIANGLE + " "
                    + String.format(Locale.ROOT, "%,.0f XP", record.xp()), ChatFormatting.DARK_GRAY));
        } else {
            double into = PetLeveling.getXpIntoCurrentLevel(type, baseRarity, record.xp());
            double req = PetLeveling.getXpRequiredForNextLevel(type, baseRarity, record.xp());
            double pct = PetLeveling.getProgressPercent(type, baseRarity, record.xp());
            lore.add(MenuIcons.line(
                    MenuIcons.text("Progress to Level " + (level + 1) + ": ", ChatFormatting.GRAY),
                    MenuIcons.text(String.format(Locale.ROOT, "%.1f%%", pct), ChatFormatting.YELLOW)
            ));
            lore.add(MenuIcons.skyblockBar(pct, 20, ChatFormatting.GREEN, ChatFormatting.WHITE,
                    MenuIcons.line(
                            MenuIcons.text(MenuIcons.formatCompactNumber(into), ChatFormatting.YELLOW),
                            MenuIcons.text("/", ChatFormatting.GOLD),
                            MenuIcons.text(MenuIcons.formatCompactNumber(req), ChatFormatting.YELLOW)
                    )));
        }
    }

    private static ChatFormatting statStatValueColor(Stat stat) {
        return switch (stat) {
            case HEALTH, STRENGTH, DAMAGE, HEAT_RESISTANCE -> ChatFormatting.RED;
            case DEFENSE, HEALTH_REGEN, MENDING -> ChatFormatting.GREEN;
            case CRIT_CHANCE, CRIT_DAMAGE -> ChatFormatting.BLUE;
            case BONUS_ATTACK_SPEED -> ChatFormatting.YELLOW;
            case INTELLIGENCE, COLD_RESISTANCE, MAGIC_FIND -> ChatFormatting.AQUA;
            case SPEED, TRUE_DEFENSE -> ChatFormatting.WHITE;
            case MINING_SPEED, MINING_FORTUNE -> ChatFormatting.GOLD;
            case PRISTINE -> ChatFormatting.DARK_PURPLE;
            case PET_GROWTH -> ChatFormatting.LIGHT_PURPLE;
            case SEA_CREATURE_CHANCE -> ChatFormatting.DARK_AQUA;
            default -> stat.getColor();
        };
    }
}
