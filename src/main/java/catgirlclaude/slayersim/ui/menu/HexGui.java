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
import catgirlclaude.slayersim.items.ItemLoreBuilder;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.ItemRequirement;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.Reforge;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.Upgrade;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import catgirlclaude.slayersim.ui.menu.HexEnchantLayout.SortMode;
import catgirlclaude.slayersim.ui.menu.HexGemstoneLayout.QualitySlotState;
import catgirlclaude.slayersim.ui.menu.HexUpgradeRules.HexAction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 1:1 Hypixel SkyBlock "The Hex" ({@code /hex}) upgrade GUI (6x9) matching
 * {@code reference/guis/367_the_hex.md}, {@code 369_the_hex.md}, {@code 371_the_hex_enchant_item.md},
 * {@code 379_the_hex_enchant_item.md}, {@code 383_enchant_item_combo.md}, {@code 386_the_hex_books.md},
 * {@code 389_the_hex_modifiers.md}, {@code 393_the_hex_reforges.md}, and {@code 397_the_hex_gemstones.md}.
 *
 * <p>Staged items are moved out of the player's inventory while inside The Hex and automatically
 * returned to their original slot (or added/dropped if unavailable) when taken out, swapped,
 * closed, disconnected, or on server stop.</p>
 */
public final class HexGui {

    private static final int[] HEX_RING_SLOTS = {12, 13, 14, 21, 23, 30, 31, 32};

    private static final int[] SUB_GRID_SLOTS = HexEnchantLayout.GRID_SLOTS;

    private static final class HexSession {
        ItemStack stagedItem = ItemStack.EMPTY;
        int returnSlot = -1;
        boolean transitioning = false;
        SortMode sortMode = SortMode.MISSING_FIRST;
    }

    private static final Map<UUID, HexSession> SESSIONS = new ConcurrentHashMap<>();

    private HexGui() {
    }

    public static void openEmpty(ServerPlayer player) {
        returnStagedItem(player);
        HexSession session = new HexSession();
        SESSIONS.put(player.getUUID(), session);
        open(player, session);
    }

    public static void openHeld(ServerPlayer player) {
        openEmpty(player);
    }

