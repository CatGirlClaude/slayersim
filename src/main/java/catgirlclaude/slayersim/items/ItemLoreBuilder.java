package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Unidirectional Hypixel SkyBlock item name, lore, and visual component builder.
 */
public final class ItemLoreBuilder {

    private static final Stat[] LORE_STAT_ORDER = {
            Stat.DAMAGE,
            Stat.STRENGTH,
            Stat.CRIT_CHANCE,
            Stat.CRIT_DAMAGE,
            Stat.BONUS_ATTACK_SPEED,
            Stat.FEROCITY,
            Stat.HEALTH,
            Stat.DEFENSE,
            Stat.TRUE_DEFENSE,
            Stat.SPEED,
            Stat.INTELLIGENCE,
            Stat.ABILITY_DAMAGE,
            Stat.HEALTH_REGEN,
            Stat.VITALITY,
            Stat.MAGIC_FIND,
            Stat.COMBAT_WISDOM
    };

    private ItemLoreBuilder() {
    }

    public static void apply(ItemStack stack, ItemDef def) {
        SkyblockItem item = def.item();
        ItemData data = def.data();
        Rarity effective = def.effectiveRarity();

        // Display name (non-italic, rarity colored, reforge prefixed)
        Reforge reforge = def.getReforge();
        String nameText = (reforge != null ? reforge.getDisplayName() + " " : "") + item.getDisplayName();
        stack.set(DataComponents.CUSTOM_NAME, plain(nameText, effective.getColor()));

        // Lore
        List<Component> lines = buildLoreLines(def);
        stack.set(DataComponents.LORE, new ItemLore(lines));

        // Visual & vanilla tooltip hygiene
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        TooltipDisplay tooltipDisplay = TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.UNBREAKABLE, true);
        stack.set(DataComponents.TOOLTIP_DISPLAY, tooltipDisplay);

