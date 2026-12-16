package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * 1:1 Hypixel SkyBlock Booster Cookie menu (6x9, {@code reference/guis/301_booster_cookie.md}
 * and {@code reference/guis/302_booster_cookie.md}) with live item selling &amp; buyback via
 * {@link ShopSellSupport}.
 */
public final class BoosterCookieGui {

    public static final int SLOT_BITS = 11;
    public static final int SLOT_BOOSTER_COOKIE = 13;
    public static final int SLOT_FAME_RANK = 15;

    public static final int SLOT_THE_HEX = 28;
    public static final int SLOT_ENCHANTING_TABLE = 29;
    public static final int SLOT_ANVIL = 30;
    public static final int SLOT_TOGGLE_POTIONS = 32;
    public static final int SLOT_AUCTION_HOUSE = 33;
    public static final int SLOT_BAZAAR = 34;

    public static final int SLOT_GO_BACK = 48;
    public static final int SLOT_SELL_ITEM = 49;
    public static final int SLOT_SKYBLOCK_GEMS = 50;

    private BoosterCookieGui() {
    }

    public static void open(ServerPlayer player) {
        open(player, false);
    }

    public static void open(ServerPlayer player, boolean fromSkyblockMenu) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        boolean sandbox = profile.isSandboxMode();

        ServerGui gui = new ServerGui(6, Component.literal("Booster Cookie"));

