package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.MenuIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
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
            Stat.HEALTH,
            Stat.DEFENSE,
            Stat.TRUE_DEFENSE,
            Stat.STRENGTH,
            Stat.CRIT_CHANCE,
            Stat.CRIT_DAMAGE,
            Stat.BONUS_ATTACK_SPEED,
            Stat.FEROCITY,
            Stat.INTELLIGENCE,
            Stat.SPEED,
            Stat.ABILITY_DAMAGE,
            Stat.HEALTH_REGEN,
            Stat.VITALITY,
            Stat.MENDING,
            Stat.MAGIC_FIND,
            Stat.COMBAT_WISDOM
    };

    private ItemLoreBuilder() {
    }

    public static Component buildDisplayName(ItemDef def) {
        SkyblockItem item = def.item();
        Rarity effective = def.effectiveRarity();
        Reforge reforge = def.getReforge();
        String baseName = item.getDisplayName();
        String fragPrefix = SkyblockIcons.FRAGMENTED + " ";
        String nameText;
        if (reforge != null && baseName.startsWith(fragPrefix)) {
            nameText = fragPrefix + reforge.getDisplayName() + " " + baseName.substring(fragPrefix.length());
        } else {
            nameText = (reforge != null ? reforge.getDisplayName() + " " : "") + baseName;
        }
        return plain(nameText, effective.getColor());
    }

    public static void apply(ItemStack stack, ItemDef def) {
        SkyblockItem item = def.item();
        Rarity effective = def.effectiveRarity();

        // Display name (non-italic, rarity colored, reforge placed after fragged icon if present)
        stack.set(DataComponents.CUSTOM_NAME, buildDisplayName(def));

        // Lore
        List<Component> lines = buildLoreLines(def);
        stack.set(DataComponents.LORE, new ItemLore(lines));

        // Resource pack item model & rarity tooltip border
        Identifier itemModel = item.getItemModelId();
        if (itemModel != null) {
            stack.set(DataComponents.ITEM_MODEL, itemModel);
        }
        stack.set(DataComponents.TOOLTIP_STYLE, effective.getTooltipStyleId());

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

        StatBlock reforgeStats = def.computeReforgeStats();
        StatBlock upgradeStats = def.computeUpgradeStats();
        StatBlock gemstoneStats = def.computeGemstoneStats();
        StatBlock total = def.computeTotalStats();

        boolean addedAnyStat = false;
        for (Stat stat : LORE_STAT_ORDER) {
            double totalVal = total.get(stat);
            if (Math.abs(totalVal) < 1e-6) {
                continue;
            }
            addedAnyStat = true;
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
                line.append(plain(" (+" + formatStatNumber(refVal) + suffix + ")", ChatFormatting.BLUE));
            }
            if (Math.abs(gemVal) > 1e-6) {
                line.append(plain(" (+" + formatStatNumber(gemVal) + suffix + ")", ChatFormatting.LIGHT_PURPLE));
            }
            lines.add(line);
        }

        List<GemstoneSlot> slots = def.resolvedGemstoneSlots();
        if (!slots.isEmpty()) {
            MutableComponent gemLine = plain("Gemstones: ", ChatFormatting.GRAY);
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

        List<Component> statExtras = item.getStatBlockExtraLines(data);
        if (!statExtras.isEmpty()) {
            lines.addAll(statExtras);
            addedAnyStat = true;
        }

        if (addedAnyStat) {
            appendBlankLine(lines);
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
            appendBlankLine(lines);
        }

        // Extra lore
        List<Component> extra = item.getExtraLore(data);
        if (!extra.isEmpty()) {
            lines.addAll(extra);
            appendBlankLine(lines);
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
            appendBlankLine(lines);
        }

        // Abilities
        if (item instanceof AbilityItem abilityItem && abilityItem.renderAbilitiesInLore()) {
            List<AbilityItem.AbilityDefinition> abilities = abilityItem.getAbilities(data);
            for (AbilityItem.AbilityDefinition ability : abilities) {
                lines.add(plain("Ability: " + ability.name() + " ", ChatFormatting.GOLD)
                        .append(Component.literal(ability.trigger().getLabel())
                                .setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true))));
                lines.addAll(ability.descriptionLines());
                if (ability.soulflowCost() > 0) {
                    lines.add(plain("Soulflow Cost: ", ChatFormatting.DARK_GRAY)
                            .append(plain(Integer.toString(ability.soulflowCost()), ChatFormatting.DARK_AQUA)));
                }
                double effectiveMana = ability.manaCost() * def.getManaCostMultiplier();
                if (effectiveMana > 0.0) {
                    lines.add(plain("Mana Cost: ", ChatFormatting.DARK_GRAY)
                            .append(plain(formatStatNumber(effectiveMana) + SkyblockIcons.INTELLIGENCE, ChatFormatting.AQUA)));
                }
                if (ability.vitalityCost() > 0) {
                    lines.add(plain("Vitality Cost: ", ChatFormatting.DARK_GRAY)
                            .append(plain(ability.vitalityCost() + SkyblockIcons.VITALITY, ChatFormatting.DARK_RED)));
                }
                if (ability.cooldownTicks() > 0) {
                    lines.add(plain("Cooldown: ", ChatFormatting.DARK_GRAY)
                            .append(plain(formatCooldown(ability.cooldownTicks()), ChatFormatting.GREEN)));
                }
                appendBlankLine(lines);
            }
        }

        // Reforge bonus blurb
        Reforge reforge = def.getReforge();
        if (reforge != null && !reforge.getBonusLoreLines().isEmpty()) {
            lines.add(plain(reforge.getDisplayName() + " Bonus", ChatFormatting.BLUE));
            lines.addAll(reforge.getBonusLoreLines());
            appendBlankLine(lines);
        }

        // Reforgeable notice & requirements directly above rarity footer
        if (item.isReforgeable() && reforge == null) {
            lines.add(plain("This item can be reforged!", ChatFormatting.DARK_GRAY));
        }
        List<Component> requirements = item.getRequirementLore(data);
        if (!requirements.isEmpty()) {
            lines.addAll(requirements);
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

    private static void appendBlankLine(List<Component> lines) {
        if (!lines.isEmpty() && !lines.getLast().getString().isEmpty()) {
            lines.add(Component.empty());
        }
    }

    private static ChatFormatting statColorForLore(Stat stat) {
        return stat.getColor();
    }

    private static MutableComponent plain(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }

    private static String formatCooldown(int ticks) {
        if (ticks % 20 == 0) {
            return (ticks / 20) + "s";
        }
        return String.format(Locale.ROOT, "%.1fs", ticks / 20.0);
    }

    private static String formatStatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-6) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