        if (item.hasGlint()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        if (item.getVanillaItem() == Items.PLAYER_HEAD) {
            String skullHash = item.getSkullTextureHash();
            if (skullHash != null && !skullHash.isBlank()) {
                stack.set(DataComponents.PROFILE, MenuIcons.buildTexturedProfile(skullHash));
            }
        }
        Integer leatherColor = item.getLeatherColor();
        if (leatherColor != null) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(leatherColor));
        }
    }

    public static List<Component> buildLoreLines(ItemDef def) {
        List<Component> lines = new ArrayList<>();
        SkyblockItem item = def.item();
        ItemData data = def.data();

        StatBlock base = def.computeBaseStats();
        StatBlock reforgeStats = def.computeReforgeStats();
        StatBlock enchantStats = def.computeEnchantStats();
        StatBlock upgradeStats = def.computeUpgradeStats();
        StatBlock gemstoneStats = def.computeGemstoneStats();
        StatBlock extraStats = def.computeExtraStats();
        StatBlock total = def.computeTotalStats();

        boolean addedAnyStat = false;
        for (Stat stat : LORE_STAT_ORDER) {
            double totalVal = total.get(stat);
            if (Math.abs(totalVal) < 1e-6) {
                continue;
            }
            addedAnyStat = true;
            double upgVal = upgradeStats.get(stat) + enchantStats.get(stat) + extraStats.get(stat) + base.get(stat) * 0.0;
            // Specifically isolate HPB/FPB + AoW vs base for clean tags
            double hpbAow = upgradeStats.get(stat);
            double refVal = reforgeStats.get(stat);
            double gemVal = gemstoneStats.get(stat);

            String suffix = stat.isPercentage() ? "%" : "";
            MutableComponent line = plain(stat.getDisplayName() + ": ", ChatFormatting.GRAY)
                    .append(plain("+" + formatStatNumber(totalVal) + suffix, statColorForLore(stat)));
            if (Math.abs(hpbAow) > 1e-6) {
                line.append(plain(" (+" + formatStatNumber(hpbAow) + suffix + ")", ChatFormatting.YELLOW));
            }
            if (Math.abs(refVal) > 1e-6) {
                line.append(plain(" (" + def.getReforge().getDisplayName() + " +" + formatStatNumber(refVal) + suffix + ")", ChatFormatting.BLUE));
            }
            if (Math.abs(gemVal) > 1e-6) {
                line.append(plain(" (+" + formatStatNumber(gemVal) + suffix + ")", ChatFormatting.LIGHT_PURPLE));
            }
            lines.add(line);
        }

        List<GemstoneSlot> slots = def.resolvedGemstoneSlots();
        if (!slots.isEmpty()) {
            MutableComponent gemLine = plain(" ", ChatFormatting.DARK_GRAY);
            for (int i = 0; i < slots.size(); i++) {
                GemstoneSlot slot = slots.get(i);
                if (i > 0) {
                    gemLine.append(plain(" ", ChatFormatting.DARK_GRAY));
                }
                ChatFormatting bracketColor = slot.isPopulated() ? slot.quality().getColor() : ChatFormatting.DARK_GRAY;
                ChatFormatting innerColor = slot.isPopulated() ? slot.appliedType().getColor() : ChatFormatting.DARK_GRAY;
                gemLine.append(plain("[", bracketColor))
                        .append(plain(slot.slotType().getSymbol(), innerColor))
                        .append(plain("]", bracketColor));
            }
            lines.add(gemLine);
            addedAnyStat = true;
        }

        if (addedAnyStat) {
            lines.add(Component.empty());
        }

        // Enchantments
        if (!data.enchants().isEmpty()) {
            List<Map.Entry<Enchant, Integer>> sorted = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : data.enchants().entrySet()) {
                Enchant enchant = Enchant.fromId(entry.getKey());
                if (enchant != null && entry.getValue() > 0) {
                    sorted.add(Map.entry(enchant, entry.getValue()));
                }
            }
            sorted.sort(Comparator.<Map.Entry<Enchant, Integer>, Boolean>comparing(e -> !e.getKey().isUltimate())
                    .thenComparing(e -> e.getKey().getDisplayName()));

            MutableComponent current = Component.empty();
            int onLine = 0;
            for (Map.Entry<Enchant, Integer> entry : sorted) {
                if (onLine > 0) {
                    current.append(plain(", ", ChatFormatting.BLUE));
                }
                Enchant ench = entry.getKey();
                String text = ench.getDisplayName() + " " + Enchant.toRoman(entry.getValue());
                if (ench.isUltimate()) {
                    current.append(Component.literal(text).setStyle(
                            Style.EMPTY.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)
                    ));
                } else {
                    current.append(plain(text, ChatFormatting.BLUE));
                }
                onLine++;
                if (onLine == 3) {
                    lines.add(current);
                    current = Component.empty();
                    onLine = 0;
                }
            }
            if (onLine > 0) {
                lines.add(current);
            }
            lines.add(Component.empty());
        }

        // Extra lore
        List<Component> extra = item.getExtraLore(data);
        if (!extra.isEmpty()) {
            lines.addAll(extra);
            lines.add(Component.empty());
        }

        // Dungeon Mob Armor metadata (Quality & Floor of Origin)
        if (data.dungeonStatBoost() > 0 || data.dungeonFloor() != null) {
            if (data.dungeonStatBoost() > 0) {
                lines.add(plain("Item Quality: ", ChatFormatting.GRAY)
                        .append(plain(data.dungeonStatBoost() + "%", data.dungeonStatBoost() >= 50 ? ChatFormatting.GOLD : ChatFormatting.GREEN))
                        .append(plain("/50%", ChatFormatting.DARK_GRAY)));
            }
            if (data.dungeonFloor() != null) {
                lines.add(plain("Floor of Origin: ", ChatFormatting.GRAY)
                        .append(plain(data.dungeonFloor().getDisplayName(), data.dungeonFloor().isMasterMode() ? ChatFormatting.RED : ChatFormatting.AQUA)));
            }
            lines.add(Component.empty());
        }

        // Abilities
        if (item instanceof AbilityItem abilityItem) {
            List<AbilityItem.AbilityDefinition> abilities = abilityItem.getAbilities(data);
            for (AbilityItem.AbilityDefinition ability : abilities) {
                lines.add(plain("Ability: " + ability.name() + "  ", ChatFormatting.GOLD)
                        .append(Component.literal(ability.trigger().getLabel())
                                .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true))));
                for (String desc : ability.descriptionLines()) {
                    lines.add(plain(desc, ChatFormatting.GRAY));
                }
                double effectiveMana = ability.manaCost() * def.getManaCostMultiplier();
                if (effectiveMana > 0.0) {
                    lines.add(plain("Mana Cost: ", ChatFormatting.DARK_GRAY)
                            .append(plain(formatStatNumber(effectiveMana), ChatFormatting.DARK_AQUA)));
                }
                if (ability.soulflowCost() > 0) {
                    lines.add(plain("Soulflow Cost: ", ChatFormatting.DARK_GRAY)
                            .append(plain(Integer.toString(ability.soulflowCost()), ChatFormatting.DARK_AQUA)));
                }
                if (ability.cooldownTicks() > 0) {
                    lines.add(plain("Cooldown: ", ChatFormatting.DARK_GRAY)
                            .append(plain(String.format(Locale.ROOT, "%.1fs", ability.cooldownTicks() / 20.0), ChatFormatting.GREEN)));
                }
                lines.add(Component.empty());
            }
        }

        // Reforge bonus blurb
        Reforge reforge = def.getReforge();
        if (reforge != null && reforge.getBonusDescription() != null) {
            lines.add(plain(reforge.getDisplayName() + " Bonus", ChatFormatting.BLUE));
            lines.add(plain(reforge.getBonusDescription(), ChatFormatting.GRAY));
            lines.add(Component.empty());
        }

        // Rarity footer
        Rarity effective = def.effectiveRarity();
        String subtitle = item.getCategorySubtitle();
        String footerText = (subtitle == null || subtitle.isBlank())
                ? effective.getDisplayName()
                : effective.getDisplayName() + " " + subtitle;
        Style boldRarity = Style.EMPTY.withItalic(false).withColor(effective.getColor()).withBold(true).withObfuscated(false);
        if (data.recombobulated()) {
            Style obf = boldRarity.withObfuscated(true);
            lines.add(Component.empty().setStyle(boldRarity)
                    .append(Component.literal("a").setStyle(obf))
                    .append(Component.literal(" " + footerText + " ").setStyle(boldRarity))
                    .append(Component.literal("a").setStyle(obf)));
        } else {
            lines.add(Component.literal(footerText).setStyle(boldRarity));
        }

        return lines;
    }

    private static ChatFormatting statColorForLore(Stat stat) {
        return switch (stat) {
            case DAMAGE, STRENGTH, CRIT_CHANCE, CRIT_DAMAGE, ABILITY_DAMAGE, FEROCITY -> ChatFormatting.RED;
            case HEALTH, DEFENSE, TRUE_DEFENSE, SPEED, HEALTH_REGEN, VITALITY, MAGIC_FIND -> ChatFormatting.GREEN;
            case INTELLIGENCE, COMBAT_WISDOM -> ChatFormatting.AQUA;
            case BONUS_ATTACK_SPEED -> ChatFormatting.YELLOW;
            default -> ChatFormatting.WHITE;
        };
    }

    private static MutableComponent plain(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }

    private static String formatStatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-6) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
