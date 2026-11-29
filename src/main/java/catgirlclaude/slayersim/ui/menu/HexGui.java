package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.items.GemstoneQuality;
import catgirlclaude.slayersim.items.GemstoneSlot;
import catgirlclaude.slayersim.items.GemstoneType;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemDef;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules.HexAction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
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
 * 1:1 Hypixel SkyBlock "The Hex" ({@code /hex}) upgrade GUI (6x9) matching
 * {@code reference/guis/367_the_hex.md}, {@code 369_the_hex.md}, {@code 371_the_hex_enchant_item.md},
 * {@code 386_the_hex_books.md}, {@code 389_the_hex_modifiers.md}, {@code 393_the_hex_reforges.md},
 * and {@code 397_the_hex_gemstones.md}.
 */
public final class HexGui {

    private static final int[] HEX_RING_SLOTS = {12, 13, 14, 21, 23, 30, 31, 32};

    private static final int[] SUB_GRID_SLOTS = {
            12, 13, 14, 15, 16,
            21, 22, 23, 24, 25,
            30, 31, 32, 33, 34
    };

    private HexGui() {
    }

    public static void openEmpty(ServerPlayer player) {
        open(player, -1);
    }

    public static void openHeld(ServerPlayer player) {
        openEmpty(player);
    }

