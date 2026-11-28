package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemCategory;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules.HexAction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The Hex ({@code /hex}) upgrade GUI (6x9) with authentic Hexatorum upgrade layout
 * and Reforges / Enchantments / Gemstones sub-menus.
 */
public final class HexGui {

    private static final int[] GRID_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private HexGui() {
    }

    public static void openHeld(ServerPlayer player) {
        open(player, player.getInventory().getSelectedSlot());
    }

    public static void open(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean freeHex = profile.isFreeHexMode();
        ItemStack targetStack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(targetStack);

        ServerGui gui = new ServerGui(6, Component.literal("The Hex"));
        attachInventorySelector(gui, targetInvSlot, HexGui::open);

        gui.setSlot(4, MenuIcons.button(
                freeHex ? Items.NETHER_STAR : Items.COAL,
                MenuIcons.text("Free-Hex Mode", ChatFormatting.LIGHT_PURPLE),
                List.of(
                        MenuIcons.plain("Bypass coin & material costs for", ChatFormatting.GRAY),
                        MenuIcons.plain("all Hex upgrades in the sandbox.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Status",
                                freeHex ? SkyblockIcons.CHECK + " Enabled" : SkyblockIcons.CROSS + " Disabled",
                                freeHex ? ChatFormatting.GREEN : ChatFormatting.RED),
                        MenuIcons.kv("Purse", String.format(Locale.ROOT, "%,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle! (/hex free)", ChatFormatting.YELLOW)
                ),
                freeHex
        ), (p, slot, action) -> {
            profile.setFreeHexMode(!freeHex);
            open(p, targetInvSlot);
        });

        if (def == null) {
            gui.setSlot(22, MenuIcons.button(
                    Items.PURPLE_STAINED_GLASS_PANE,
                    "Place Item Here",
                    ChatFormatting.LIGHT_PURPLE,
                    List.of(
                            MenuIcons.plain("Click an item in your inventory", ChatFormatting.GRAY),
                            MenuIcons.plain("to place it into The Hex!", ChatFormatting.GRAY)
                    )
            ));
        } else {
            gui.setSlot(22, targetStack.copy());
            ItemData data = def.data();

            // Slot 11: Reforges
            Reforge currentReforge = def.getReforge();
            gui.setSlot(11, MenuIcons.button(
                    Items.ANVIL,
                    "Reforges",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Apply or swap item Reforges using", ChatFormatting.GRAY),
                            MenuIcons.plain("the power of The Hex.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Current Reforge", currentReforge == null ? "None" : currentReforge.getDisplayName(), ChatFormatting.AQUA),
                            costLine(profile, HexAction.REFORGE),
                            Component.empty(),
                            MenuIcons.plain("Click to browse reforges!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openReforges(p, targetInvSlot));

            // Slot 13: Enchantments
            gui.setSlot(13, MenuIcons.button(
                    Items.ENCHANTING_TABLE,
                    "Enchantments",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Apply or upgrade standard and", ChatFormatting.GRAY),
                            MenuIcons.plain("Ultimate Enchantments.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Applied Enchants", Integer.toString(data.enchants().size()), ChatFormatting.AQUA),
                            costLine(profile, HexAction.ENCHANT),
                            Component.empty(),
                            MenuIcons.plain("Click to manage enchantments!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openEnchantments(p, targetInvSlot));

            // Slot 15: Books (Hot & Fuming Potato Books)
            int books = data.potatoBooks();
            gui.setSlot(15, MenuIcons.button(
                    Items.BOOK,
                    MenuIcons.line(
                            MenuIcons.text("Books ", ChatFormatting.GREEN),
                            MenuIcons.text("(" + books + "/" + Upgrade.MAX_TOTAL_POTATO_BOOKS + " Potato Books)", ChatFormatting.DARK_GRAY)
                    ),
                    List.of(
                            MenuIcons.plain("Apply Hot Potato Books (up to 10)", ChatFormatting.GRAY),
                            MenuIcons.plain("and Fuming Potato Books (+5).", ChatFormatting.GRAY),
                            Component.empty(),
                            costLine(profile, HexAction.POTATO_BOOK),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: +1 Book", ChatFormatting.YELLOW),
                            MenuIcons.plain(freeHex ? "Shift-Left: Max 15/15 | Right: -1" : "Enable Free-Hex (/hex free) to max", ChatFormatting.GOLD)
                    ),
                    books >= Upgrade.MAX_TOTAL_POTATO_BOOKS
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.SHIFT_LEFT) {
                    if (!profile.isFreeHexMode()) {
                        p.sendSystemMessage(MenuIcons.plain("Enable Free-Hex (/hex free) to max Potato Books in one click.", ChatFormatting.RED));
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS).build());
                } else if (action == ServerGui.ClickAction.RIGHT) {
                    if (!profile.isFreeHexMode() || books <= 0) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().potatoBooks(books - 1).build());
                } else {
                    if (books >= Upgrade.MAX_TOTAL_POTATO_BOOKS) {
                        p.sendSystemMessage(MenuIcons.plain("Already at 15/15 Potato Books.", ChatFormatting.YELLOW));
                        return;
                    }
                    if (!chargeOrWarn(p, profile, HexAction.POTATO_BOOK)) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().potatoBooks(books + 1).build());
                }
                open(p, targetInvSlot);
            });

            // Slot 29: Modifiers (Recombobulator 3000)
            boolean recomb = data.recombobulated();
            gui.setSlot(29, MenuIcons.texturedHead(
                    MenuIcons.TEX_RECOMBOBULATOR,
                    MenuIcons.line(
                            MenuIcons.text("Modifiers ", ChatFormatting.GOLD),
                            MenuIcons.text("(Recombobulator 3000)", ChatFormatting.DARK_GRAY)
                    ),
                    List.of(
                            MenuIcons.plain("Upgrades the item's rarity by +1 tier.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Status",
                                    recomb ? SkyblockIcons.CHECK + " Recombobulated" : "Not Applied",
                                    recomb ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY),
                            costLine(profile, HexAction.RECOMBOBULATE),
                            Component.empty(),
                            MenuIcons.plain(recomb ? (freeHex ? "Click to remove!" : "Already applied!") : "Click to apply!", ChatFormatting.YELLOW)
                    ),
                    recomb
            ), (p, s, a) -> {
                if (recomb) {
                    if (!profile.isFreeHexMode()) {
                        p.sendSystemMessage(MenuIcons.plain("Item is already recombobulated.", ChatFormatting.YELLOW));
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().recombobulated(false).build());
                } else {
                    if (!chargeOrWarn(p, profile, HexAction.RECOMBOBULATE)) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().recombobulated(true).build());
                }
                open(p, targetInvSlot);
            });

            // Slot 31: The Art of War
            boolean weapon = def.item().getCategory().isWeapon();
            boolean aow = data.artOfWar();
            gui.setSlot(31, MenuIcons.button(
                    Items.WRITABLE_BOOK,
                    MenuIcons.text("The Art of War", ChatFormatting.GOLD),
                    List.of(
                            MenuIcons.line(
                                    MenuIcons.text("Grants ", ChatFormatting.GRAY),
                                    MenuIcons.text("+5 " + Stat.STRENGTH.getIcon() + " Strength", Stat.STRENGTH.getColor()),
                                    MenuIcons.text(" on weapons.", ChatFormatting.GRAY)
                            ),
                            Component.empty(),
                            weapon ? costLine(profile, HexAction.ART_OF_WAR) : MenuIcons.plain("Weapons only!", ChatFormatting.RED),
                            Component.empty(),
                            MenuIcons.plain(!weapon ? "Not applicable" : (aow ? (freeHex ? "Click to remove!" : "Already applied!") : "Click to apply!"),
                                    ChatFormatting.YELLOW)
                    ),
                    aow
            ), (p, s, a) -> {
                if (!weapon) {
                    return;
                }
                if (aow) {
                    if (!profile.isFreeHexMode()) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().artOfWar(false).build());
                } else {
                    if (!chargeOrWarn(p, profile, HexAction.ART_OF_WAR)) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().artOfWar(true).build());
                }
                open(p, targetInvSlot);
            });

            // Slot 33: Gemstones
            int gemSlotCount = def.item().getGemstoneSlotTypes().size();
            gui.setSlot(33, MenuIcons.button(
                    Items.AMETHYST_SHARD,
                    MenuIcons.line(
                            MenuIcons.text("Gemstones ", ChatFormatting.LIGHT_PURPLE),
                            MenuIcons.text("(" + data.gemstones().size() + "/" + gemSlotCount + ")", ChatFormatting.DARK_GRAY)
                    ),
                    List.of(
                            MenuIcons.plain("Socket Rough to Perfect Gemstones", ChatFormatting.GRAY),
                            MenuIcons.plain("for additional combat stats.", ChatFormatting.GRAY),
                            Component.empty(),
                            costLine(profile, HexAction.GEMSTONE),
                            Component.empty(),
                            MenuIcons.plain(gemSlotCount > 0 ? "Click to manage gemstones!" : "Item has no gemstone slots.",
                                    gemSlotCount > 0 ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY)
                    )
            ), (p, s, a) -> {
                if (gemSlotCount > 0) {
                    openGemstones(p, targetInvSlot);
                }
            });

            // Slot 40: Quick Max Item (Free-Hex Sandbox)
            gui.setSlot(40, MenuIcons.button(
                    Items.GOLD_BLOCK,
                    MenuIcons.line(
                            MenuIcons.text("Quick Max Item ", ChatFormatting.GOLD),
                            MenuIcons.text("(Sandbox)", ChatFormatting.DARK_GRAY)
                    ),
                    List.of(
                            MenuIcons.plain("Applies Recombobulator + 15 Potato", ChatFormatting.GRAY),
                            MenuIcons.plain("Books + Art of War + Top Reforge +", ChatFormatting.GRAY),
                            MenuIcons.plain("Max Enchants + Perfect Gemstones.", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.plain(freeHex ? "Click to max out!" : "Requires Free-Hex Mode (/hex free)",
                                    freeHex ? ChatFormatting.YELLOW : ChatFormatting.RED)
                    ),
                    freeHex
            ), (p, s, a) -> {
                if (!HexUpgradeRules.canApply(profile, HexAction.MAX_OUT)) {
                    p.sendSystemMessage(MenuIcons.plain("Quick Max requires Free-Hex Mode (/hex free).", ChatFormatting.RED));
                    return;
                }
                updateTargetItem(p, targetInvSlot, HexGui::buildMaxedData);
                open(p, targetInvSlot);
            });
        }

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openReforges(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, targetInvSlot);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("The Hex — Reforges"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openReforges);
        gui.setSlot(4, stack.copy());

        List<Reforge> compatible = Arrays.stream(Reforge.values())
                .filter(r -> r.isApplicableTo(def.item().getCategory()))
                .toList();
        Reforge current = def.getReforge();

        int idx = 0;
        for (Reforge reforge : compatible) {
            if (idx >= GRID_SLOTS.length) {
                break;
            }
            boolean selected = reforge == current;
            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain("Stats at " + def.effectiveRarity().getDisplayName() + ":", ChatFormatting.GRAY));
            reforge.getStats(def.effectiveRarity()).toMap().forEach((stat, val) -> {
                if (Math.abs(val) < 1e-6) {
                    return;
                }
                lore.add(MenuIcons.statBonusLine(stat, val));
            });
            if (reforge.getBonusDescription() != null) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain(reforge.getDisplayName() + " Bonus", ChatFormatting.BLUE));
                lore.add(MenuIcons.plain(reforge.getBonusDescription(), ChatFormatting.GRAY));
            }
            lore.add(Component.empty());
            lore.add(costLine(profile, HexAction.REFORGE));
            lore.add(selected
                    ? MenuIcons.plain(SkyblockIcons.CHECK + " Currently Applied!", ChatFormatting.GREEN)
                    : MenuIcons.plain("Click to apply!", ChatFormatting.YELLOW));