        // Row 1: Bits (11), Booster Cookie (13), Fame Rank (15)
        gui.setSlot(SLOT_BITS, MenuIcons.button(
                Items.DIAMOND,
                MenuIcons.text("Bits", ChatFormatting.AQUA),
                List.of(
                        MenuIcons.plain("Bits are earned from booster", ChatFormatting.GRAY),
                        MenuIcons.plain("cookies and spent in the community", ChatFormatting.GRAY),
                        MenuIcons.plain("shop for unique items.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Bits Purse", "0", ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Bits Available: ", ChatFormatting.GRAY),
                                MenuIcons.text("0", ChatFormatting.AQUA),
                                MenuIcons.text("/0", ChatFormatting.DARK_AQUA)
                        ),
                        MenuIcons.plain("Eligible to farm while you have", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("the cookie buff.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Bits Multiplier", "1x", ChatFormatting.AQUA),
                        MenuIcons.line(
                                MenuIcons.text("Per ", ChatFormatting.GRAY),
                                MenuIcons.text("Cookie", ChatFormatting.GOLD),
                                MenuIcons.text(": ", ChatFormatting.GRAY),
                                MenuIcons.text("+4,800 bits ", ChatFormatting.AQUA),
                                MenuIcons.text("available", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Your Fame Rank's bit multiplier", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("applies on the bits from every", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("cookie you've ever eaten!", ChatFormatting.DARK_GRAY)
                ),
                true
        ));

        gui.setSlot(SLOT_BOOSTER_COOKIE, buildBoosterCookieIcon(sandbox));

        gui.setSlot(SLOT_FAME_RANK, MenuIcons.button(
                Items.GOLDEN_HELMET,
                MenuIcons.text("Fame Rank", ChatFormatting.YELLOW),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Earn fame by ", ChatFormatting.GRAY),
                                MenuIcons.text("contributing to city", ChatFormatting.GOLD)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("projects ", ChatFormatting.GOLD),
                                MenuIcons.text("and spending ", ChatFormatting.GRAY),
                                MenuIcons.text("Bits ", ChatFormatting.AQUA),
                                MenuIcons.text("& ", ChatFormatting.GRAY),
                                MenuIcons.text("Gems", ChatFormatting.GREEN)
                        ),
                        MenuIcons.plain("with Elizabeth.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Your rank", "New Player", ChatFormatting.GRAY),
                        MenuIcons.kv("Bits Multiplier", "1x", ChatFormatting.AQUA),
                        MenuIcons.kv("Election Votes", "1", ChatFormatting.GREEN),
                        MenuIcons.plain("The election is run every SkyBlock", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("year.", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.kv("Your total", "0 Fame", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.kv("Next rank", "Settler", ChatFormatting.WHITE),
                        MenuIcons.skyblockBar(0.0, 20, ChatFormatting.GOLD, ChatFormatting.WHITE,
                                MenuIcons.line(
                                        MenuIcons.text("0", ChatFormatting.YELLOW),
                                        MenuIcons.text("/", ChatFormatting.GOLD),
                                        MenuIcons.text("20k", ChatFormatting.YELLOW)
                                )),
                        Component.empty(),
                        MenuIcons.plain("You earn 1 fame per bit and", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("200 per gem spent in the", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("community shop.", ChatFormatting.DARK_GRAY)
                ),
                true
        ));

        // Row 3: The Hex (28), Enchantment Table (29), Anvil (30),
        // Toggle Potion Effects (32), Auction House (33), Bazaar (34)
        gui.setSlot(SLOT_THE_HEX, MenuIcons.texturedHead(
                MenuIcons.TEX_THE_HEX,
                "The Hex",
                ChatFormatting.LIGHT_PURPLE,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Access ", ChatFormatting.GRAY),
                                MenuIcons.text("The Hex ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("from anywhere in", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /hex", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            MenuIcons.playClickSound(p);
            HexGui.openEmpty(p);
        });

        gui.setSlot(SLOT_ENCHANTING_TABLE, MenuIcons.button(
                Items.ENCHANTING_TABLE,
                "Enchantment Table",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Access an Enchantment Table from", ChatFormatting.GRAY),
                        MenuIcons.plain("anywhere in SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("This portable table remembers the", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("highest ", ChatFormatting.GRAY),
                                MenuIcons.text("bookshelf power ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("you've seen!", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /enchantingtable", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> notifyComingSoon(p, "Enchantment Table"));

        gui.setSlot(SLOT_ANVIL, MenuIcons.button(
                Items.ANVIL,
                "Anvil",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Access an Anvil from anywhere in", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /anvil", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> notifyComingSoon(p, "Anvil"));

        gui.setSlot(SLOT_TOGGLE_POTIONS, MenuIcons.button(
                Items.POTION,
                "Toggle Potion Effects",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Choose which of your potion effects", ChatFormatting.GRAY),
                        MenuIcons.plain("are applied to you.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> {
            SkyblockProfile latest = ProfileManager.getProfile(p);
            if (!latest.isSandboxMode()) {
                MenuIcons.playErrorSound(p);
                p.sendSystemMessage(MenuIcons.plain(
                        "You need an active Booster Cookie to toggle potion effects!", ChatFormatting.RED));
                return;
            }
            MenuIcons.playClickSound(p);
            TogglePotionEffectsGui.open(p, 0, TogglePotionEffectsGui.ReturnTarget.BOOSTER_COOKIE, fromSkyblockMenu);
        });

        gui.setSlot(SLOT_AUCTION_HOUSE, MenuIcons.button(
                Items.GOLDEN_HORSE_ARMOR,
                "Auction House",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Access the Auction House menu from", ChatFormatting.GRAY),
                        MenuIcons.plain("anywhere in SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /auctions", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> notifyComingSoon(p, "Auction House"));

        gui.setSlot(SLOT_BAZAAR, MenuIcons.texturedHead(
                MenuIcons.TEX_BAZAAR,
                "Bazaar",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Access the Bazaar from anywhere in", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /bazaar", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> notifyComingSoon(p, "Bazaar"));

        // Row 5: Go Back (48, only when opened from SkyBlock Menu), Sell Item (49), SkyBlock Gems (50)
        if (fromSkyblockMenu) {
            gui.setSlot(SLOT_GO_BACK, MenuIcons.backButton("SkyBlock Menu"), (p, slot, action) -> {
                MenuIcons.playClickSound(p);
                SkyblockMenuGui.open(p);
            });
        }

        ShopSellSupport.attach(gui, player, SLOT_SELL_ITEM, p -> open(p, fromSkyblockMenu));

        gui.setSlot(SLOT_SKYBLOCK_GEMS, MenuIcons.button(
                Items.EMERALD,
                MenuIcons.text("SkyBlock Gems", ChatFormatting.GREEN),
                List.of(
                        MenuIcons.plain("Use SkyBlock Gems to purchase:", ChatFormatting.GRAY),
                        MenuIcons.line(MenuIcons.text(" - ", ChatFormatting.GRAY), MenuIcons.text("Booster Cookies", ChatFormatting.GOLD)),
                        MenuIcons.line(MenuIcons.text(" - ", ChatFormatting.GRAY), MenuIcons.text("Fire Sales", ChatFormatting.RED)),
                        MenuIcons.line(MenuIcons.text(" - ", ChatFormatting.GRAY), MenuIcons.text("Taylor's Cosmetics", ChatFormatting.AQUA)),
                        MenuIcons.line(MenuIcons.text(" - ", ChatFormatting.GRAY), MenuIcons.text("SkyMart Barn & Greenhouse Skins", ChatFormatting.GREEN)),
                        MenuIcons.line(MenuIcons.text(" - ", ChatFormatting.GRAY), MenuIcons.text("Account & Profile Upgrades", ChatFormatting.LIGHT_PURPLE)),
                        Component.empty(),
                        MenuIcons.kv("You have", "0 Gems", ChatFormatting.GREEN)
                ),
                true
        ));

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static ItemStack buildBoosterCookieIcon(boolean sandbox) {
        String bullet = SkyblockIcons.TRIANGLE_BULLET + " ";
        return MenuIcons.button(
                Items.COOKIE,
                MenuIcons.text("Booster Cookie", ChatFormatting.GOLD),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Acquire Booster Cookies from the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Community Center ", ChatFormatting.AQUA),
                                MenuIcons.text("in the ", ChatFormatting.GRAY),
                                MenuIcons.text("Hub", ChatFormatting.GREEN),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Cookie Buff:", ChatFormatting.LIGHT_PURPLE),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Ability to gain ", ChatFormatting.GRAY),
                                MenuIcons.text("Bits", ChatFormatting.AQUA),
                                MenuIcons.text("!", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("+25" + SkyblockIcons.WISDOM + " ", ChatFormatting.DARK_AQUA),
                                MenuIcons.text("on all ", ChatFormatting.GRAY),
                                MenuIcons.text("Wisdom ", ChatFormatting.DARK_AQUA),
                                MenuIcons.text("stats", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("+10" + SkyblockIcons.MAGIC_FIND + " ", ChatFormatting.AQUA),
                                MenuIcons.text("Magic Find", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Keep ", ChatFormatting.GRAY),
                                MenuIcons.text("coins ", ChatFormatting.GOLD),
                                MenuIcons.text("on death", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Permafly ", ChatFormatting.YELLOW),
                                MenuIcons.text("on private islands and gardens", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Quick access to some menus using their", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("respective commands:", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("  /ah", ChatFormatting.GOLD), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/bazaar", ChatFormatting.GOLD), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/bank", ChatFormatting.GREEN), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/accessorybag", ChatFormatting.GOLD), MenuIcons.text(",", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("  /fishingbag", ChatFormatting.AQUA), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/timepocket", ChatFormatting.LIGHT_PURPLE), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/anvil", ChatFormatting.WHITE), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/hex", ChatFormatting.LIGHT_PURPLE), MenuIcons.text(",", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("  /etable", ChatFormatting.AQUA), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/potionbag", ChatFormatting.LIGHT_PURPLE), MenuIcons.text(", ", ChatFormatting.GRAY),
                                MenuIcons.text("/quiver", ChatFormatting.YELLOW), MenuIcons.text(",", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("  /compactor", ChatFormatting.RED), MenuIcons.text(", and ", ChatFormatting.GRAY),
                                MenuIcons.text("/deletor", ChatFormatting.RED)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Sell items directly to the trades and cookie menu", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("AFK ", ChatFormatting.GRAY),
                                MenuIcons.text("immunity ", ChatFormatting.GREEN),
                                MenuIcons.text("on your island and garden", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Toggle specific ", ChatFormatting.GRAY),
                                MenuIcons.text("potion effects", ChatFormatting.LIGHT_PURPLE)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Link your items in chat using ", ChatFormatting.GRAY),
                                MenuIcons.text("/show", ChatFormatting.YELLOW)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Insta-sell your Material stash to the ", ChatFormatting.GRAY),
                                MenuIcons.text("Bazaar", ChatFormatting.GOLD)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Increases ", ChatFormatting.GRAY),
                                MenuIcons.text("Chocolate Factory ", ChatFormatting.GOLD),
                                MenuIcons.text("production by ", ChatFormatting.GRAY),
                                MenuIcons.text("+0.25x", ChatFormatting.GOLD)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Allows consuming ", ChatFormatting.GRAY),
                                MenuIcons.text("Mixins ", ChatFormatting.BLUE),
                                MenuIcons.text("directly from your inventory", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text(bullet, ChatFormatting.DARK_GRAY),
                                MenuIcons.text("Call ", ChatFormatting.GRAY),
                                MenuIcons.text("Abiphone Contacts ", ChatFormatting.DARK_AQUA),
                                MenuIcons.text("with ", ChatFormatting.GRAY),
                                MenuIcons.text("/call", ChatFormatting.AQUA)
                        ),
                        Component.empty(),
                        sandbox
                                ? MenuIcons.kv("Duration", "Unlimited", ChatFormatting.GREEN)
                                : MenuIcons.kv("Duration", "Not active!", ChatFormatting.RED),
                        MenuIcons.plain("Farm bits from playing with the", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("Cookie Buff active and completing", ChatFormatting.DARK_GRAY),
                        MenuIcons.plain("specific tasks.", ChatFormatting.DARK_GRAY)
                ),
                sandbox
        );
    }

    private static void notifyComingSoon(ServerPlayer player, String featureName) {
        MenuIcons.playErrorSound(player);
        player.sendSystemMessage(MenuIcons.plain(featureName + " is coming soon!", ChatFormatting.RED));
    }
}