    /**
     * Returns any staged Hex item for {@code player} back to their inventory and clears their session.
     */
    public static void returnStagedItem(ServerPlayer player) {
        if (player == null) {
            return;
        }
        HexSession session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            returnItemToPlayer(player, session);
        }
    }

    /**
     * Returns staged Hex items for all online players and clears all tracked Hex sessions.
     */
    public static void clearAllSessions(MinecraftServer server) {
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                returnStagedItem(player);
            }
        }
        SESSIONS.clear();
    }

    private static void open(ServerPlayer player, HexSession session) {
        ItemStack targetStack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(targetStack);

        ServerGui gui = new ServerGui(6, Component.literal("The Hex"));
        attachInventorySelector(gui, session, HexGui::open);

        if (def == null) {
            // Empty state: slot 22 truly empty '.' surrounded by gray panes (367_the_hex.md)
            for (int ringSlot : HEX_RING_SLOTS) {
                gui.setSlot(ringSlot, emptyHexBorderPane());
            }
        } else {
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
            int books = data.potatoBooks();
            boolean aow = data.artOfWar();
            boolean recomb = data.recombobulated();
            Reforge currentReforge = def.getReforge();
            boolean reforgable = def.item().isReforgeable()
                    && (!HexReforgeLayout.stonesForItem(def.item()).isEmpty()
                    || !HexReforgeLayout.basicReforgesForItem(def.item()).isEmpty());
            int gemSlotCount = def.item().getGemstoneSlotTypes().size();

            Component enchProgress = MenuIcons.line(
                    MenuIcons.text("  Enchantments ", ChatFormatting.GRAY),
                    MenuIcons.text(Long.toString(standardApplied), standardApplied > 0 ? ChatFormatting.YELLOW : ChatFormatting.RED),
                    MenuIcons.text("/", ChatFormatting.GRAY),
                    MenuIcons.text(Long.toString(standardCompat), ChatFormatting.GREEN)
            );
            Component ultProgress = MenuIcons.line(
                    MenuIcons.text("  Ultimate Enchantments ", ChatFormatting.GRAY),
                    MenuIcons.text(hasUltimate ? "1" : "0", hasUltimate ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    MenuIcons.text("/", ChatFormatting.GRAY),
                    MenuIcons.text("1", ChatFormatting.GREEN)
            );
            Component hpbProgress = MenuIcons.line(
                    MenuIcons.text("  Hot Potato Book ", ChatFormatting.DARK_PURPLE),
                    MenuIcons.text(Integer.toString(books), books >= Upgrade.MAX_HOT_POTATO_BOOKS ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                    MenuIcons.text("/", ChatFormatting.GRAY),
                    MenuIcons.text(Integer.toString(books > 10 ? Upgrade.MAX_TOTAL_POTATO_BOOKS : Upgrade.MAX_HOT_POTATO_BOOKS), ChatFormatting.GREEN)
            );
            Component aowProgress = MenuIcons.line(
                    MenuIcons.text("  The Art of War ", ChatFormatting.GOLD),
                    MenuIcons.text(aow ? SkyblockIcons.CHECK : SkyblockIcons.CROSS, aow ? ChatFormatting.GREEN : ChatFormatting.RED)
            );
            Component recombProgress = MenuIcons.line(
                    MenuIcons.text("  Recombobulator 3000 ", ChatFormatting.GOLD),
                    MenuIcons.text(recomb ? SkyblockIcons.CHECK : SkyblockIcons.CROSS, recomb ? ChatFormatting.GREEN : ChatFormatting.RED)
            );
            Component reforgeStatus = MenuIcons.line(
                    MenuIcons.text("  Reforge ", ChatFormatting.GRAY),
                    MenuIcons.text(currentReforge != null ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                            currentReforge != null ? ChatFormatting.GREEN : ChatFormatting.RED)
            );
            Component reforgeName = MenuIcons.plain(
                    "    " + (currentReforge == null ? "None" : currentReforge.getDisplayName()),
                    currentReforge == null ? ChatFormatting.DARK_GRAY : ChatFormatting.BLUE
            );
            Component gemSummary = buildGemstoneSummaryLine(def);

            List<Component> ringSummary = new ArrayList<>();
            if (standardCompat > 0) {
                ringSummary.add(enchProgress);
                ringSummary.add(Component.empty());
            }
            if (ultimateCompat > 0) {
                ringSummary.add(ultProgress);
                ringSummary.add(Component.empty());
            }
            ringSummary.add(hpbProgress);
            ringSummary.add(aowProgress);
            ringSummary.add(Component.empty());
            ringSummary.add(recombProgress);
            if (reforgable) {
                ringSummary.add(Component.empty());
                ringSummary.add(reforgeStatus);
                if (currentReforge != null) {
                    ringSummary.add(reforgeName);
                }
            }
            if (gemSlotCount > 0) {
                ringSummary.add(Component.empty());
                ringSummary.add(gemSummary);
            }

            gui.setSlot(22, targetStack.copy(), (p, s, a) -> {
                returnItemToPlayer(p, session);
                open(p, session);
            });
            for (int ringSlot : HEX_RING_SLOTS) {
                gui.setSlot(ringSlot, activeHexBorderPane(targetStack, ringSummary));
            }

            // Slot 15: Enchantments (369_the_hex.md)
            if (standardCompat > 0) {
                gui.setSlot(15, MenuIcons.button(
                        Items.ENCHANTING_TABLE,
                        "Enchantments",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.line(
                                        MenuIcons.text("This special ", ChatFormatting.GRAY),
                                        MenuIcons.text("Enchantment Table", ChatFormatting.GREEN)
                                ),
                                MenuIcons.plain("allows you to access way more", ChatFormatting.GRAY),
                                MenuIcons.plain("Enchantments and gives you the", ChatFormatting.GRAY),
                                MenuIcons.line(
                                        MenuIcons.text("option to consume ", ChatFormatting.GRAY),
                                        MenuIcons.text("Bottles of", ChatFormatting.GREEN)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("Enchanting ", ChatFormatting.GREEN),
                                        MenuIcons.text("directly!", ChatFormatting.GRAY)
                                ),
                                Component.empty(),
                                enchProgress,
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> openEnchantments(p, session, false, 0));
            }

            // Slot 16: Ultimate Enchantments (369_the_hex.md)
            if (ultimateCompat > 0) {
                gui.setSlot(16, MenuIcons.button(
                        Items.WRITABLE_BOOK,
                        "Ultimate Enchantments",
                        ChatFormatting.GREEN,
                        List.of(
                                MenuIcons.line(
                                        MenuIcons.text("Allows you to apply ", ChatFormatting.GRAY),
                                        MenuIcons.bold("Ultimate", ChatFormatting.LIGHT_PURPLE)
                                ),
                                MenuIcons.line(
                                        MenuIcons.bold("Enchantments ", ChatFormatting.LIGHT_PURPLE),
                                        MenuIcons.text("and gives you the", ChatFormatting.GRAY)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("option to consume ", ChatFormatting.GRAY),
                                        MenuIcons.text("Bottles of", ChatFormatting.GREEN)
                                ),
                                MenuIcons.line(
                                        MenuIcons.text("Enchanting ", ChatFormatting.GREEN),
                                        MenuIcons.text("directly!", ChatFormatting.GRAY)
                                ),
                                Component.empty(),
                                ultProgress,
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        )
                ), (p, s, a) -> openEnchantments(p, session, true, 0));
            }

            // Slot 24: Books (369_the_hex.md)
            gui.setSlot(24, MenuIcons.button(
                    Items.BOOK,
                    "Books",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.line(
                                    MenuIcons.text("Knowledge is ", ChatFormatting.GRAY),
                                    MenuIcons.text("power", ChatFormatting.GOLD),
                                    MenuIcons.text("! Apply special", ChatFormatting.GRAY)
                            ),
                            MenuIcons.plain("books to your item to upgrade it!", ChatFormatting.GRAY),
                            Component.empty(),
                            hpbProgress,
                            aowProgress,
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openBooks(p, session));

            // Slot 25: Modifiers (369_the_hex.md)
            gui.setSlot(25, MenuIcons.texturedHead(
                    MenuIcons.TEX_RECOMBOBULATOR,
                    "Modifiers",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Apply miscellaneous item modifiers", ChatFormatting.GRAY),
                            MenuIcons.line(
                                    MenuIcons.text("like the ", ChatFormatting.GRAY),
                                    MenuIcons.text("Recombobulator 3000", ChatFormatting.GOLD),
                                    MenuIcons.text(", ", ChatFormatting.GRAY),
                                    MenuIcons.text("Ability", ChatFormatting.DARK_PURPLE)
                            ),
                            MenuIcons.line(
                                    MenuIcons.text("Scrolls", ChatFormatting.DARK_PURPLE),
                                    MenuIcons.text(", and ", ChatFormatting.GRAY),
                                    MenuIcons.text("Master Stars", ChatFormatting.RED),
                                    MenuIcons.text("!", ChatFormatting.GRAY)
                            ),
                            Component.empty(),
                            recombProgress,
                            Component.empty(),
                            MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> openModifiers(p, session));

            // Slot 33: Reforges (369_the_hex.md)
            if (reforgable) {
                List<Component> reforgeLore = new ArrayList<>();
                reforgeLore.add(MenuIcons.line(
                        MenuIcons.text("Apply ", ChatFormatting.GRAY),
                        MenuIcons.text("Reforges ", ChatFormatting.GREEN),
                        MenuIcons.text("to your item with", ChatFormatting.GRAY)
                ));
                reforgeLore.add(MenuIcons.line(
                        MenuIcons.text("Reforge Stones ", ChatFormatting.GREEN),
                        MenuIcons.text("or by rolling a", ChatFormatting.GRAY)
                ));
                reforgeLore.add(MenuIcons.line(
                        MenuIcons.text("random ", ChatFormatting.AQUA),
                        MenuIcons.text("reforge.", ChatFormatting.GRAY)
                ));
                reforgeLore.add(Component.empty());
                reforgeLore.add(reforgeStatus);
                if (currentReforge != null) {
                    reforgeLore.add(reforgeName);
                }
                reforgeLore.add(Component.empty());
                reforgeLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));
                gui.setSlot(33, MenuIcons.withItemModel(
                        MenuIcons.button(Items.PAPER, "Reforges", ChatFormatting.GREEN, reforgeLore),
                        "hypixel_skyblock:item/power_stones/luxurious_spool"
                ), (p, s, a) -> openReforges(p, session));
            }

            // Slot 34: Gemstones (369_the_hex.md)
            if (gemSlotCount > 0) {
                gui.setSlot(34, MenuIcons.withItemModel(MenuIcons.button(
                        Items.PAPER,
                        MenuIcons.text("Gemstones", ChatFormatting.GREEN),
                        List.of(
                                MenuIcons.line(
                                        MenuIcons.text("Apply ", ChatFormatting.GRAY),
                                        MenuIcons.text("Gemstones ", ChatFormatting.LIGHT_PURPLE),
                                        MenuIcons.text("to improve your", ChatFormatting.GRAY)
                                ),
                                MenuIcons.plain("item's stats.", ChatFormatting.GRAY),
                                Component.empty(),
                                gemSummary,
                                Component.empty(),
                                MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                        ),
                        true
                ), "hypixel_skyblock:item/collections/gemstone/ruby/perfect_ruby_gem"), (p, s, a) -> openGemstones(p, session));
            }
        }

        // Row 5: Close at slot 49 ONLY (no Go Back on main The Hex screen), fill remaining black panes
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        for (int i = 0; i < gui.getSize(); i++) {
            if (i != 22 && gui.getSlotItem(i).isEmpty()) {
                gui.setSlot(i, ServerGui.glassPaneFiller());
            }
        }
        openHexScreen(player, session, gui);
    }

    private static void openBooks(ServerPlayer player, HexSession session) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        boolean freeHex = profile.isFreeHexMode();
        int books = def.data().potatoBooks();
        boolean weapon = def.item().getCategory().isWeapon();
        boolean aow = def.data().artOfWar();

        ServerGui gui = new ServerGui(6, Component.literal("The Hex " + SkyblockIcons.ARROW_RIGHT + " Books"));
        attachInventorySelector(gui, session, HexGui::openBooks);

        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ANVIL,
                "Apply Books",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Knowledge is ", ChatFormatting.GRAY),
                                MenuIcons.text("power", ChatFormatting.GOLD),
                                MenuIcons.text("! Apply special", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("books to your item to upgrade it!", ChatFormatting.GRAY)
                )
        ));

        // Slot 22: Hot/Fuming Potato Book
        List<Component> potatoLore = new ArrayList<>();
        potatoLore.add(MenuIcons.line(
                MenuIcons.text("When applied to armor, grants ", ChatFormatting.GRAY),
                MenuIcons.text("+2" + SkyblockIcons.DEFENSE, ChatFormatting.GREEN)
        ));
        potatoLore.add(MenuIcons.line(
                MenuIcons.text("Defense ", ChatFormatting.GREEN),
                MenuIcons.text("and ", ChatFormatting.GRAY),
                MenuIcons.text("+4" + SkyblockIcons.HEALTH + " Health", ChatFormatting.RED),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        potatoLore.add(Component.empty());
        potatoLore.add(MenuIcons.plain("When applied to weapons, grants", ChatFormatting.GRAY));
        potatoLore.add(MenuIcons.line(
                MenuIcons.text("+2" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                MenuIcons.text("and ", ChatFormatting.GRAY),
                MenuIcons.text("+2" + SkyblockIcons.DAMAGE + " Damage", ChatFormatting.RED),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        potatoLore.add(Component.empty());
        potatoLore.add(MenuIcons.kv("Applied", books + "/" + Upgrade.MAX_TOTAL_POTATO_BOOKS, ChatFormatting.YELLOW));
        potatoLore.add(costLine(profile, HexAction.POTATO_BOOK));
        potatoLore.add(Component.empty());
        potatoLore.add(MenuIcons.plain(books >= Upgrade.MAX_TOTAL_POTATO_BOOKS ? "Already maxed!" : "Left-Click: +1 Book", ChatFormatting.YELLOW));
        if (freeHex) {
            potatoLore.add(MenuIcons.plain("Shift-Left: Max 15/15 | Right: -1", ChatFormatting.GOLD));
        }

        gui.setSlot(22, MenuIcons.button(
                Items.BOOK,
                MenuIcons.text(books >= 10 ? "Fuming Potato Book" : "Hot Potato Book", ChatFormatting.DARK_PURPLE),
                potatoLore,
                books >= Upgrade.MAX_TOTAL_POTATO_BOOKS
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.SHIFT_LEFT) {
                if (!freeHex) {
                    return;
                }
                updateStagedItem(p, session, d -> d.data().toBuilder().potatoBooks(Upgrade.MAX_TOTAL_POTATO_BOOKS).build(), SoundEvents.ANVIL_USE);
            } else if (action == ServerGui.ClickAction.RIGHT) {
                if (!freeHex || books <= 0) {
                    return;
                }
                updateStagedItem(p, session, d -> d.data().toBuilder().potatoBooks(books - 1).build(), SoundEvents.ANVIL_USE);
            } else {
                if (books >= Upgrade.MAX_TOTAL_POTATO_BOOKS || !chargeOrWarn(p, profile, HexAction.POTATO_BOOK)) {
                    return;
                }
                updateStagedItem(p, session, d -> d.data().toBuilder().potatoBooks(books + 1).build(), SoundEvents.ANVIL_USE);
            }
            openBooks(p, session);
        });

        // Slot 24: The Art of War
        gui.setSlot(24, MenuIcons.button(
                Items.BOOK,
                MenuIcons.text("The Art of War", ChatFormatting.GOLD),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Grants ", ChatFormatting.GRAY),
                                MenuIcons.text("+5" + SkyblockIcons.STRENGTH + " Strength ", ChatFormatting.RED),
                                MenuIcons.text("when applied", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("to a weapon. Can only be applied to", ChatFormatting.GRAY),
                        MenuIcons.plain("an item once.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("In the midst of chaos, there is also", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("opportunity.", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain(" - Sun Tzu", ChatFormatting.DARK_GRAY),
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
                    updateStagedItem(p, session, d -> d.data().toBuilder().artOfWar(false).build(), SoundEvents.ANVIL_USE);
                }
            } else if (chargeOrWarn(p, profile, HexAction.ART_OF_WAR)) {
                updateStagedItem(p, session, d -> d.data().toBuilder().artOfWar(true).build(), SoundEvents.ANVIL_USE);
            }
            openBooks(p, session);
        });

        addHexSubNavRow(gui, session);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openModifiers(ServerPlayer player, HexSession session) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        boolean freeHex = profile.isFreeHexMode();
        boolean recomb = def.data().recombobulated();

        ServerGui gui = new ServerGui(6, Component.literal("The Hex " + SkyblockIcons.ARROW_RIGHT + " Modifiers"));
        attachInventorySelector(gui, session, HexGui::openModifiers);

        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ANVIL,
                "Apply Modifiers",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Apply miscellaneous item modifiers", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("like the ", ChatFormatting.GRAY),
                                MenuIcons.text("Recombobulator 3000", ChatFormatting.GOLD),
                                MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("Ability", ChatFormatting.DARK_PURPLE)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Scrolls", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text(", and ", ChatFormatting.GRAY),
                                MenuIcons.text("Master Stars", ChatFormatting.RED),
                                MenuIcons.text("!", ChatFormatting.GRAY)
                        )
                )
        ));

        // Slot 21: Recombobulator 3000 (389_the_hex_modifiers.md)
        gui.setSlot(21, MenuIcons.texturedHead(
                MenuIcons.TEX_RECOMBOBULATOR,
                MenuIcons.text("Recombobulator 3000", ChatFormatting.GOLD),
                List.of(
                        MenuIcons.plain("Permanently increases the rarity of", ChatFormatting.GRAY),
                        MenuIcons.plain("an item. Can only be applied to an", ChatFormatting.GRAY),
                        MenuIcons.plain("item once.", ChatFormatting.GRAY),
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
                    updateStagedItem(p, session, d -> d.data().toBuilder().recombobulated(false).build(), SoundEvents.ANVIL_USE);
                }
            } else if (chargeOrWarn(p, profile, HexAction.RECOMBOBULATE)) {
                updateStagedItem(p, session, d -> d.data().toBuilder().recombobulated(true).build(), SoundEvents.ANVIL_USE);
            }
            openModifiers(p, session);
        });

        addHexSubNavRow(gui, session);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openReforges(ServerPlayer player, HexSession session) {
        openReforges(player, session, 0);
    }

    private static void openReforges(ServerPlayer player, HexSession session, int page) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        List<Reforge> compatibleStones = HexReforgeLayout.stonesForItem(def.item());
        List<Reforge> compatibleBasics = HexReforgeLayout.basicReforgesForItem(def.item());
        if (!def.item().isReforgeable() || (compatibleStones.isEmpty() && compatibleBasics.isEmpty())) {
            open(player, session);
            return;
        }

        int totalPages = HexReforgeLayout.totalPages(compatibleStones.size());
        int clampedPage = Math.clamp(page, 0, totalPages - 1);
        List<Reforge> pageStones = HexReforgeLayout.slicePage(compatibleStones, clampedPage);

        ServerGui gui = new ServerGui(6, Component.literal("The Hex " + SkyblockIcons.ARROW_RIGHT + " Reforges"));
        attachInventorySelector(gui, session, (p, sess) -> openReforges(p, sess, 0));
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.ANVIL,
                "Apply Reforges",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Apply ", ChatFormatting.GRAY),
                                MenuIcons.text("Reforges ", ChatFormatting.GREEN),
                                MenuIcons.text("to your item with", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Reforge Stones ", ChatFormatting.GREEN),
                                MenuIcons.text("or by rolling a", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("random ", ChatFormatting.AQUA),
                                MenuIcons.text("reforge.", ChatFormatting.GRAY)
                        )
                )
        ));

        Reforge current = def.getReforge();
        int[] stoneSlots = HexReforgeLayout.stoneSlotsForCount(pageStones.size());
        for (int i = 0; i < pageStones.size() && i < stoneSlots.length; i++) {
            Reforge reforge = pageStones.get(i);
            boolean selected = reforge == current;
            boolean meetsApplyReq = reforge.canBeAppliedBy(profile);
            Rarity stoneRarity = reforge.getStoneRarity() != null ? reforge.getStoneRarity() : Rarity.COMMON;
            boolean freeHex = profile.isFreeHexMode();
            boolean hasStone = !freeHex && hasItemInInventory(player, reforge.getStoneItemId());
            double applyCost = HexUpgradeRules.getReforgeStoneApplyCost(profile, reforge);
            double bazaarCost = HexUpgradeRules.getReforgeStoneBazaarCost(profile, reforge);
            boolean canAffordApply = freeHex || profile.getPurse() >= applyCost;
            boolean canAffordTotal = HexUpgradeRules.canApplyReforgeStone(profile, reforge, hasStone);

            List<Component> lore = new ArrayList<>();
            if (!reforge.getStoneFlavorLines().isEmpty()) {
                lore.addAll(reforge.getStoneFlavorLines());
                lore.add(Component.empty());
            }
            lore.addAll(HexReforgeLayout.buildAppliesHeaderLines(reforge, def.effectiveRarity(), def.item().getCategory()));
            lore.addAll(HexReforgeLayout.buildStatLines(reforge, def.effectiveRarity(), profile));
            if (!reforge.getBonusLoreLines().isEmpty()) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain(reforge.getBonusTitle(), ChatFormatting.BLUE));
                lore.addAll(reforge.getBonusLoreLines());
            }

            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
            if (freeHex) {
                lore.add(MenuIcons.line(
                        MenuIcons.text("FREE ", ChatFormatting.GREEN),
                        MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                ));
            } else {
                lore.add(MenuIcons.line(
                        MenuIcons.text(HexGemstoneLayout.formatCoins(applyCost) + " ", ChatFormatting.GOLD),
                        MenuIcons.text(canAffordApply ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                canAffordApply ? ChatFormatting.GREEN : ChatFormatting.RED)
                ));
                lore.add(MenuIcons.line(
                        MenuIcons.text(reforge.getStoneDisplayName() + " ", stoneRarity.getColor()),
                        MenuIcons.text(hasStone ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                hasStone ? ChatFormatting.GREEN : ChatFormatting.RED)
                ));
                if (!hasStone) {
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain("Bazaar Price", ChatFormatting.GRAY));
                    lore.add(MenuIcons.plain(HexGemstoneLayout.formatCoins(bazaarCost), ChatFormatting.GOLD));
                    lore.add(Component.empty());
                    lore.add(italicGray("You are missing some of the cost,"));
                    lore.add(italicGray("but you can buy it from the Bazaar!"));
                }
            }

            if (!meetsApplyReq) {
                lore.add(Component.empty());
                lore.add(MenuIcons.line(
                        MenuIcons.text(SkyblockIcons.HEART_EXCLAMATION + " ", ChatFormatting.DARK_RED),
                        MenuIcons.text("Requires ", ChatFormatting.RED),
                        MenuIcons.text("Mining Skill " + reforge.getRequiredMiningLevel(), ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.RED)
                ));
            }

            lore.add(Component.empty());
            if (selected) {
                lore.add(MenuIcons.plain(SkyblockIcons.CHECK + " Currently Applied!", ChatFormatting.GREEN));
            } else if (!meetsApplyReq) {
                lore.add(MenuIcons.plain("Requires Mining Skill " + reforge.getRequiredMiningLevel() + "!", ChatFormatting.RED));
            } else if (freeHex || (hasStone && canAffordApply)) {
                lore.add(MenuIcons.plain("Click to apply!", ChatFormatting.YELLOW));
            } else if (!hasStone && canAffordTotal) {
                lore.add(MenuIcons.plain("Click to buy on the Bazaar!", ChatFormatting.YELLOW));
            } else {
                lore.add(MenuIcons.plain("Cannot afford!", ChatFormatting.RED));
            }

            ItemStack stoneBtn = MenuIcons.button(
                    Items.PAPER,
                    MenuIcons.text(reforge.getStoneDisplayName(), stoneRarity.getColor()),
                    lore,
                    selected || reforge.hasStoneGlint()
            );
            if (reforge.getStoneItemModelId() != null) {
                stoneBtn = MenuIcons.withItemModel(stoneBtn, reforge.getStoneItemModelId());
            }

            gui.setSlot(stoneSlots[i], stoneBtn, (p, s, a) -> {
                if (selected) {
                    return;
                }
                if (!reforge.canBeAppliedBy(profile)) {
                    MenuIcons.playErrorSound(p);
                    p.sendSystemMessage(MenuIcons.plain(
                            "You need Mining Skill " + reforge.getRequiredMiningLevel()
                                    + " to apply " + reforge.getDisplayName() + "!",
                            ChatFormatting.RED
                    ));
                    return;
                }
                boolean hasStoneNow = !profile.isFreeHexMode() && hasItemInInventory(p, reforge.getStoneItemId());
                if (!HexUpgradeRules.tryChargeReforgeStone(profile, reforge, hasStoneNow)) {
                    double needed = HexUpgradeRules.getReforgeStoneTotalCost(profile, reforge, hasStoneNow);
                    MenuIcons.playErrorSound(p);
                    p.sendSystemMessage(MenuIcons.plain(
                            "Not enough coins! Need " + HexGemstoneLayout.formatCoins(needed) + ".",
                            ChatFormatting.RED
                    ));
                    return;
                }
                if (hasStoneNow) {
                    consumeItemFromInventory(p, reforge.getStoneItemId());
                }
                updateStagedItem(p, session, d -> d.data().toBuilder().reforge(reforge).build(), SoundEvents.ANVIL_USE);
                openReforges(p, session, clampedPage);
            });
        }

        if (clampedPage > 0) {
            gui.setSlot(17, MenuIcons.texturedHead(
                    MenuIcons.TEX_PREV_PAGE,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage, ChatFormatting.DARK_GRAY))
            ), (p, s, a) -> openReforges(p, session, clampedPage - 1));
        }
        if (clampedPage + 1 < totalPages) {
            gui.setSlot(35, MenuIcons.texturedHead(
                    MenuIcons.TEX_NEXT_PAGE,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2), ChatFormatting.DARK_GRAY))
            ), (p, s, a) -> openReforges(p, session, clampedPage + 1));
        }

        // Row 5 (slots 48 Random Basic Reforge, 50 Reforge Guide matching 393_the_hex_reforges.md)
        if (!compatibleBasics.isEmpty()) {
            boolean freeHex = profile.isFreeHexMode();
            boolean canBasic = HexUpgradeRules.canApplyBasicReforge(profile);
            double basicCost = HexUpgradeRules.getBasicReforgeCost(profile);
            List<Component> basicLore = new ArrayList<>();
            basicLore.add(MenuIcons.plain("Apply a random, basic Reforge to the", ChatFormatting.GRAY));
            basicLore.add(MenuIcons.plain("item, like in the Blacksmith anvil!", ChatFormatting.GRAY));
            basicLore.add(Component.empty());
            basicLore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
            if (freeHex) {
                basicLore.add(MenuIcons.line(
                        MenuIcons.text("FREE ", ChatFormatting.GREEN),
                        MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                ));
            } else {
                basicLore.add(MenuIcons.line(
                        MenuIcons.text(HexGemstoneLayout.formatCoins(basicCost) + " ", ChatFormatting.GOLD),
                        MenuIcons.text(canBasic ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                canBasic ? ChatFormatting.GREEN : ChatFormatting.RED)
                ));
            }
            basicLore.add(Component.empty());
            basicLore.add(MenuIcons.plain(
                    canBasic ? "Click to reforge!" : "Cannot afford!",
                    canBasic ? ChatFormatting.YELLOW : ChatFormatting.RED
            ));

            gui.setSlot(48, MenuIcons.button(
                    Items.ANVIL,
                    "Random Basic Reforge",
                    ChatFormatting.GREEN,
                    basicLore
            ), (p, s, a) -> {
                Reforge rolled = HexReforgeLayout.rollRandomBasicReforge(
                        def.item(), current, ThreadLocalRandom.current());
                if (rolled == null) {
                    MenuIcons.playErrorSound(p);
                    return;
                }
                if (!HexUpgradeRules.tryChargeBasicReforge(profile)) {
                    MenuIcons.playErrorSound(p);
                    p.sendSystemMessage(MenuIcons.plain(
                            "Not enough coins! Need " + HexGemstoneLayout.formatCoins(Reforge.BASIC_REFORGE_COIN_COST) + ".",
                            ChatFormatting.RED
                    ));
                    return;
                }
                String baseName = def.item().getDisplayName();
                Rarity itemRarity = def.effectiveRarity();
                updateStagedItem(p, session, d -> d.data().toBuilder().reforge(rolled).build(), SoundEvents.ANVIL_USE);
                p.sendSystemMessage(MenuIcons.line(
                        MenuIcons.text("You reforged your ", ChatFormatting.GREEN),
                        MenuIcons.text(baseName, itemRarity.getColor()),
                        MenuIcons.text(" into a ", ChatFormatting.GREEN),
                        MenuIcons.text(rolled.getDisplayName() + " " + baseName, itemRarity.getColor()),
                        MenuIcons.text("!", ChatFormatting.GREEN)
                ));
                openReforges(p, session, clampedPage);
            });
        }

        gui.setSlot(50, MenuIcons.withItemModel(MenuIcons.button(
                Items.PAPER,
                "⚑ Reforge Guide",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("View all ", ChatFormatting.GRAY),
                                MenuIcons.text("Reforges ", ChatFormatting.RED),
                                MenuIcons.text("and their effects!", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /reforges", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        ), "hypixel_skyblock:item/reforge_stones/refined_amber"),
                (p, s, a) -> openReforgeGuide(p, session, false, 0, clampedPage));

        addHexSubNavRow(gui, session);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openReforgeGuide(
            ServerPlayer player,
            HexSession session,
            boolean stonesTab,
            int page,
            int returnReforgePage
    ) {
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        List<Reforge> entries = stonesTab
                ? HexReforgeLayout.stonesForItem(def.item())
                : HexReforgeLayout.basicReforgesForItem(def.item());
        if (entries.isEmpty()) {
            stonesTab = !stonesTab;
            entries = stonesTab
                    ? HexReforgeLayout.stonesForItem(def.item())
                    : HexReforgeLayout.basicReforgesForItem(def.item());
        }
        final boolean currentTab = stonesTab;

        ServerGui gui = buildReforgeGuideGui(
                player,
                profile,
                def.item().getCategory(),
                def.effectiveRarity(),
                stack.copy(),
                entries,
                currentTab,
                page,
                p -> openReforges(p, session, returnReforgePage),
                "Reforges",
                nextTab -> openReforgeGuide(player, session, nextTab, 0, returnReforgePage),
                nextPage -> openReforgeGuide(player, session, currentTab, nextPage, returnReforgePage),
                null
        );
        attachInventorySelector(gui, session, (p, sess) -> openReforgeGuide(p, sess, currentTab, 0, 0));
        openHexScreen(player, session, gui);
    }

    /**
     * Opens the standalone {@code /reforges} Reforge Guide browser across item categories.
     */
    public static void openStandaloneReforgeGuide(
            ServerPlayer player,
            ItemCategory category,
            boolean stonesTab,
            int page
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemCategory effectiveCat = category == null ? ItemCategory.SWORD : category;
        List<Reforge> entries = stonesTab
                ? HexReforgeLayout.stonesForCategory(effectiveCat)
                : HexReforgeLayout.basicReforgesForCategory(effectiveCat);

        ItemStack categoryPreview = switch (effectiveCat) {
            case BOW, SHORTBOW -> MenuIcons.button(Items.BOW, "Bow Reforges", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Showing stats at LEGENDARY rarity.", ChatFormatting.GRAY)));
            case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> MenuIcons.button(Items.DIAMOND_CHESTPLATE, "Armor Reforges", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Showing stats at LEGENDARY rarity.", ChatFormatting.GRAY)));
            case NECKLACE, CLOAK, BELT, GLOVES -> MenuIcons.button(Items.PLAYER_HEAD, "Equipment Reforges", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Showing stats at LEGENDARY rarity.", ChatFormatting.GRAY)));
            default -> MenuIcons.button(Items.DIAMOND_SWORD, "Melee Weapon Reforges", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Showing stats at LEGENDARY rarity.", ChatFormatting.GRAY)));
        };

        ServerGui gui = buildReforgeGuideGui(
                player,
                profile,
                effectiveCat,
                Rarity.LEGENDARY,
                categoryPreview,
                entries,
                stonesTab,
                page,
                null,
                null,
                nextTab -> openStandaloneReforgeGuide(player, effectiveCat, nextTab, 0),
                nextPage -> openStandaloneReforgeGuide(player, effectiveCat, stonesTab, nextPage),
                () -> {
                    ItemCategory nextCat = switch (effectiveCat) {
                        case SWORD -> ItemCategory.BOW;
                        case BOW, SHORTBOW -> ItemCategory.CHESTPLATE;
                        case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> ItemCategory.NECKLACE;
                        default -> ItemCategory.SWORD;
                    };
                    openStandaloneReforgeGuide(player, nextCat, stonesTab, 0);
                }
        );
        gui.open(player);
    }

    private static ServerGui buildReforgeGuideGui(
            ServerPlayer player,
            SkyblockProfile profile,
            ItemCategory category,
            Rarity previewRarity,
            ItemStack previewItem,
            List<Reforge> entries,
            boolean stonesTab,
            int page,
            java.util.function.Consumer<ServerPlayer> backAction,
            String backLabel,
            java.util.function.Consumer<Boolean> onSwitchTab,
            java.util.function.IntConsumer onChangePage,
            Runnable onCycleCategory
    ) {
        int totalPages = HexReforgeLayout.totalPages(entries.size());
        int clampedPage = Math.clamp(page, 0, totalPages - 1);
        List<Reforge> pageItems = HexReforgeLayout.slicePage(entries, clampedPage);

        ServerGui gui = new ServerGui(6, Component.literal(
                "Reforge Guide " + SkyblockIcons.ARROW_RIGHT + (stonesTab ? " Reforge Stones" : " Basic Reforges")));
        gui.setSlot(19, previewItem);
        gui.setSlot(28, MenuIcons.withItemModel(MenuIcons.button(
                Items.PAPER,
                "⚑ Reforge Guide",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Inspect all Basic Reforges and", ChatFormatting.GRAY),
                        MenuIcons.plain("Reforge Stones for this gear type.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Basic Reforges: 500 Coins", ChatFormatting.GOLD),
                        MenuIcons.plain("Reforge Stones: Cost by Stone Rarity", ChatFormatting.AQUA)
                )
        ), "hypixel_skyblock:item/reforge_stones/refined_amber"));

        int[] slots = HexReforgeLayout.stoneSlotsForCount(pageItems.size());
        for (int i = 0; i < pageItems.size() && i < slots.length; i++) {
            Reforge reforge = pageItems.get(i);
            List<Component> lore = new ArrayList<>();
            if (reforge.isReforgeStone() && !reforge.getStoneFlavorLines().isEmpty()) {
                lore.addAll(reforge.getStoneFlavorLines());
                lore.add(Component.empty());
            }
            lore.addAll(HexReforgeLayout.buildAppliesHeaderLines(reforge, previewRarity, category));
            lore.addAll(HexReforgeLayout.buildStatLines(reforge, previewRarity, profile));
            if (!reforge.getBonusLoreLines().isEmpty()) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain(reforge.getBonusTitle(), ChatFormatting.BLUE));
                lore.addAll(reforge.getBonusLoreLines());
            }
            lore.add(Component.empty());
            if (reforge.isReforgeStone()) {
                Rarity stoneRarity = reforge.getStoneRarity() != null ? reforge.getStoneRarity() : Rarity.COMMON;
                lore.add(MenuIcons.line(
                        MenuIcons.text("Stone: ", ChatFormatting.GRAY),
                        MenuIcons.text(reforge.getStoneDisplayName(), stoneRarity.getColor())
                ));
                lore.add(MenuIcons.kv("Apply Cost", HexGemstoneLayout.formatCoins(reforge.getApplyCoinCost()), ChatFormatting.GOLD));
                if (reforge.getRequiredMiningLevel() > 0) {
                    boolean met = reforge.canBeAppliedBy(profile);
                    lore.add(MenuIcons.line(
                            MenuIcons.text("Requires Mining Skill " + reforge.getRequiredMiningLevel() + " ", ChatFormatting.GRAY),
                            MenuIcons.text(met ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                    met ? ChatFormatting.GREEN : ChatFormatting.RED)
                    ));
                }
            } else {
                lore.add(MenuIcons.kv("Basic Reforge Cost", HexGemstoneLayout.formatCoins(Reforge.BASIC_REFORGE_COIN_COST), ChatFormatting.GOLD));
            }

            ItemStack icon;
            if (reforge.isReforgeStone()) {
                Rarity stoneRarity = reforge.getStoneRarity() != null ? reforge.getStoneRarity() : Rarity.COMMON;
                icon = MenuIcons.button(
                        Items.PAPER,
                        MenuIcons.text(reforge.getDisplayName() + " (" + reforge.getStoneDisplayName() + ")", stoneRarity.getColor()),
                        lore,
                        reforge.hasStoneGlint()
                );
                if (reforge.getStoneItemModelId() != null) {
                    icon = MenuIcons.withItemModel(icon, reforge.getStoneItemModelId());
                }
            } else {
                icon = MenuIcons.button(Items.ANVIL, reforge.getDisplayName(), ChatFormatting.BLUE, lore);
            }
            gui.setSlot(slots[i], icon);
        }

        if (clampedPage > 0) {
            gui.setSlot(17, MenuIcons.texturedHead(
                    MenuIcons.TEX_PREV_PAGE,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage, ChatFormatting.DARK_GRAY))
            ), (p, s, a) -> onChangePage.accept(clampedPage - 1));
        }
        if (clampedPage + 1 < totalPages) {
            gui.setSlot(35, MenuIcons.texturedHead(
                    MenuIcons.TEX_NEXT_PAGE,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2), ChatFormatting.DARK_GRAY))
            ), (p, s, a) -> onChangePage.accept(clampedPage + 1));
        }

        if (backAction != null && backLabel != null) {
            gui.setSlot(45, MenuIcons.backButton(backLabel), (p, s, a) -> backAction.accept(p));
        }
        gui.setSlot(48, MenuIcons.button(
                stonesTab ? Items.ANVIL : Items.PAPER,
                stonesTab ? "Showing: Reforge Stones" : "Showing: Basic Reforges",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("Click to switch between Basic", ChatFormatting.GRAY),
                        MenuIcons.plain("Reforges and Reforge Stones.", ChatFormatting.GRAY)
                )
        ), (p, s, a) -> onSwitchTab.accept(!stonesTab));
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        if (onCycleCategory != null) {
            gui.setSlot(50, MenuIcons.button(
                    Items.COMPASS,
                    "Switch Gear Category",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.kv("Current", category.getDisplayName(), ChatFormatting.YELLOW),
                            Component.empty(),
                            MenuIcons.plain("Click to cycle category!", ChatFormatting.YELLOW)
                    )
            ), (p, s, a) -> onCycleCategory.run());
        }

        gui.fillEmpty(ServerGui.glassPaneFiller());
        return gui;
    }

    private static void openEnchantments(ServerPlayer player, HexSession session, boolean ultimateOnly, int page) {
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }

        List<Enchant> sorted = HexEnchantLayout.filterAndSort(
                def.item().getCategory(),
                def.data(),
                ultimateOnly,
                session.sortMode
        );
        boolean effectiveUltimate = ultimateOnly;
        if (sorted.isEmpty()) {
            List<Enchant> fallback = HexEnchantLayout.filterAndSort(
                    def.item().getCategory(),
                    def.data(),
                    !ultimateOnly,
                    session.sortMode
            );
            if (fallback.isEmpty()) {
                open(player, session);
                return;
            }
            sorted = fallback;
            effectiveUltimate = !ultimateOnly;
        }
        final boolean viewUltimate = effectiveUltimate;

        int totalPages = HexEnchantLayout.totalPages(sorted.size());
        int clampedPage = Math.clamp(page, 0, totalPages - 1);
        List<Enchant> pageItems = HexEnchantLayout.slicePage(sorted, clampedPage);

        ServerGui gui = new ServerGui(6, Component.literal("The Hex " + SkyblockIcons.ARROW_RIGHT + " Enchant Item"));
        attachInventorySelector(gui, session, (p, sess) -> openEnchantments(p, sess, viewUltimate, 0));

        gui.setSlot(19, stack.copy());
        gui.setSlot(28, enchantTableIndicator());

        for (int i = 0; i < pageItems.size() && i < SUB_GRID_SLOTS.length; i++) {
            Enchant enchant = pageItems.get(i);
            int currentLvl = def.data().getEnchantLevel(enchant);

            Component displayName = enchant.isUltimate()
                    ? MenuIcons.bold(enchant.getDisplayName(), ChatFormatting.LIGHT_PURPLE)
                    : MenuIcons.text(enchant.getDisplayName(), ChatFormatting.GREEN);

            List<Component> lore = new ArrayList<>(enchant.getDescriptionLines(1));
            lore.add(Component.empty());
            if (currentLvl <= 0) {
                lore.add(MenuIcons.plain("  " + enchant.getDisplayName() + " " + SkyblockIcons.CROSS, ChatFormatting.RED));
            } else if (enchant.isUltimate()) {
                lore.add(MenuIcons.line(
                        MenuIcons.text("  ", ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.bold(enchant.getDisplayName() + " " + Enchant.toRoman(currentLvl), ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.text(" " + SkyblockIcons.CHECK, ChatFormatting.GREEN)
                ));
            } else {
                lore.add(MenuIcons.plain(
                        "  " + enchant.getDisplayName() + " " + Enchant.toRoman(currentLvl) + " " + SkyblockIcons.CHECK,
                        ChatFormatting.GREEN
                ));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

            gui.setSlot(SUB_GRID_SLOTS[i], MenuIcons.button(
                    Items.ENCHANTED_BOOK,
                    displayName,
                    lore
            ), (p, s, a) -> openEnchantLevelSelect(p, session, enchant, viewUltimate, clampedPage));
        }

        // Pagination heads matching 371_the_hex_enchant_item.md (Slot 35) & 375 (Slot 17)
        if (clampedPage > 0) {
            gui.setSlot(17, MenuIcons.texturedHead(
                    MenuIcons.TEX_PREV_PAGE,
                    "Previous Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + clampedPage, ChatFormatting.DARK_GRAY))
            ), (p, s, a) -> openEnchantments(p, session, viewUltimate, clampedPage - 1));
        }
        if (clampedPage + 1 < totalPages) {
            gui.setSlot(35, MenuIcons.texturedHead(
                    MenuIcons.TEX_NEXT_PAGE,
                    "Next Page",
                    ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (clampedPage + 2), ChatFormatting.DARK_GRAY))
            ), (p, s, a) -> openEnchantments(p, session, viewUltimate, clampedPage + 1));
        }

        // Row 5 (slots 45 Go Back, 49 Close, 50 Experience Bottles, 51 Sort)
        addHexSubNavRow(gui, session);
        gui.setSlot(50, experienceBottlesButton());

        List<Component> sortLore = new ArrayList<>();
        sortLore.add(MenuIcons.plain("Change how Enchantments are sorted.", ChatFormatting.GRAY));
        sortLore.add(Component.empty());
        for (SortMode mode : SortMode.values()) {
            boolean selected = mode == session.sortMode;
            sortLore.add(MenuIcons.plain(
                    (selected ? SkyblockIcons.PLAY_TRIANGLE + " " : "  ") + mode.displayName(),
                    selected ? ChatFormatting.AQUA : ChatFormatting.GRAY
            ));
        }
        sortLore.add(Component.empty());
        sortLore.add(MenuIcons.plain("Click to switch sort!", ChatFormatting.YELLOW));

        gui.setSlot(51, MenuIcons.button(
                Items.HOPPER,
                "Sort",
                ChatFormatting.GREEN,
                sortLore
        ), (p, s, action) -> {
            session.sortMode = action == ServerGui.ClickAction.RIGHT
                    ? session.sortMode.previous()
                    : session.sortMode.next();
            openEnchantments(p, session, viewUltimate, 0);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openEnchantLevelSelect(
            ServerPlayer player,
            HexSession session,
            Enchant enchant,
            boolean ultimateOnly,
            int returnPage
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        if (!enchant.isApplicableTo(def.item().getCategory())) {
            openEnchantments(player, session, ultimateOnly, 0);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("Enchant Item " + SkyblockIcons.ARROW_RIGHT + " " + enchant.getDisplayName()));
        attachInventorySelector(gui, session, (p, sess) -> openEnchantLevelSelect(p, sess, enchant, ultimateOnly, 0));

        gui.setSlot(19, stack.copy());
        gui.setSlot(28, enchantTableIndicator());

        int currentLvl = def.data().getEnchantLevel(enchant);
        List<Enchant> activeConflicts = HexEnchantLayout.findActiveConflicts(enchant, def.data());
        int[] levelSlots = HexEnchantLayout.levelSlotsForMaxLevel(enchant.getMaxLevel());

        for (int i = 0; i < levelSlots.length; i++) {
            final int level = i + 1;
            Component bookName = enchant.isUltimate()
                    ? MenuIcons.bold(enchant.getDisplayName() + " " + Enchant.toRoman(level), ChatFormatting.LIGHT_PURPLE)
                    : MenuIcons.text(enchant.getDisplayName() + " " + Enchant.toRoman(level), ChatFormatting.BLUE);

            List<Component> lore = new ArrayList<>(enchant.getDescriptionLines(level));
            lore.add(Component.empty());

            if (currentLvl == level) {
                lore.add(MenuIcons.plain("This enchantment is already", ChatFormatting.GREEN));
                lore.add(MenuIcons.plain("present.", ChatFormatting.GREEN));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Click to remove!", ChatFormatting.YELLOW));
            } else if (currentLvl > level) {
                lore.add(MenuIcons.plain("Higher tier already present!", ChatFormatting.RED));
                if (profile.isFreeHexMode()) {
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
                    lore.add(MenuIcons.line(
                            MenuIcons.text("FREE ", ChatFormatting.GREEN),
                            MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                    ));
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain("Click to replace!", ChatFormatting.YELLOW));
                }
            } else {
                if (!activeConflicts.isEmpty()) {
                    lore.add(MenuIcons.plain("WARNING: This will remove", ChatFormatting.RED));
                    for (Enchant conflict : activeConflicts) {
                        int conflictLvl = def.data().getEnchantLevel(conflict);
                        String conflictLabel = conflict.getDisplayName() + " " + Enchant.toRoman(conflictLvl);
                        Component coloredConflict = conflict.isUltimate()
                                ? MenuIcons.bold(conflictLabel, ChatFormatting.LIGHT_PURPLE)
                                : MenuIcons.text(conflictLabel, ChatFormatting.BLUE);
                        lore.add(MenuIcons.line(coloredConflict, MenuIcons.text(".", ChatFormatting.RED)));
                    }
                    lore.add(Component.empty());
                }

                lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
                boolean canAfford = HexUpgradeRules.canApply(profile, HexAction.ENCHANT);
                if (profile.isFreeHexMode()) {
                    lore.add(MenuIcons.line(
                            MenuIcons.text("FREE ", ChatFormatting.GREEN),
                            MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                    ));
                } else {
                    double cost = HexUpgradeRules.getCost(profile, HexAction.ENCHANT);
                    lore.add(MenuIcons.line(
                            MenuIcons.text(String.format(Locale.ROOT, "%,.0f Coins ", cost), ChatFormatting.GOLD),
                            MenuIcons.text(canAfford ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                    canAfford ? ChatFormatting.GREEN : ChatFormatting.RED)
                    ));
                }
                lore.add(Component.empty());
                lore.add(MenuIcons.plain(
                        canAfford ? "Click to enchant!" : "Cannot afford!",
                        canAfford ? ChatFormatting.YELLOW : ChatFormatting.RED
                ));
            }

            gui.setSlot(levelSlots[i], MenuIcons.button(
                    Items.ENCHANTED_BOOK,
                    bookName,
                    lore
            ), (p, s, a) -> {
                if (currentLvl == level) {
                    updateStagedItem(p, session, d -> d.data().toBuilder().enchant(enchant, 0).build(),
                            SoundEvents.ENCHANTMENT_TABLE_USE);
                    openEnchantLevelSelect(p, session, enchant, ultimateOnly, returnPage);
                } else if (currentLvl > level) {
                    if (!profile.isFreeHexMode()) {
                        return;
                    }
                    updateStagedItem(p, session, d -> d.data().toBuilder().enchant(enchant, level).build(),
                            SoundEvents.ENCHANTMENT_TABLE_USE);
                    openEnchantLevelSelect(p, session, enchant, ultimateOnly, returnPage);
                } else {
                    if (!chargeOrWarn(p, profile, HexAction.ENCHANT)) {
                        return;
                    }
                    updateStagedItem(p, session, d -> {
                        ItemData.Builder builder = d.data().toBuilder();
                        for (Enchant conflict : HexEnchantLayout.findActiveConflicts(enchant, d.data())) {
                            builder.enchant(conflict, 0);
                        }
                        return builder.enchant(enchant, level).build();
                    }, SoundEvents.ENCHANTMENT_TABLE_USE);
                    openEnchantLevelSelect(p, session, enchant, ultimateOnly, returnPage);
                }
            });
        }

        // Row 5 (slots 45 Go Back to Enchant Item, 49 Close, 50 Experience Bottles; slot 51 stays filler per 383)
        gui.setSlot(45, MenuIcons.backButton("Enchant Item"),
                (p, s, a) -> openEnchantments(p, session, ultimateOnly, returnPage));
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        gui.setSlot(50, experienceBottlesButton());

        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openGemstones(ServerPlayer player, HexSession session) {
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        List<GemstoneSlot.GemstoneSlotType> slotTypes = def.item().getGemstoneSlotTypes();
        if (slotTypes.isEmpty()) {
            open(player, session);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("The Hex " + SkyblockIcons.ARROW_RIGHT + " Gemstones"));
        attachInventorySelector(gui, session, HexGui::openGemstones);
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.END_PORTAL_FRAME,
                "Apply Gemstones",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Apply ", ChatFormatting.GRAY),
                                MenuIcons.text("Gemstones ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("to the item to", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("increase its stats!", ChatFormatting.GRAY)
                )
        ));

        int[] positions = HexGemstoneLayout.slotPositions(slotTypes.size());
        for (int i = 0; i < positions.length && i < slotTypes.size(); i++) {
            final int gemIdx = i;
            GemstoneSlot.GemstoneSlotType slotType = slotTypes.get(i);
            ItemData.AppliedGemstone current = findAppliedGemstone(def, gemIdx, slotType);

            Component displayName = MenuIcons.text(
                    slotType.getSymbol() + " " + slotType.getDisplayName() + " Gemstone Slot",
                    slotType.getColor()
            );

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain("Edit the Gemstone that is applied in", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain("this slot.", ChatFormatting.GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Current Gemstone", ChatFormatting.GRAY));
            if (current != null) {
                lore.add(MenuIcons.plain(
                        current.type().getStat().getIcon() + " "
                                + current.quality().getDisplayName() + " "
                                + current.type().getDisplayName() + " Gemstone",
                        current.quality().getColor()
                ));
            } else {
                lore.add(MenuIcons.plain("None", ChatFormatting.DARK_GRAY));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

            ItemStack icon = current != null
                    ? gemstoneIconButton(current.type(), current.quality(), displayName, lore)
                    : MenuIcons.button(emptyPaneForSlot(slotType), displayName, lore);

            gui.setSlot(positions[i], icon, (p, s, action) -> {
                List<GemstoneType> accepted = HexGemstoneLayout.acceptedTypes(slotType);
                if (accepted.size() == 1) {
                    openGemstoneQualitySelect(p, session, gemIdx, accepted.getFirst(), false);
                } else if (!accepted.isEmpty()) {
                    openGemstoneTypeSelect(p, session, gemIdx);
                }
            });
        }

        addHexSubNavRow(gui, session);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openGemstoneTypeSelect(ServerPlayer player, HexSession session, int slotIndex) {
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        List<GemstoneSlot.GemstoneSlotType> slotTypes = def.item().getGemstoneSlotTypes();
        if (slotIndex < 0 || slotIndex >= slotTypes.size()) {
            openGemstones(player, session);
            return;
        }
        GemstoneSlot.GemstoneSlotType slotType = slotTypes.get(slotIndex);
        List<GemstoneType> accepted = HexGemstoneLayout.acceptedTypes(slotType);
        if (accepted.isEmpty()) {
            openGemstones(player, session);
            return;
        }
        if (accepted.size() == 1) {
            openGemstoneQualitySelect(player, session, slotIndex, accepted.getFirst(), false);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("Gemstones " + SkyblockIcons.ARROW_RIGHT + " " + slotType.getDisplayName()));
        attachInventorySelector(gui, session, HexGui::openGemstones);
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.END_PORTAL_FRAME,
                "Apply Gemstones",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Apply a ", ChatFormatting.GRAY),
                                MenuIcons.text(slotType.getSymbol() + " " + slotType.getDisplayName() + " Gemstone ", slotType.getColor()),
                                MenuIcons.text("to", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("the item to increase its stats!", ChatFormatting.GRAY)
                )
        ));

        ItemData.AppliedGemstone current = findAppliedGemstone(def, slotIndex, slotType);
        int[] positions = HexGemstoneLayout.typePositions(accepted.size());
        for (int i = 0; i < positions.length && i < accepted.size(); i++) {
            GemstoneType type = accepted.get(i);
            Component displayName = MenuIcons.text(
                    type.getStat().getIcon() + " " + type.getDisplayName() + " Gemstone",
                    type.getColor()
            );

            double minVal = Upgrade.getGemstoneStatValue(type, GemstoneQuality.ROUGH, def.effectiveRarity());
            double maxVal = Upgrade.getGemstoneStatValue(type, GemstoneQuality.PERFECT, def.effectiveRarity());
            String rangeText = "+" + MenuIcons.formatStatNumber(minVal)
                    + "-" + MenuIcons.formatStatNumber(maxVal)
                    + type.getStat().getIcon() + " " + type.getStat().getDisplayName();

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.line(
                    MenuIcons.text("Grants ", ChatFormatting.GRAY),
                    MenuIcons.text(rangeText, type.getStat().getColor()),
                    MenuIcons.text(" when", ChatFormatting.GRAY)
            ));
            lore.add(MenuIcons.plain("applied.", ChatFormatting.GRAY));
            if (current != null && current.type() == type) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Current Gemstone", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain(
                        type.getStat().getIcon() + " "
                                + current.quality().getDisplayName() + " "
                                + type.getDisplayName() + " Gemstone",
                        current.quality().getColor()
                ));
            } else if (current != null) {
                lore.add(Component.empty());
                lore.add(MenuIcons.line(
                        MenuIcons.text("This slot currently has a ", ChatFormatting.RED),
                        MenuIcons.text(current.type().getStat().getIcon() + " " + current.quality().getDisplayName(),
                                current.quality().getColor())
                ));
                lore.add(MenuIcons.line(
                        MenuIcons.text(current.type().getDisplayName() + " Gemstone ", current.quality().getColor()),
                        MenuIcons.text("applied!", ChatFormatting.RED)
                ));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

            GemstoneQuality iconQuality = (current != null && current.type() == type)
                    ? current.quality()
                    : GemstoneQuality.FINE;
            gui.setSlot(positions[i], gemstoneIconButton(type, iconQuality, displayName, lore),
                    (p, s, a) -> openGemstoneQualitySelect(p, session, slotIndex, type, true));
        }

        gui.setSlot(45, MenuIcons.backButton("Gemstones"), (p, s, a) -> openGemstones(p, session));
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static void openGemstoneQualitySelect(
            ServerPlayer player,
            HexSession session,
            int slotIndex,
            GemstoneType gemType,
            boolean fromTypePicker
    ) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            open(player, session);
            return;
        }
        List<GemstoneSlot.GemstoneSlotType> slotTypes = def.item().getGemstoneSlotTypes();
        if (slotIndex < 0 || slotIndex >= slotTypes.size()) {
            openGemstones(player, session);
            return;
        }
        GemstoneSlot.GemstoneSlotType slotType = slotTypes.get(slotIndex);
        if (!slotType.accepts(gemType)) {
            openGemstones(player, session);
            return;
        }

        ServerGui gui = new ServerGui(6, Component.literal("Gemstones " + SkyblockIcons.ARROW_RIGHT + " " + gemType.getDisplayName()));
        attachInventorySelector(gui, session, HexGui::openGemstones);
        gui.setSlot(19, stack.copy());
        gui.setSlot(28, MenuIcons.button(
                Items.END_PORTAL_FRAME,
                "Apply Gemstones",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Apply a ", ChatFormatting.GRAY),
                                MenuIcons.text(gemType.getStat().getIcon() + " " + gemType.getDisplayName() + " Gemstone ",
                                        gemType.getColor()),
                                MenuIcons.text("to the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("item to increase its stats!", ChatFormatting.GRAY)
                )
        ));

        ItemData.AppliedGemstone current = findAppliedGemstone(def, slotIndex, slotType);
        GemstoneQuality[] qualities = GemstoneQuality.values();
        for (int qIdx = 0; qIdx < qualities.length && qIdx < HexGemstoneLayout.QUALITY_SLOTS.length; qIdx++) {
            GemstoneQuality quality = qualities[qIdx];
            QualitySlotState state = HexGemstoneLayout.resolveQualityState(current, gemType, quality);
            String gemId = HexGemstoneLayout.gemstoneItemId(gemType, quality);
            SkyblockItem gemItem = gemId != null ? ItemRegistry.get(gemId) : null;

            Component displayName = MenuIcons.text(
                    gemType.getStat().getIcon() + " " + quality.getDisplayName() + " " + gemType.getDisplayName() + " Gemstone",
                    quality.getColor()
            );

            List<Component> lore = new ArrayList<>(
                    gemItem != null ? gemItem.getExtraLore(gemItem.createDefaultData()) : fallbackGemLore(gemType)
            );
            lore.add(Component.empty());
            lore.add(MenuIcons.bold(quality.getRarity().getDisplayName() + " GEMSTONE", quality.getColor()));
            lore.add(Component.literal("-----------------").setStyle(
                    Style.EMPTY.withItalic(false).withColor(ChatFormatting.DARK_GRAY).withStrikethrough(true)
            ));
            lore.addAll(HexGemstoneLayout.buildGrantsLines(
                    gemType, quality, def.effectiveRarity(), state == QualitySlotState.APPLIED
            ));
            lore.add(Component.empty());

            if (state == QualitySlotState.APPLIED) {
                lore.add(MenuIcons.plain("Cost to Remove", ChatFormatting.GRAY));
                if (profile.isFreeHexMode()) {
                    lore.add(MenuIcons.line(
                            MenuIcons.text("FREE ", ChatFormatting.GREEN),
                            MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                    ));
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain("Click to remove!", ChatFormatting.YELLOW));
                } else {
                    double removeCost = HexGemstoneLayout.removalCoinCost(profile, quality);
                    boolean canRemove = HexGemstoneLayout.canRemove(profile, quality);
                    lore.add(MenuIcons.line(
                            MenuIcons.text(HexGemstoneLayout.formatCoins(removeCost) + " ", ChatFormatting.GOLD),
                            MenuIcons.text(canRemove ? SkyblockIcons.CHECK : SkyblockIcons.CROSS,
                                    canRemove ? ChatFormatting.GREEN : ChatFormatting.RED)
                    ));
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain(
                            canRemove ? "Click to remove!" : "Cannot afford!",
                            canRemove ? ChatFormatting.YELLOW : ChatFormatting.RED
                    ));
                }
            } else {
                boolean hasGem = !profile.isFreeHexMode() && hasGemstoneInInventory(player, gemId);
                lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
                if (profile.isFreeHexMode()) {
                    lore.add(MenuIcons.line(
                            MenuIcons.text("FREE ", ChatFormatting.GREEN),
                            MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                    ));
                } else if (hasGem) {
                    lore.add(MenuIcons.line(
                            MenuIcons.text(gemType.getStat().getIcon() + " " + quality.getDisplayName() + " "
                                    + gemType.getDisplayName() + " Gemstone ", quality.getColor()),
                            MenuIcons.text(SkyblockIcons.CHECK, ChatFormatting.GREEN)
                    ));
                } else {
                    lore.add(MenuIcons.line(
                            MenuIcons.text(gemType.getStat().getIcon() + " " + quality.getDisplayName() + " "
                                    + gemType.getDisplayName() + " Gemstone ", quality.getColor()),
                            MenuIcons.text(SkyblockIcons.CROSS, ChatFormatting.RED)
                    ));
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain("Bazaar Price", ChatFormatting.GRAY));
                    lore.add(MenuIcons.plain(
                            HexGemstoneLayout.formatCoins(HexGemstoneLayout.bazaarCoinCost(profile, quality)),
                            ChatFormatting.GOLD
                    ));
                    lore.add(Component.empty());
                    lore.add(italicGray("You are missing some of the cost,"));
                    lore.add(italicGray("but you can buy it from the Bazaar!"));
                }

                lore.add(Component.empty());
                if (state == QualitySlotState.BLOCKED_BY_OTHER) {
                    lore.addAll(HexGemstoneLayout.buildBlockedWarningLines(current));
                } else if (profile.isFreeHexMode() || hasGem) {
                    lore.add(MenuIcons.plain("Click to apply!", ChatFormatting.YELLOW));
                } else if (HexGemstoneLayout.canBuyFromBazaar(profile, quality)) {
                    lore.add(MenuIcons.plain("Click to buy on the Bazaar!", ChatFormatting.YELLOW));
                } else {
                    lore.add(MenuIcons.plain("Cannot afford!", ChatFormatting.RED));
                }
            }

            ItemStack icon = state == QualitySlotState.BLOCKED_BY_OTHER
                    ? MenuIcons.button(Items.DYE.gray(), displayName, lore)
                    : gemstoneIconButton(gemType, quality, displayName, lore);

            gui.setSlot(HexGemstoneLayout.QUALITY_SLOTS[qIdx], icon, (p, s, action) -> {
                if (state == QualitySlotState.APPLIED) {
                    if (!HexGemstoneLayout.tryChargeRemoval(profile, quality)) {
                        p.sendSystemMessage(MenuIcons.plain(
                                "Not enough coins! Need " + HexGemstoneLayout.formatCoins(
                                        HexGemstoneLayout.removalCoinCost(profile, quality)) + ".",
                                ChatFormatting.RED
                        ));
                        MenuIcons.playErrorSound(p);
                        return;
                    }
                    updateStagedItem(p, session, d -> d.data().toBuilder().gemstone(slotIndex, null, null).build(),
                            SoundEvents.ANVIL_USE);
                    if (!profile.isFreeHexMode()) {
                        giveGemstoneToInventory(p, gemId);
                    }
                    openGemstoneQualitySelect(p, session, slotIndex, gemType, fromTypePicker);
                } else if (state == QualitySlotState.BLOCKED_BY_OTHER) {
                    MenuIcons.playErrorSound(p);
                } else {
                    if (profile.isFreeHexMode() || consumeGemstoneFromInventory(p, gemId)) {
                        updateStagedItem(p, session, d -> d.data().toBuilder().gemstone(slotIndex, gemType, quality).build(),
                                SoundEvents.ANVIL_USE);
                        openGemstoneQualitySelect(p, session, slotIndex, gemType, fromTypePicker);
                    } else if (HexGemstoneLayout.tryChargeBazaar(profile, quality)) {
                        updateStagedItem(p, session, d -> d.data().toBuilder().gemstone(slotIndex, gemType, quality).build(),
                                SoundEvents.ANVIL_USE);
                        openGemstoneQualitySelect(p, session, slotIndex, gemType, fromTypePicker);
                    } else {
                        p.sendSystemMessage(MenuIcons.plain(
                                "Not enough coins! Need " + HexGemstoneLayout.formatCoins(
                                        HexGemstoneLayout.bazaarCoinCost(profile, quality)) + ".",
                                ChatFormatting.RED
                        ));
                        MenuIcons.playErrorSound(p);
                    }
                }
            });
        }

        gui.setSlot(45,
                fromTypePicker ? MenuIcons.backButton(slotType.getDisplayName()) : MenuIcons.backButton("Gemstones"),
                (p, s, a) -> {
                    if (fromTypePicker) {
                        openGemstoneTypeSelect(p, session, slotIndex);
                    } else {
                        openGemstones(p, session);
                    }
                });
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
        gui.fillEmpty(ServerGui.glassPaneFiller());
        openHexScreen(player, session, gui);
    }

    private static ItemStack enchantTableIndicator() {
        return MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "Enchant Item",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Add and remove enchantments from", ChatFormatting.GRAY),
                        MenuIcons.plain("the item in the slot above!", ChatFormatting.GRAY)
                )
        );
    }

    private static ItemStack experienceBottlesButton() {
        return MenuIcons.button(
                Items.EXPERIENCE_BOTTLE,
                "Experience Bottles",
                ChatFormatting.DARK_AQUA,
                List.of(
                        MenuIcons.plain("Missing experience?", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("Simple! Just consume the ", ChatFormatting.GRAY),
                                MenuIcons.text("Experience", ChatFormatting.DARK_AQUA)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Bottles ", ChatFormatting.DARK_AQUA),
                                MenuIcons.text("from your inventories", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("directly or purchase some at the", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("current ", ChatFormatting.GRAY),
                                MenuIcons.text("Bazaar ", ChatFormatting.GOLD),
                                MenuIcons.text("price!", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to view!", ChatFormatting.YELLOW)
                )
        );
    }

    private static ItemStack emptyHexBorderPane() {
        Component obfuscated = obfuscatedHexTitle();
        return MenuIcons.button(
                Items.STAINED_GLASS_PANE.gray(),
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

    private static ItemStack activeHexBorderPane(ItemStack targetStack, List<Component> summaryLines) {
        Component obfuscated = obfuscatedHexTitle();
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.line(
                MenuIcons.text("Upgrade your ", ChatFormatting.GRAY),
                targetStack.getHoverName().copy()
        ));
        lore.add(MenuIcons.plain("with a variety of bells and", ChatFormatting.GRAY));
        lore.add(MenuIcons.plain("whistles, all in one place!", ChatFormatting.GRAY));
        if (!summaryLines.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(summaryLines);
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("The Hex - Your one-stop shop for", ChatFormatting.DARK_GRAY));
        lore.add(MenuIcons.plain("personal refinement!", ChatFormatting.DARK_GRAY));
        lore.add(obfuscated);
        return MenuIcons.button(Items.STAINED_GLASS_PANE.purple(), obfuscated, lore);
    }

    private static Component obfuscatedHexTitle() {
        return Component.literal("Give your time to The Hex!")
                .setStyle(Style.EMPTY.withItalic(false).withObfuscated(true).withColor(ChatFormatting.LIGHT_PURPLE));
    }

    private static Component buildGemstoneSummaryLine(ItemDef def) {
        MutableComponent gemLine = MenuIcons.text("  Gemstones: ", ChatFormatting.GRAY);
        List<GemstoneSlot> slots = def.resolvedGemstoneSlots();
        for (int i = 0; i < slots.size(); i++) {
            GemstoneSlot slot = slots.get(i);
            if (i > 0) {
                gemLine.append(MenuIcons.text(" ", ChatFormatting.DARK_GRAY));
            }
            ChatFormatting bracketColor = slot.isPopulated() ? slot.quality().getColor() : ChatFormatting.DARK_GRAY;
            ChatFormatting innerColor = slot.isPopulated() ? slot.appliedType().getColor() : ChatFormatting.GRAY;
            gemLine.append(MenuIcons.text("[", bracketColor))
                    .append(MenuIcons.text(slot.slotType().getSymbol(), innerColor))
                    .append(MenuIcons.text("]", bracketColor));
        }
        return gemLine;
    }

    private static void addHexSubNavRow(ServerGui gui, HexSession session) {
        gui.setSlot(45, MenuIcons.backButton("The Hex"), (p, s, a) -> open(p, session));
        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());
    }

    @FunctionalInterface
    private interface HexSessionOpener {
        void open(ServerPlayer player, HexSession session);
    }

    @FunctionalInterface
    private interface DataUpdater {
        ItemData apply(ItemDef def);
    }

    private static void openHexScreen(ServerPlayer player, HexSession session, ServerGui gui) {
        gui.setCloseHandler(p -> onHexClosed(p, session));
        session.transitioning = true;
        try {
            gui.open(player);
        } finally {
            session.transitioning = false;
        }
    }

    private static void onHexClosed(ServerPlayer player, HexSession expected) {
        if (expected.transitioning) {
            return;
        }
        if (SESSIONS.remove(player.getUUID(), expected)) {
            returnItemToPlayer(player, expected);
        }
    }

    private static void attachInventorySelector(ServerGui gui, HexSession session, HexSessionOpener opener) {
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) -> {
            if (stageFromInventory(p, session, invIndex)) {
                opener.open(p, session);
            }
        });
    }

    private static boolean stageFromInventory(ServerPlayer player, HexSession session, int invIndex) {
        if (invIndex < 0
                || invIndex >= player.getInventory().getContainerSize()
                || invIndex == SkyblockMenuItem.HOTBAR_SLOT) {
            return false;
        }
        ItemStack clicked = player.getInventory().getItem(invIndex);
        if (clicked.isEmpty() || ItemRegistry.resolve(clicked) == null) {
            return false;
        }
        ItemStack taken = clicked.copy();
        ItemLoreBuilder.syncRequirementLore(taken, ProfileManager.getProfile(player));
        player.getInventory().setItem(invIndex, ItemStack.EMPTY);
        if (!session.stagedItem.isEmpty()) {
            returnItemToPlayer(player, session);
        }
        session.stagedItem = taken;
        session.returnSlot = invIndex;
        player.getInventory().setChanged();
        StatPipeline.invalidate(player.getUUID());
        return true;
    }

    private static void returnItemToPlayer(ServerPlayer player, HexSession session) {
        if (session == null || session.stagedItem.isEmpty()) {
            return;
        }
        ItemStack toReturn = session.stagedItem;
        int preferredSlot = session.returnSlot;
        session.stagedItem = ItemStack.EMPTY;
        session.returnSlot = -1;

        if (preferredSlot >= 0
                && preferredSlot < player.getInventory().getContainerSize()
                && preferredSlot != SkyblockMenuItem.HOTBAR_SLOT
                && player.getInventory().getItem(preferredSlot).isEmpty()) {
            player.getInventory().setItem(preferredSlot, toReturn);
        } else if (!player.getInventory().add(toReturn)) {
            player.drop(toReturn, false);
        }
        player.getInventory().setChanged();
        StatPipeline.invalidate(player.getUUID());
    }

    private static void updateStagedItem(
            ServerPlayer player,
            HexSession session,
            DataUpdater updater,
            SoundEvent sound
    ) {
        ItemStack stack = session.stagedItem;
        ItemDef def = ItemRegistry.resolve(stack);
        if (def == null) {
            return;
        }
        def.item().rebuildItemStack(stack, updater.apply(def), ProfileManager.getProfile(player));
        StatPipeline.invalidate(player.getUUID());
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                sound,
                SoundSource.PLAYERS,
                0.6f, 1.2f
        );
    }

    private static boolean chargeOrWarn(ServerPlayer player, SkyblockProfile profile, HexAction action) {
        if (HexUpgradeRules.tryCharge(profile, action)) {
            return true;
        }
        player.sendSystemMessage(MenuIcons.plain(
                String.format(Locale.ROOT, "Not enough coins! Need %,.0f Coins.", action.coinCost()),
                ChatFormatting.RED
        ));
        return false;
    }

    private static Component costLine(SkyblockProfile profile, HexAction action) {
        double cost = HexUpgradeRules.getCost(profile, action);
        if (cost <= 0.0) {
            return MenuIcons.kv("Cost", "FREE", ChatFormatting.GREEN);
        }
        return MenuIcons.kv("Cost", String.format(Locale.ROOT, "%,.0f Coins", cost), ChatFormatting.GOLD);
    }

    private static ItemData.AppliedGemstone findAppliedGemstone(
            ItemDef def,
            int slotIndex,
            GemstoneSlot.GemstoneSlotType slotType
    ) {
        return def.data().gemstones().stream()
                .filter(g -> g.slotIndex() == slotIndex && slotType.accepts(g.type()))
                .findFirst()
                .orElse(null);
    }

    private static ItemStack gemstoneIconButton(
            GemstoneType type,
            GemstoneQuality quality,
            Component displayName,
            List<Component> lore
    ) {
        String gemId = HexGemstoneLayout.gemstoneItemId(type, quality);
        SkyblockItem gemItem = gemId != null ? ItemRegistry.get(gemId) : null;
        ItemStack stack = MenuIcons.button(
                Items.PAPER,
                displayName,
                lore,
                quality == GemstoneQuality.PERFECT
        );
        if (gemItem != null && gemItem.getItemModelId() != null) {
            return MenuIcons.withItemModel(stack, gemItem.getItemModelId());
        }
        return stack;
    }

    private static Item emptyPaneForSlot(GemstoneSlot.GemstoneSlotType slotType) {
        return switch (slotType) {
            case RUBY, COMBAT -> Items.STAINED_GLASS_PANE.red();
            case SAPPHIRE -> Items.STAINED_GLASS_PANE.lightBlue();
            case AMETHYST -> Items.STAINED_GLASS_PANE.purple();
            case JASPER, OFFENSIVE -> Items.STAINED_GLASS_PANE.magenta();
            case ONYX -> Items.STAINED_GLASS_PANE.gray();
            case DEFENSIVE -> Items.STAINED_GLASS_PANE.lime();
            case OPAL, UNIVERSAL -> Items.STAINED_GLASS_PANE.white();
        };
    }

    private static List<Component> fallbackGemLore(GemstoneType type) {
        return List.of(
                MenuIcons.plain("Collection Item", ChatFormatting.DARK_GRAY),
                Component.empty(),
                MenuIcons.line(
                        MenuIcons.text("Grants extra ", ChatFormatting.GRAY),
                        MenuIcons.text(type.getStat().getIcon() + " " + type.getStat().getDisplayName(), type.getStat().getColor()),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )
        );
    }

    private static Component italicGray(String text) {
        return Component.literal(text).setStyle(
                Style.EMPTY.withItalic(true).withColor(ChatFormatting.DARK_GRAY)
        );
    }

    private static int findItemInInventory(ServerPlayer player, String itemId) {
        if (player == null || itemId == null) {
            return -1;
        }
        for (int i = 0; i < 36; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack invStack = player.getInventory().getItem(i);
            if (!invStack.isEmpty() && itemId.equals(ItemRegistry.resolveItemId(invStack))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean hasItemInInventory(ServerPlayer player, String itemId) {
        return findItemInInventory(player, itemId) >= 0;
    }

    private static boolean consumeItemFromInventory(ServerPlayer player, String itemId) {
        int slot = findItemInInventory(player, itemId);
        if (slot < 0) {
            return false;
        }
        ItemStack invStack = player.getInventory().getItem(slot);
        invStack.shrink(1);
        if (invStack.isEmpty()) {
            player.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        player.getInventory().setChanged();
        return true;
    }

    private static boolean hasGemstoneInInventory(ServerPlayer player, String gemId) {
        return hasItemInInventory(player, gemId);
    }

    private static boolean consumeGemstoneFromInventory(ServerPlayer player, String gemId) {
        return consumeItemFromInventory(player, gemId);
    }

    private static void giveGemstoneToInventory(ServerPlayer player, String gemId) {
        if (player == null || gemId == null) {
            return;
        }
        SkyblockItem gemItem = ItemRegistry.get(gemId);
        if (gemItem == null) {
            return;
        }
        ItemStack returned = gemItem.createItemStack();
        if (!player.getInventory().add(returned)) {
            player.drop(returned, false);
        }
        player.getInventory().setChanged();
    }
}
