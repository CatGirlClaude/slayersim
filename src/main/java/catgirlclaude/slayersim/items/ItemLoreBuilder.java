package catgirlclaude.slayersim.items;

import catgirlclaude.slayersim.data.EquipmentStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.pets.PetStatCalculator;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
            Stat.COMBAT_WISDOM,
            Stat.SWING_RANGE,
            Stat.PET_GROWTH,
            Stat.HEAT_RESISTANCE,
            Stat.COLD_RESISTANCE,
            Stat.RESPIRATION,
            Stat.PRESSURE_RESISTANCE,
            Stat.FEAR,
            Stat.TRACKING,
            Stat.FARMING_FORTUNE,
            Stat.MINING_SPEED,
            Stat.MINING_FORTUNE,
            Stat.PRISTINE,
            Stat.FORAGING_FORTUNE,
            Stat.SEA_CREATURE_CHANCE,
            Stat.TREASURE_CHANCE,
            Stat.HUNTING_FORTUNE,
            Stat.CHARM_CHANCE,
            Stat.BREAKING_POWER,
            Stat.MINING_SPREAD,
            Stat.GEMSTONE_SPREAD,
            Stat.ORE_FORTUNE,
            Stat.BLOCK_FORTUNE,
            Stat.DWARVEN_METAL_FORTUNE,
            Stat.GEMSTONE_FORTUNE,
            Stat.BONUS_PEST_CHANCE,
            Stat.OVERBLOOM,
            Stat.WHEAT_FORTUNE,
            Stat.CARROT_FORTUNE,
            Stat.POTATO_FORTUNE,
            Stat.PUMPKIN_FORTUNE,
            Stat.SUGAR_CANE_FORTUNE,
            Stat.MELON_SLICE_FORTUNE,
            Stat.CACTUS_FORTUNE,
            Stat.COCOA_BEANS_FORTUNE,
            Stat.MUSHROOM_FORTUNE,
            Stat.NETHER_WART_FORTUNE,
            Stat.SUNFLOWER_FORTUNE,
            Stat.MOONFLOWER_FORTUNE,
            Stat.WILD_ROSE_FORTUNE,
            Stat.SWEEP,
            Stat.FIG_FORTUNE,
            Stat.MANGROVE_FORTUNE,
            Stat.HELIX_FORTUNE,
            Stat.TIMBER,
            Stat.FISHING_SPEED,
            Stat.DOUBLE_HOOK_CHANCE,
            Stat.TROPHY_CHANCE,
            Stat.PULL,
            Stat.FARMING_WISDOM,
            Stat.FISHING_WISDOM,
            Stat.MINING_WISDOM,
            Stat.FORAGING_WISDOM,
            Stat.ENCHANTING_WISDOM,
            Stat.ALCHEMY_WISDOM,
            Stat.CARPENTRY_WISDOM,
            Stat.RUNECRAFTING_WISDOM,
            Stat.TAMING_WISDOM,
            Stat.SOCIAL_WISDOM,
            Stat.HUNTING_WISDOM
    };

    private static final List<Stat> LORE_STAT_ORDER_LIST = List.of(LORE_STAT_ORDER);
    private static final Map<UUID, Long> LAST_SYNCED_REQ_VERSION = new ConcurrentHashMap<>();

    public static List<Stat> getLoreStatOrder() {
        return LORE_STAT_ORDER_LIST;
    }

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
        apply(stack, def, null);
    }

    public static void apply(ItemStack stack, ItemDef def, SkyblockProfile profile) {
        SkyblockItem item = def.item();
        Rarity effective = def.effectiveRarity();

        // Display name (non-italic, rarity colored, reforge placed after fragged icon if present)
        stack.set(DataComponents.CUSTOM_NAME, buildDisplayName(def));

        // Lore
        List<Component> lines = buildLoreLines(def, profile);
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
        syncItemUseComponents(stack, def);
    }

    public static List<Component> buildLoreLines(ItemDef def) {
        return buildLoreLines(def, null);
    }

    public static List<Component> buildLoreLines(ItemDef def, SkyblockProfile profile) {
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
            String sign = totalVal >= 0.0 ? "+" : "";
            MutableComponent line = plain(stat.getDisplayName() + ": ", ChatFormatting.GRAY)
                    .append(plain(sign + formatStatNumber(totalVal) + suffix, statColorForLore(stat)));
            if (Math.abs(hpbAow) > 1e-6) {
                line.append(plain(" (+" + formatStatNumber(hpbAow) + suffix + ")", ChatFormatting.YELLOW));
            }
            if (Math.abs(refVal) > 1e-6) {
                String refSign = refVal >= 0.0 ? "+" : "";
                line.append(plain(" (" + refSign + formatStatNumber(refVal) + suffix + ")", ChatFormatting.BLUE));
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
                ChatFormatting innerColor = slot.isPopulated() ? slot.appliedType().getColor() : ChatFormatting.GRAY;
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
        List<Component> extra = item.getExtraLore(data, profile);
        if (!extra.isEmpty()) {
            lines.addAll(extra);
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
                int effectiveMana = (int) Math.floor(Math.max(0.0, ability.manaCost() * def.getManaCostMultiplier()));
                if (effectiveMana > 0) {
                    lines.add(plain("Mana Cost: ", ChatFormatting.DARK_GRAY)
                            .append(plain(effectiveMana + SkyblockIcons.INTELLIGENCE, ChatFormatting.AQUA)));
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
            lines.add(plain(reforge.getBonusTitle(), ChatFormatting.BLUE));
            lines.addAll(reforge.getBonusLoreLines());
            appendBlankLine(lines);
        }

        // Reforgeable notice & requirements directly above rarity footer
        if (item.isReforgeable() && reforge == null) {
            lines.add(plain("This item can be reforged!", ChatFormatting.DARK_GRAY));
        }
        List<Component> requirements = resolveVisibleRequirementLore(item, data, profile);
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

    /**
     * Ensures SkyBlock stacks carry the expected equippable/consumable/food components
     * (equippable on custom block/skull helmets; stripped on non-armor/non-usable items).
     */
    public static boolean syncItemUseComponents(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        ItemDef def = ItemRegistry.resolve(stack);
        return def != null && syncItemUseComponents(stack, def);
    }

    public static boolean syncItemUseComponents(ItemStack stack, ItemDef def) {
        if (stack == null || stack.isEmpty() || def == null || def.item() == null) {
            return false;
        }
        boolean changed = false;
        Equippable existing = stack.get(DataComponents.EQUIPPABLE);
        if (SkyblockItemUseGuard.requiresCustomHelmetEquippable(def, existing)) {
            stack.set(DataComponents.EQUIPPABLE, SkyblockItemUseGuard.customHelmetEquippable());
            changed = true;
        } else if (!SkyblockItemUseGuard.allowsVanillaEquippable(def) && existing != null) {
            stack.remove(DataComponents.EQUIPPABLE);
            changed = true;
        }
        if (SkyblockItemUseGuard.blocksVanillaUse(def)) {
            if (stack.has(DataComponents.CONSUMABLE)) {
                stack.remove(DataComponents.CONSUMABLE);
                changed = true;
            }
            if (stack.has(DataComponents.FOOD)) {
                stack.remove(DataComponents.FOOD);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Updates {@code stack}'s lore in place against {@code profile} if it has structured requirements
     * and its displayed requirement lines changed. Returns early in O(1) when the item has no requirements
     * or when the lore is already up to date.
     */
    public static boolean syncRequirementLore(ItemStack stack, SkyblockProfile profile) {
        if (stack == null || stack.isEmpty() || profile == null) {
            return false;
        }
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            return false;
        }
        ItemLore existing = stack.get(DataComponents.LORE);
        List<Component> nextLines = computeUpdatedRequirementLore(def, existing != null ? existing.lines() : null, profile);
        if (nextLines == null) {
            return false;
        }
        stack.set(DataComponents.LORE, new ItemLore(nextLines));
        return true;
    }

    /**
     * Pure lore-diff helper: returns the rebuilt lore lines when {@code def} has structured
     * requirements and the displayed lines differ from {@code existingLines}, or {@code null}
     * when no update is needed.
     */
    public static List<Component> computeUpdatedRequirementLore(
            ItemDef def,
            List<Component> existingLines,
            SkyblockProfile profile
    ) {
        if (def == null || profile == null
                || (def.getRequirements().isEmpty() && !def.item().hasProfileDependentLore())) {
            return null;
        }
        List<Component> expected = buildLoreLines(def, profile);
        if (existingLines != null && expected.equals(existingLines)) {
            return null;
        }
        return expected;
    }

    public static int syncPlayerItems(ServerPlayer player, SkyblockProfile profile) {
        if (player == null || profile == null) {
            return 0;
        }
        int updated = 0;
        Inventory inv = player.getInventory();
        boolean invChanged = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack item = inv.getItem(i);
            boolean changed = syncItemUseComponents(item) | syncRequirementLore(item, profile);
            if (changed) {
                updated++;
                invChanged = true;
            }
        }
        if (invChanged) {
            inv.setChanged();
        }

        EquipmentStorage eqStorage = profile.getEquipmentStorage();
        boolean storageChanged = false;
        for (EquipmentStorage.EquipmentSlotType slotType : EquipmentStorage.EquipmentSlotType.values()) {
            ItemStack item = eqStorage.getEquipment(slotType);
            if (syncItemUseComponents(item) | syncRequirementLore(item, profile)) {
                updated++;
                storageChanged = true;
            }
        }
        for (int slot = 0; slot < EquipmentStorage.WARDROBE_SLOTS; slot++) {
            for (int piece = 0; piece < EquipmentStorage.ARMOR_PIECES; piece++) {
                ItemStack item = eqStorage.getWardrobePiece(slot, piece);
                if (syncItemUseComponents(item) | syncRequirementLore(item, profile)) {
                    updated++;
                    storageChanged = true;
                }
            }
        }
        if (storageChanged) {
            profile.markDirty();
        }
        return updated;
    }

    public static void forceSyncPlayer(ServerPlayer player, SkyblockProfile profile) {
        if (player == null || profile == null) {
            return;
        }
        syncPlayerItems(player, profile);
        LAST_SYNCED_REQ_VERSION.put(player.getUUID(), computeLoreSyncFingerprint(profile));
    }

    public static void syncIfProgressionChanged(ServerPlayer player, SkyblockProfile profile) {
        if (player == null || profile == null) {
            return;
        }
        long currentVersion = computeLoreSyncFingerprint(profile);
        Long lastSynced = LAST_SYNCED_REQ_VERSION.get(player.getUUID());
        if (lastSynced != null && lastSynced == currentVersion) {
            return;
        }
        syncPlayerItems(player, profile);
        LAST_SYNCED_REQ_VERSION.put(player.getUUID(), currentVersion);
    }

    private static long computeLoreSyncFingerprint(SkyblockProfile profile) {
        long parrotBits = Double.doubleToLongBits(PetStatCalculator.getGodPotionParrotMultiplier(profile));
        return profile.getRequirementVersion() * 31L + parrotBits;
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) {
            LAST_SYNCED_REQ_VERSION.remove(playerId);
        }
    }

    public static void clearAll() {
        LAST_SYNCED_REQ_VERSION.clear();
    }

    private static List<Component> resolveVisibleRequirementLore(
            SkyblockItem item,
            ItemData data,
            SkyblockProfile profile
    ) {
        List<Component> rawLines = item.getRequirementLore(data);
        if (profile == null || rawLines.isEmpty() || item.getRequirements(data).isEmpty()) {
            return rawLines;
        }
        List<Component> visible = new ArrayList<>(rawLines.size());
        for (Component line : rawLines) {
            ItemRequirement parsed = ItemRequirement.parseLoreLine(line.getString());
            if (parsed == null || !parsed.isMet(profile)) {
                visible.add(line);
            }
        }
        return visible;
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