    public static void open(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack targetStack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(targetStack);

        ServerGui gui = new ServerGui(6, Component.literal("The Hex"));
        attachInventorySelector(gui, targetInvSlot, HexGui::open);

        if (def == null) {
            // Empty state: slot 22 truly empty '.' surrounded by gray panes (367_the_hex.md)
            for (int ringSlot : HEX_RING_SLOTS) {
                gui.setSlot(ringSlot, hexBorderPane(false));
            }
        } else {
            gui.setSlot(22, targetStack.copy(), (p, s, a) -> open(p, -1));
            for (int ringSlot : HEX_RING_SLOTS) {
                gui.setSlot(ringSlot, hexBorderPane(true));
            }

            ItemData data = def.data();
            long standardCompat = Arrays.stream(Enchant.values())
                    .filter(e -> !e.isUltimate() && e.isApplicableTo(def.item().getCategory()))
                    .count();
            long standardApplied = data.enchants().keySet().stream()
                    .map(Enchant::fromId)
                    .filter(e -> e != null && !e.isUltimate())
                    .count();
            boolean hasUltimate = data.enchants().keySet().stream()
                    .map(Enchant::fromId)
                    .anyMatch(e -> e != null && e.isUltimate());
            long ultimateCompat = Arrays.stream(Enchant.values())
                    .filter(e -> e.isUltimate() && e.isApplicableTo(def.item().getCategory()))
                    .count();

            // Slot 15: Enchantments (369_the_hex.md)
            if (standardCompat > 0) {
                gui.setSlot(15, MenuIcons.button(
                        Items.ENCHANTING_TABLE,
                        "Enchantments",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("This special Enchantment Table", ChatFormatting.GRAY),
                                MenuIcons.plain("allows you to access way more", ChatFormatting.GRAY),
                                MenuIcons.plain("Enchantments and gives you the", ChatFormatting.GRAY),
                                MenuIcons.plain("option to consume Bottles of", ChatFormatting.GRAY),
                                MenuIcons.plain("Enchanting directly!", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.line(
                                        MenuIcons.text("  Enchantments ", ChatFormatting.GRAY),
                                        MenuIcons.text(standardApplied + "/" + standardCompat, standardApplied > 0 ? ChatFormatting.YELLOW : ChatFormatting.RED)
                                ),
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> openEnchantments(p, targetInvSlot, false));
            }

            // Slot 16: Ultimate Enchantments (369_the_hex.md)
            if (ultimateCompat > 0) {
                gui.setSlot(16, MenuIcons.button(
                        Items.WRITABLE_BOOK,
                        "Ultimate Enchantments",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Allows you to apply Ultimate", ChatFormatting.GRAY),
                                MenuIcons.plain("Enchantments and gives you the", ChatFormatting.GRAY),
                                MenuIcons.plain("option to consume Bottles of", ChatFormatting.GRAY),
                                MenuIcons.plain("Enchanting directly!", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.line(
                                        MenuIcons.text("  Ultimate Enchantments ", ChatFormatting.GRAY),
                                        MenuIcons.text((hasUltimate ? "1" : "0") + "/1", hasUltimate ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
                                ),
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> openEnchantments(p, targetInvSlot, true));
            }

            // Slot 24: Books (369_the_hex.md)
            int books = data.potatoBooks();
            boolean aow = data.artOfWar();
            gui.setSlot(24, MenuIcons.button(
                    Items.BOOK,
                    "Books",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Knowledge is power! Apply special", ChatFormatting.GRAY),
                            MenuIcons.plain("books to your item to upgrade it!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("  Hot Potato Book ", ChatFormatting.DARK_PURPLE),
                                    MenuIcons.text(books + "/" + Upgrade.MAX_TOTAL_POTATO_BOOKS, books >= 10 ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
                            ),
                            MenuIcons.line(
                                    MenuIcons.text("  The Art of War ", ChatFormatting.GOLD),
                                    MenuIcons.text(aow ? SkyblockIcons.CHECK : SkyblockIcons.CROSS, aow ? ChatFormatting.GREEN : ChatFormatting.RED)
                            ),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openBooks(p, targetInvSlot));

            // Slot 25: Modifiers (369_the_hex.md)
            boolean recomb = data.recombobulated();
            gui.setSlot(25, MenuIcons.texturedHead(
                    MenuIcons.TEX_RECOMBOBULATOR,
                    "Modifiers",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Apply miscellaneous item modifiers", ChatFormatting.GRAY),
                            MenuIcons.plain("like the Recombobulator 3000!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.line(
                                    MenuIcons.text("  Recombobulator 3000 ", ChatFormatting.GOLD),
                                    MenuIcons.text(recomb ? SkyblockIcons.CHECK : SkyblockIcons.CROSS, recomb ? ChatFormatting.GREEN : ChatFormatting.RED)
                            ),
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openModifiers(p, targetInvSlot));

            // Slot 33: Reforges (369_the_hex.md)
            Reforge currentReforge = def.getReforge();
            boolean reforgable = Arrays.stream(Reforge.values()).anyMatch(r -> r.isApplicableTo(def.item().getCategory()));
            if (reforgable) {
                gui.setSlot(33, MenuIcons.button(
                        Items.PAPER,
                        "Reforges",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Apply Reforges to your item with", ChatFormatting.GRAY),
                                MenuIcons.plain("Reforge Stones or by rolling a", ChatFormatting.GRAY),
                                MenuIcons.plain("random reforge.", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.line(
                                        MenuIcons.text("  Reforge ", ChatFormatting.GRAY),
                                        MenuIcons.text(currentReforge != null ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                                currentReforge != null ? ChatFormatting.GREEN : ChatFormatting.RED)
                                ),
                                MenuIcons.plain("    " + (currentReforge == null ? "None" : currentReforge.getDisplayName()), ChatFormatting.BLUE),
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> openReforges(p, targetInvSlot));
            }

            // Slot 34: Gemstones (369_the_hex.md)
            int gemSlotCount = def.item().getGemstoneSlotTypes().size();
            if (gemSlotCount > 0) {
                gui.setSlot(34, MenuIcons.button(
                        Items.PAPER,
                        "Gemstones",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.plain("Apply Gemstones to improve your", ChatFormatting.GRAY),
                                MenuIcons.plain("item's stats.", ChatFormatting.GRAY),
                                Component.empty(),
                                MenuIcons.kv("  Gemstones", data.gemstones().size() + "/" + gemSlotCount, ChatFormatting.LIGHT_PURPLE),
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> openGemstones(p, targetInvSlot));
            }
        }

        // Row 5: Close at slot 49 ONLY (no Go Back on main The Hex screen), fill remaining black panes
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        for (int i = 0; i < gui.getSize(); i++) {
            if (i != 22 && gui.getSlotItem(i).isEmpty()) {
                gui.setSlot(i, ServerGui.glassPaneFiller());
            }
        }
        gui.open(player);
    }

    public static void openBooks(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, targetInvSlot);
            return;
        }
        boolean freeHex = profile.isFreeHexMode();
        int books = def.data().potatoBooks();
        boolean weapon = def.item().getCategory().isWeapon();
        boolean aow = def.data().artOfWar();

        ServerGui gui = new ServerGui(6, Component.literal("The Hex ➜ Books"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openBooks);

        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ANVIL,
                "Apply Books",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Knowledge is power!", ChatFormatting.GRAY))
        ));

        // Slot 22: Hot/Fuming Potato Book
        gui.setSlot(22, MenuIcons.button(
                Items.BOOK,
                MenuIcons.text(books >= 10 ? "Fuming Potato Book" : "Hot Potato Book", ChatFormatting.DARK_PURPLE),
                List.of(
                        MenuIcons.kv("Applied", books + "/" + Upgrade.MAX_TOTAL_POTATO_BOOKS, ChatFormatting.YELLOW),
                        costLine(profile, HexAction.POTATO_BOOK),
                        Component.empty(),
                        MenuIcons.plain("Left-Click: +1 Book", ChatFormatting.YELLOW),
                        MenuIcons.plain(freeHex ? "Shift-Left: Max 15/15 | Right: -1" : "Right-Click: -1 (Free-Hex)", ChatFormatting.GOLD)
                ),
                books >= Upgrade.MAX_TOTAL_POTATO_BOOKS
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_LEFT) {
                if (!freeHex) {
                    p.sendSystemMessage(MenuIcons.plain("Enable Free-Hex (/hex free) to max Potato Books in one click.", ChatFormatting.RED));
                    return;
                }
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS).build());
            } else if (action == ServerGui.ClickAction.RIGHT) {
                if (!freeHex || books <= 0) {
                    return;
                }
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().potatoBooks(books - 1).build());
            } else {
                if (books >= Upgrade.MAX_TOTAL_POTATO_BOOKS || !chargeOrWarn(p, profile, HexAction.POTATO_BOOK)) {
                    return;
                }
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().potatoBooks(books + 1).build());
            }
            openBooks(p, targetInvSlot);
        });

        // Slot 24: The Art of War
        gui.setSlot(24, MenuIcons.button(
                Items.BOOK,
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
                        MenuIcons.plain(!weapon ? "Not applicable" : (aow ? "Already applied!" : "Click to apply!"), ChatFormatting.YELLOW)
                ),
                aow
        ), (p, s, a) -> {
            if (!weapon) {
                return;
            }
            if (aow) {
                if (freeHex) {
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().artOfWar(false).build());
                }
            } else if (chargeOrWarn(p, profile, HexAction.ART_OF_WAR)) {
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().artOfWar(true).build());
            }
            openBooks(p, targetInvSlot);
        });

        addHexSubNavRow(gui, targetInvSlot);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openModifiers(ServerPlayer player, int targetInvSlot) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, targetInvSlot);
            return;
        }
        boolean freeHex = profile.isFreeHexMode();
        boolean recomb = def.data().recombobulated();

        ServerGui gui = new ServerGui(6, Component.literal("The Hex ➜ Modifiers"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openModifiers);

        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ANVIL,
                "Apply Modifiers",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Apply rarity and item modifiers.", ChatFormatting.GRAY))
        ));

        // Slot 21: Recombobulator 3000 (389_the_hex_modifiers.md)
        gui.setSlot(21, MenuIcons.texturedHead(
                MenuIcons.TEX_RECOMBOBULATOR,
                MenuIcons.text("Recombobulator 3000", ChatFormatting.GOLD),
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
                if (freeHex) {
                    updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().recombobulated(false).build());
                }
            } else if (chargeOrWarn(p, profile, HexAction.RECOMBOBULATE)) {
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().recombobulated(true).build());
            }
            openModifiers(p, targetInvSlot);
        });

        addHexSubNavRow(gui, targetInvSlot);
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

        ServerGui gui = new ServerGui(6, Component.literal("The Hex ➜ Reforges"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openReforges);
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ANVIL,
                "Apply Reforges",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Select a Reforge Stone or roll a reforge.", ChatFormatting.GRAY))
        ));

        List<Reforge> compatible = Arrays.stream(Reforge.values())
                .filter(r -> r.isApplicableTo(def.item().getCategory()))
                .toList();
        Reforge current = def.getReforge();

        int idx = 0;
        for (Reforge reforge : compatible) {
            if (idx >= SUB_GRID_SLOTS.length) {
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

            gui.setSlot(SUB_GRID_SLOTS[idx++], MenuIcons.button(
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

        // Row 5 (slots 48 Random Basic Reforge, 50 Reforge Guide matching 393_the_hex_reforges.md)
        gui.setSlot(48, MenuIcons.button(
                Items.ANVIL,
                "Random Basic Reforge",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Select a specific reforge above!", ChatFormatting.GRAY))
        ));
        gui.setSlot(50, MenuIcons.button(
                Items.PAPER,
                "⚑ Reforge Guide",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Shows all reforges compatible with this item.", ChatFormatting.GRAY))
        ));

        addHexSubNavRow(gui, targetInvSlot);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    public static void openEnchantments(ServerPlayer player, int targetInvSlot) {
        openEnchantments(player, targetInvSlot, false);
    }

    public static void openEnchantments(ServerPlayer player, int targetInvSlot, boolean ultimateOnly) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = safeInventoryItem(player, targetInvSlot);
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, targetInvSlot);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("The Hex ➜ Enchant Item"));
        attachInventorySelector(gui, targetInvSlot, (p, s) -> openEnchantments(p, s, ultimateOnly));
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "Enchant Item",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Click an enchantment to apply or upgrade!", ChatFormatting.GRAY))
        ));

        List<Enchant> compatible = Arrays.stream(Enchant.values())
                .filter(e -> e.isApplicableTo(def.item().getCategory()))
                .filter(e -> e.isUltimate() == ultimateOnly)
                .toList();
        if (compatible.isEmpty()) {
            compatible = Arrays.stream(Enchant.values())
                    .filter(e -> e.isApplicableTo(def.item().getCategory()))
                    .toList();
        }

        int idx = 0;
        for (Enchant enchant : compatible) {
            if (idx >= SUB_GRID_SLOTS.length) {
                break;
            }
            int currentLvl = def.data().getEnchantLevel(enchant);
            ChatFormatting titleColor = enchant.isUltimate() ? ChatFormatting.LIGHT_PURPLE
                    : (currentLvl > 0 ? ChatFormatting.GREEN : ChatFormatting.AQUA);
            String romanCur = currentLvl > 0 ? Enchant.toRoman(currentLvl) : "0";
            String romanMax = Enchant.toRoman(enchant.getMaxLevel());

            gui.setSlot(SUB_GRID_SLOTS[idx++], MenuIcons.button(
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
                    if (currentLvl >= enchant.getMaxLevel() || !chargeOrWarn(p, profile, HexAction.ENCHANT)) {
                        return;
                    }
                    targetLvl = enchant.getMaxLevel();
                } else {
                    if (currentLvl >= enchant.getMaxLevel() || !chargeOrWarn(p, profile, HexAction.ENCHANT)) {
                        return;
                    }
                    targetLvl = currentLvl + 1;
                }
                updateTargetItem(p, targetInvSlot, d -> d.data().toBuilder().enchant(enchant, targetLvl).build());
                openEnchantments(p, targetInvSlot, ultimateOnly);
            });
        }

        // Row 5 (slots 50 Experience Bottles, 51 Sort matching 371_the_hex_enchant_item.md)
        gui.setSlot(50, MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                "Experience Bottles",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Uses purse/Free-Hex XP directly.", ChatFormatting.GRAY))
        ));
        gui.setSlot(51, MenuIcons.button(
                Items.HOPPER,
                "Sort",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Toggle Standard / Ultimate Enchantments.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to switch!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openEnchantments(p, targetInvSlot, !ultimateOnly));

        addHexSubNavRow(gui, targetInvSlot);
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

        ServerGui gui = new ServerGui(6, Component.literal("The Hex ➜ Gemstones"));
        attachInventorySelector(gui, targetInvSlot, HexGui::openGemstones);
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.END_PORTAL_FRAME,
                "Apply Gemstones",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("Socket gemstones into available slots.", ChatFormatting.GRAY))
        ));

        List<GemstoneSlot.GemstoneSlotType> slotTypes = def.item().getGemstoneSlotTypes();
        int startColOffset = slotTypes.size() == 1 ? 2 : 0; // Center 1 gemstone slot at slot 23 per 397_the_hex_gemstones.md
        for (int i = 0; i < slotTypes.size() && i < 5; i++) {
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

            gui.setSlot(21 + startColOffset + i, MenuIcons.button(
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
                    if (activeQuality == GemstoneQuality.PERFECT || !chargeOrWarn(p, profile, HexAction.GEMSTONE)) {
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

        addHexSubNavRow(gui, targetInvSlot);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static ItemStack hexBorderPane(boolean mindActive) {
        String title = mindActive ? "Give your mind to The Hex!" : "Give your time to The Hex!";
        Component obfuscated = Component.literal(title)
                .setStyle(Style.EMPTY.withItalic(false).withObfuscated(true).withColor(ChatFormatting.LIGHT_PURPLE));
        return MenuIcons.button(
                mindActive ? Items.PURPLE_STAINED_GLASS_PANE : Items.GRAY_STAINED_GLASS_PANE,
                obfuscated,
                List.of(
                        MenuIcons.plain("Upgrade an item with a variety of", ChatFormatting.GRAY),
                        MenuIcons.plain("bells and whistles, all in one place!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("The Hex - Your one-stop shop for", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("personal refinement!", ChatFormatting.DARK_GRAY),
                        obfuscated
                )
        );
    }

    private static void addHexSubNavRow(ServerGui gui, int targetInvSlot) {
        gui.setSlot(45, MenuIcons.backButton("The Hex"), (p, s, a) -> open(p, targetInvSlot));
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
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
}