            gui.setSlot(GRID_SLOTS[idx++], MenuIcons.button(
                    selected ? Items.NETHER_STAR : Items.ANVIL,
                    MenuIcons.text(reforge.getDisplayName(), selected ? ChatFormatting.GREEN : ChatFormatting.BLUE),
                    lore,
                    selected
            ), (p, s, a) -> {
                if (selected || !chargeOrWarn(p, profile, HexAction.REFORGE)) {
                    return;
                }
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().reforge(reforge).build());
                openReforges(p, targetInvSlot);
            });
        }

        addHexBackRow(gui, targetInvSlot);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openEnchantments(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, targetInvSlot);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("The Hex — Enchantments"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openEnchantments);
        gui.setSlot(4, stack.copy());

        List<Enchant> compatible = Arrays.stream(Enchant.values())
                .filter(e -> e.isApplicableTo(def.item().getCategory()))
                .toList();

        int idx = 0;
        for (Enchant enchant : compatible) {
            if (idx >= GRID_SLOTS.length) {
                break;
            }
            int currentLvl = def.data().getEnchantLevel(enchant);
            ChatFormatting titleColor = enchant.isUltimate() ? ChatFormatting.LIGHT_PURPLE
                    : (currentLvl > 0 ? ChatFormatting.GREEN : ChatFormatting.AQUA);
            String romanCur = currentLvl > 0 ? Enchant.toRoman(currentLvl) : "0";
            String romanMax = Enchant.toRoman(enchant.getMaxLevel());

            gui.setSlot(GRID_SLOTS[idx++], MenuIcons.button(
                    enchant.isUltimate() ? Items.ENCHANTED_BOOK : Items.BOOK,
                    MenuIcons.text(enchant.getDisplayName() + " (" + romanCur + "/" + romanMax + ")", titleColor),
                    List.of(
                            MenuIcons.plain(enchant.isUltimate() ? "Ultimate Enchantment (1 max)" : "Standard Enchantment", ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            costLine(profile, HexAction.ENCHANT),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: +1 Level", ChatFormatting.YELLOW),
                            MenuIcons.plain("Shift-Left: Max (" + romanMax + ")", ChatFormatting.GOLD),
                            MenuIcons.plain(profile.isFreeHexMode() ? "Right-Click: -1 Level" : "Enable Free-Hex to remove levels",
                                    profile.isFreeHexMode() ? ChatFormatting.RED : ChatFormatting.DARK_GRAY)
                    ),
                    currentLvl >= enchant.getMaxLevel()
            ), (p, s, action) -> {
                int targetLvl;
                if (action == ServerGui.ClickAction.RIGHT) {
                    if (!profile.isFreeHexMode() || currentLvl <= 0) {
                        return;
                    }
                    targetLvl = currentLvl - 1;
                } else if (action == ServerGui.ClickAction.SHIFT_LEFT) {
                    if (currentLvl >= enchant.getMaxLevel()) {
                        return;
                    }
                    if (!chargeOrWarn(p, profile, HexAction.ENCHANT)) {
                        return;
                    }
                    targetLvl = enchant.getMaxLevel();
                } else {
                    if (currentLvl >= enchant.getMaxLevel()) {
                        return;
                    }
                    if (!chargeOrWarn(p, profile, HexAction.ENCHANT)) {
                        return;
                    }
                    targetLvl = currentLvl + 1;
                }
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().enchant(enchant, targetLvl).build());
                openEnchantments(p, targetInvSlot);
            });
        }

        addHexBackRow(gui, targetInvSlot);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openGemstones(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, targetInvSlot);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("The Hex — Gemstones"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openGemstones);
        gui.setSlot(4, stack.copy());

        List<GemstoneSlot.GemstoneSlotType> slotTypes = def.item().getGemstoneSlotTypes();
        for (int i = 0; i < slotTypes.size() && i < 7; i++) {
            final int gemIdx = i;
            GemstoneSlot.GemstoneSlotType slotType = slotTypes.get(i);
            ItemData.AppliedGemstone current = def.data().gemstones().stream()
                    .filter(g -> g.slotIndex() == gemIdx)
                    .findFirst()
                    .orElse(null);

            GemstoneType activeType = current != null ? current.type() : defaultGemForSlot(slotType);
            GemstoneQuality activeQuality = current != null ? current.quality() : null;
            List<GemstoneType> accepted = Arrays.stream(GemstoneType.values())
                    .filter(slotType::accepts)
                    .toList();

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.kv("Socketed",
                    activeQuality == null ? "Empty" : activeQuality.getDisplayName() + " " + activeType.getDisplayName(),
                    activeQuality == null ? ChatFormatting.GRAY : activeQuality.getColor()));
            lore.add(costLine(profile, HexAction.GEMSTONE));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Left-Click: Upgrade Quality", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Shift-Left: Perfect Quality", ChatFormatting.GOLD));
            lore.add(MenuIcons.plain("Right-Click: Cycle Gem Type", ChatFormatting.AQUA));
            if (profile.isFreeHexMode()) {
                lore.add(MenuIcons.plain("Shift-Right: Clear Slot", ChatFormatting.RED));
            }

            gui.setSlot(19 + i, MenuIcons.button(
                    activeQuality != null ? Items.AMETHYST_CLUSTER : Items.AMETHYST_SHARD,
                    MenuIcons.text("Slot " + (i + 1) + ": " + slotType.getDisplayName(), ChatFormatting.LIGHT_PURPLE),
                    lore,
                    activeQuality == GemstoneQuality.PERFECT
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.SHIFT_RIGHT) {
                    if (!profile.isFreeHexMode()) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().gemstone(gemIdx, null, null).build());
                } else if (action == ServerGui.ClickAction.RIGHT) {
                    if (accepted.isEmpty()) {
                        return;
                    }
                    int nextTypeIdx = (accepted.indexOf(activeType) + 1) % accepted.size();
                    GemstoneType nextType = accepted.get(nextTypeIdx);
                    GemstoneQuality nextQual = activeQuality != null ? activeQuality : GemstoneQuality.ROUGH;
                    if (!chargeOrWarn(p, profile, HexAction.GEMSTONE)) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().gemstone(gemIdx, nextType, nextQual).build());
                } else if (action == ServerGui.ClickAction.SHIFT_LEFT) {
                    if (activeQuality == GemstoneQuality.PERFECT) {
                        return;
                    }
                    if (!chargeOrWarn(p, profile, HexAction.GEMSTONE)) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().gemstone(gemIdx, activeType, GemstoneQuality.PERFECT).build());
                } else {
                    GemstoneQuality[] vals = GemstoneQuality.values();
                    int nextOrdinal = activeQuality == null ? 0 : Math.min(vals.length - 1, activeQuality.ordinal() + 1);
                    GemstoneQuality nextQual = vals[nextOrdinal];
                    if (nextQual == activeQuality || !chargeOrWarn(p, profile, HexAction.GEMSTONE)) {
                        return;
                    }
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().gemstone(gemIdx, activeType, nextQual).build());
                }
                openGemstones(p, targetInvSlot);
            });
        }

        addHexBackRow(gui, targetInvSlot);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    @FunctionalInterface
    private interface HexPageOpener {
        void open(ServerPlayer player, int targetInvSlot);
    }

    @FunctionalInterface
    private interface DataUpdater {
        ItemData apply(ItemDef def);
    }

    private static void attachInventorySelector(ServerGui gui, int currentSlot, HexPageOpener opener) {
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            if (invIndex != currentSlot && ItemRegistry.resolve(clickedStack) != null) {
                opener.open(p, invIndex);
            }
        });
    }

    private static void addHexBackRow(ServerGui gui, int targetInvSlot) {
        MenuIcons.addNavigationRow(gui, 5, "The Hex", p -> open(p, targetInvSlot));
    }

    private static ItemStack safeInventoryItem(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return ItemStack.EMPTY;
        }
        return player.getInventory().getItem(slot);
    }

    private static void updateTargetItem(ServerPlayer player, int targetInvSlot, DataUpdater updater) {
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            return;
        }
        def.item().rebuildItemStack(stack, updater.apply(def));
        StatPipeline.invalidate(player.getUUID());
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.ANVIL_USE,
                SoundSource.PLAYERS,
                0.6f, 1.2f
        );
    }

    private static boolean chargeOrWarn(ServerPlayer player, SkyblockProfile profile, HexAction action) {
        if (HexUpgradeRules.tryCharge(profile, action)) {
            return true;
        }
        player.sendSystemMessage(MenuIcons.plain(
                String.format(Locale.ROOT, "Not enough coins! Need %,.0f Coins (or enable /hex free).", action.coinCost()),
                ChatFormatting.RED
        ));
        return false;
    }

    private static Component costLine(SkyblockProfile profile, HexAction action) {
        double cost = HexUpgradeRules.getCost(profile, action);
        if (cost <= 0.0) {
            return MenuIcons.kv("Cost", "FREE (Free-Hex Mode)", ChatFormatting.LIGHT_PURPLE);
        }
        return MenuIcons.kv("Cost", String.format(Locale.ROOT, "%,.0f Coins", cost), ChatFormatting.GOLD);
    }

    private static GemstoneType defaultGemForSlot(GemstoneSlot.GemstoneSlotType slotType) {
        return switch (slotType) {
            case RUBY, DEFENSIVE -> GemstoneType.RUBY;
            case AMETHYST -> GemstoneType.AMETHYST;
            case OPAL -> GemstoneType.OPAL;
            case SAPPHIRE -> GemstoneType.SAPPHIRE;
            case ONYX -> GemstoneType.ONYX;
            default -> GemstoneType.JASPER;
        };
    }

    private static ItemData buildMaxedData(ItemDef def) {
        SkyblockItem item = def.item();
        ItemCategory cat = item.getCategory();
        ItemData.Builder b = def.data().toBuilder()
                .recombobulated(true)
                .potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS);
        if (cat.isMeleeWeapon()) {
            b.reforge(Reforge.FABLED)
                    .artOfWar(true)
                    .enchant(Enchant.SHARPNESS, 7)
                    .enchant(Enchant.ENDER_SLAYER, 7)
                    .enchant(Enchant.CRITICAL, 7)
                    .enchant(Enchant.GIANT_KILLER, 7)
                    .enchant(Enchant.PROSECUTE, 6)
                    .enchant(Enchant.SYPHON, 5)
                    .enchant(Enchant.LETHALITY, 6)
                    .enchant(Enchant.MANA_STEAL, 3)
                    .enchant(Enchant.VICIOUS, 5)
                    .enchant(Enchant.ULTIMATE_WISE, 5);
        } else if (cat.isBow()) {
            b.reforge(Reforge.SPIRITUAL)
                    .artOfWar(true)
                    .enchant(Enchant.POWER, 7)
                    .enchant(Enchant.OVERLOAD, 5)
                    .enchant(Enchant.INFINITE_QUIVER, 10)
                    .enchant(Enchant.SNIPE, 4)
                    .enchant(Enchant.CUBISM, 6)
                    .enchant(Enchant.PIERCING, 1)
                    .enchant(Enchant.CRITICAL, 7)
                    .enchant(Enchant.VICIOUS, 5)
                    .enchant(Enchant.SOUL_EATER, 5);
        } else if (cat.isArmor()) {
            b.reforge(Reforge.ANCIENT)
                    .enchant(Enchant.GROWTH, 7)
                    .enchant(Enchant.PROTECTION, 7)
                    .enchant(Enchant.REJUVENATE, 5)
                    .enchant(Enchant.LEGION, 5);
        } else if (cat == ItemCategory.WAND) {
            b.enchant(Enchant.ULTIMATE_WISE, 5);
        }
        List<GemstoneSlot.GemstoneSlotType> slots = item.getGemstoneSlotTypes();
        for (int i = 0; i < slots.size(); i++) {
            b.gemstone(i, defaultGemForSlot(slots.get(i)), GemstoneQuality.PERFECT);
        }
        return b.build();
    }
}
