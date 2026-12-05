package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.world.IslandId;
import catgirlclaude.slayersim.world.WarpManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1:1 Hypixel SkyBlock "Fast Travel" GUI (6x9, {@code reference/guis/276_fast_travel.md})
 * and sub-warp menus for Hub ({@code 278_hub_warps.md}), The End ({@code 284_the_end_warps.md}),
 * and Crimson Isle ({@code 281_crimson_isle_warps.md}).
 */
public final class WarpGui {

    private static final Map<UUID, Boolean> ADVANCED_MODE = new ConcurrentHashMap<>();

    private WarpGui() {
    }

    public static void open(ServerPlayer player) {
        boolean advanced = ADVANCED_MODE.getOrDefault(player.getUUID(), false);
        IslandId currentIsland = IslandId.fromDimension(player.level().dimension());
        ServerGui gui = new ServerGui(6, Component.literal("Fast Travel"));

        // Row 1 (slots 10..16): Private Island, SkyBlock Hub, Dungeon Hub, The Barn, The Park, Moonglade Marsh, Torrhus Canyon
        boolean onPrivate = currentIsland == IslandId.PRIVATE_ISLAND;
        gui.setSlot(10, MenuIcons.texturedHead(
                MenuIcons.TEX_FAST_TRAVEL,
                "Private Island",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("/warp home", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Your very own chunk of SkyBlock. Nice", ChatFormatting.GRAY),
                        MenuIcons.plain("housing for your minions.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(onPrivate ? "You are here!" : "Click to warp!",
                                onPrivate ? ChatFormatting.GREEN : ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            p.closeContainer();
            WarpManager.warp(p, "is");
        });

        gui.setSlot(11, MenuIcons.texturedHead(
                MenuIcons.TEX_HUB,
                "SkyBlock Hub",
                ChatFormatting.AQUA,
                List.of(
                        MenuIcons.plain("/warp hub", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Where everything happens and", ChatFormatting.GRAY),
                        MenuIcons.plain("anything is possible.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Left-Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                p.closeContainer();
                WarpManager.warp(p, "hub");
            } else {
                openHubWarps(p);
            }
        });

        setLockedIsland(gui, 12, MenuIcons.TEX_DUNGEONEERING, "Dungeon Hub", "/warp dungeon_hub",
                List.of(
                        MenuIcons.plain("Group up with friends and take on", ChatFormatting.GRAY),
                        MenuIcons.plain("challenging Dungeons.", ChatFormatting.GRAY)
                ), null, null);
        setLockedIsland(gui, 13, "4d3a6bd98ac1833c664c4909ff8d2dc62ce887bdcf3cc5b3848651ae5af6b", "The Barn", "/warp barn",
                List.of(
                        MenuIcons.plain("Collect basic farming resources from", ChatFormatting.GRAY),
                        MenuIcons.plain("plentiful crops or the local animal", ChatFormatting.GRAY),
                        MenuIcons.plain("population.", ChatFormatting.GRAY)
                ), "Farming", "I");
        setLockedIsland(gui, 14, "a221f813dacee0fef8c59f76894dbb26415478d9ddfc44c2e708a6d3b7549b", "The Park", "/warp park",
                List.of(
                        MenuIcons.plain("Chop down trees and explore to meet", ChatFormatting.GRAY),
                        MenuIcons.plain("various characters across different", ChatFormatting.GRAY),
                        MenuIcons.plain("biome layers.", ChatFormatting.GRAY)
                ), "Foraging", "I");
        setLockedIsland(gui, 15, "1d0f7add6063bf27dadb2b62ed0efa809ef28d96b896bf1ee675b4f7b5b1282e", "Moonglade Marsh", "/warp moonglade",
                List.of(
                        MenuIcons.plain("Learn about Hunting, chop down rare", ChatFormatting.GRAY),
                        MenuIcons.plain("trees, and compete in Agatha's", ChatFormatting.GRAY),
                        MenuIcons.plain("Contests!", ChatFormatting.GRAY)
                ), "Foraging", "II");
        setLockedIsland(gui, 16, "d9a143ba380c167f976fd5f42397feb6aa46b602d3331df7c99b49aaf4a3e6e3", "Torrhus Canyon", "/warp torrhus",
                List.of(
                        MenuIcons.plain("Discover new creatures to hunt, rare", ChatFormatting.GRAY),
                        MenuIcons.plain("trees, and compete in Miria's Contests!", ChatFormatting.GRAY)
                ), "Foraging", "III");

        // Row 2 (slots 19..25): Gold Mine, Deep Caverns, Dwarven Mines, Crystal Hollows, Spider's Den, The End, Crimson Isle
        setLockedIsland(gui, 19, "d8573ed917444316b0b28dd9927fd68e56f6625fcfa73ad80b8770d5139891b1", "Gold Mine", "/warp gold",
                List.of(
                        MenuIcons.plain("Your first stop for extended mining", ChatFormatting.GRAY),
                        MenuIcons.plain("related activities and home to", ChatFormatting.GRAY),
                        MenuIcons.plain("SkyBlock's local janitor Rusty.", ChatFormatting.GRAY)
                ), "Mining", "I");
        setLockedIsland(gui, 20, "74213dc6dc4b1641defd333f4a4732cc714dd677718fa10f140a6939c12aa32b", "Deep Caverns", "/warp deep",
                List.of(
                        MenuIcons.plain("An island that gets progressively", ChatFormatting.GRAY),
                        MenuIcons.plain("deeper and contains 6 layers of", ChatFormatting.GRAY),
                        MenuIcons.plain("dangerous mobs and new resources.", ChatFormatting.GRAY)
                ), "Mining", "II");
        setLockedIsland(gui, 21, "6b20b23c1aa2be0270f016b4c90d6ee6b8330a17cfef87869d6ad60b2ffbf3b5", "Dwarven Mines", "/warp dwarves",
                List.of(
                        MenuIcons.plain("Discover new ores and minerals and", ChatFormatting.GRAY),
                        MenuIcons.plain("level up your Heart of the Mountain", ChatFormatting.GRAY),
                        MenuIcons.plain("whilst completing commissions from the", ChatFormatting.GRAY),
                        MenuIcons.plain("Dwarven King himself.", ChatFormatting.GRAY)
                ), "Mining", "III");
        setLockedIsland(gui, 22, "21dbe30b027acbceb612563bd877cd7ebb719ea6ed1399027dcee58bb9049d4a", "Crystal Hollows", "/warp crystals",
                List.of(
                        MenuIcons.plain("A vast series of caves and random", ChatFormatting.GRAY),
                        MenuIcons.plain("structures with tougher Stone and", ChatFormatting.GRAY),
                        MenuIcons.plain("special gems!", ChatFormatting.GRAY)
                ), "Mining", "IV");
        setLockedIsland(gui, 23, "2ff708485e8630e6a54da44c995461619d378dfcf5cf714bc22a069a386a3df2", "Spider's Den", "/warp spider",
                List.of(
                        MenuIcons.plain("Explore a dangerous nest, discover", ChatFormatting.GRAY),
                        MenuIcons.plain("the Bestiary, hunt for Relics, and fight", ChatFormatting.GRAY),
                        MenuIcons.plain("all kinds of Spiders!", ChatFormatting.GRAY)
                ), "Combat", "I");

        gui.setSlot(24, MenuIcons.texturedHead(
                MenuIcons.TEX_THE_END,
                "The End",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("/warp end", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Fight Zealots, mine End Stone, and", ChatFormatting.GRAY),
                        MenuIcons.plain("defeat ancient Dragons!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Main skill", "Combat", ChatFormatting.AQUA),
                        MenuIcons.kv("Island tier", "III", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Left-Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                p.closeContainer();
                WarpManager.warp(p, "end");
            } else {
                openEndWarps(p);
            }
        });

        gui.setSlot(25, MenuIcons.texturedHead(
                MenuIcons.TEX_CRIMSON_ISLE,
                "Crimson Isle",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("/warp nether", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Fight challenging bosses, discover new", ChatFormatting.GRAY),
                        MenuIcons.plain("Sea Creatures, complete epic quests,", ChatFormatting.GRAY),
                        MenuIcons.plain("and join your favorite faction!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Main skill", "Combat", ChatFormatting.AQUA),
                        MenuIcons.kv("Island tier", "IV", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Left-Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                p.closeContainer();
                WarpManager.warp(p, "crimson");
            } else {
                openCrimsonWarps(p);
            }
        });

        // Row 3 (slots 29..33): The Garden, The Rift, Backwater Bayou, Lotus Atoll, Jerry's Workshop
        setLockedIsland(gui, 29, "8a4ff17e84583b4a62005a3e81fbc22f6aee594efe5294b06f3eeffcdf3af282", "The Garden", "/warp garden",
                List.of(MenuIcons.line(
                        MenuIcons.text("Spawn on your very own ", ChatFormatting.GRAY),
                        MenuIcons.text("Garden", ChatFormatting.GREEN),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )), null, null);
        setLockedIsland(gui, 30, "f26192609d6c46ade73e807fc40dbc3a1a1afbb456ae165785b0fe834dd1cb57", "The Rift", "/warp rift",
                List.of(
                        MenuIcons.plain("A world at the intersection of", ChatFormatting.GRAY),
                        MenuIcons.plain("multiple dimensions, where time holds", ChatFormatting.GRAY),
                        MenuIcons.plain("a different meaning.", ChatFormatting.GRAY)
                ), null, null);
        setLockedIsland(gui, 31, "1c0cd33590f64d346d98cdd01606938742e715dda6737353306a44f81c8ba426", "Backwater Bayou", "/warp bayou",
                List.of(MenuIcons.line(
                        MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                        MenuIcons.text("Backwater Bayou", ChatFormatting.DARK_GREEN),
                        MenuIcons.text("!", ChatFormatting.GRAY)
                )), null, null);
        setLockedIsland(gui, 32, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "Lotus Atoll", "/warp lotus",
                List.of(MenuIcons.line(
                        MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                        MenuIcons.text("Lotus Atoll", ChatFormatting.DARK_AQUA),
                        MenuIcons.text("!", ChatFormatting.GRAY)
                )), null, null);

        gui.setSlot(33, MenuIcons.texturedHead(
                "6dd663136cafa11806fdbca6b596afd85166b4ec02142c8d5ac8941d89ab7",
                1,
                MenuIcons.line(
                        MenuIcons.text("Warp to: ", ChatFormatting.AQUA),
                        MenuIcons.text("Jerry's Workshop", ChatFormatting.RED)
                ),
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Teleports you to ", ChatFormatting.GRAY),
                                MenuIcons.text("Jerry's Workshop", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("Available for a limited time!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Island is closed until Winter!", ChatFormatting.RED)
                ),
                false
        ));

        // Row 5 (slots 45, 48, 49, 50)
        gui.setSlot(45, MenuIcons.button(
                Items.BLAZE_POWDER,
                "Island Browser",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Check out the most popular islands", ChatFormatting.GRAY),
                        MenuIcons.plain("in SkyBlock! Filter by category tags", ChatFormatting.GRAY),
                        MenuIcons.plain("to explore various types of islands.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ));

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);

        gui.setSlot(50, MenuIcons.button(
                advanced ? Items.DYE.lime() : Items.DYE.gray(),
                "Advanced Mode",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Show additional convenient fast", ChatFormatting.GRAY),
                        MenuIcons.plain("travel options such as quick", ChatFormatting.GRAY),
                        MenuIcons.plain("Right-Click warping and extra warps", ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("obtained from ", ChatFormatting.GRAY),
                                MenuIcons.bold("EPIC ", ChatFormatting.DARK_PURPLE),
                                MenuIcons.text("scrolls.", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.kv("Enabled", advanced ? "ON" : "OFF", advanced ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.empty(),
                        MenuIcons.plain("Click to toggle!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            ADVANCED_MODE.put(p.getUUID(), !advanced);
            open(p);
        });

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "Hub Warps" sub-menu (5x9, {@code reference/guis/278_hub_warps.md}).
     */
    public static void openHubWarps(ServerPlayer player) {
        ServerGui gui = new ServerGui(5, Component.literal("Hub Warps"));

        setSubWarpSkull(gui, 10, MenuIcons.TEX_HUB, "SkyBlock Hub", ChatFormatting.AQUA, "/warp hub",
                List.of(
                        MenuIcons.plain("Where everything happens and", ChatFormatting.GRAY),
                        MenuIcons.plain("anything is possible.", ChatFormatting.GRAY)
                ), "hub");

        setSubWarpLocked(gui, 11, "6b7e1056f2b7e988845f83dcaa9e68cb851f614c05f7227e8c87c0d8f87df53f",
                "Hub", ChatFormatting.AQUA, "/warp castle",
                List.of(
                        MenuIcons.plain("Spawn near the ruined castle of the", ChatFormatting.GRAY),
                        MenuIcons.plain("past in the hub.", ChatFormatting.GRAY)
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 12, "9017b6acf22deb1686293d7cccffe40901aa5aa4a6fa90f8e1217114e1d37302",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp elizabeth",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                                MenuIcons.text("Community Center", ChatFormatting.AQUA),
                                MenuIcons.text(", ready", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("to buy ", ChatFormatting.GRAY),
                                MenuIcons.text("Account & Profile Upgrades", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text(" and", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Fire Sales", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        )
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 13, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp da",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in front of ", ChatFormatting.GRAY),
                                MenuIcons.text("Sirius", ChatFormatting.GOLD),
                                MenuIcons.text(", the Dark", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("Auction master.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Scroll bought in Dark Auction!", ChatFormatting.RED),
                        MenuIcons.plain("Obtain by purchasing it in the Dark", ChatFormatting.GRAY),
                        MenuIcons.plain("Auction.", ChatFormatting.GRAY)
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 14, "1efe1d481c24cdb6be07cb1b7e1387a3065897a0534e53af4db694e7da658ab6",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp crypt",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                                MenuIcons.text("Crypts ", ChatFormatting.GOLD),
                                MenuIcons.text("below the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("Graveyard ", ChatFormatting.RED),
                                MenuIcons.text("in the hub.", ChatFormatting.GRAY)
                        )
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 15, "438cf3f8e54afc3b3f91d20a49f324dca1486007fe545399055524c17941f4dc",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp museum",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                                MenuIcons.text("Museum ", ChatFormatting.DARK_AQUA),
                                MenuIcons.text("at the foot of the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("mountain ", ChatFormatting.AQUA),
                                MenuIcons.text("in the hub.", ChatFormatting.GRAY)
                        )
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 16, "18ca0c89bef8c4e7e521b113821ffdf00e7b5eb552a378f9037cbec655dd27c8",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp taylor",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                                MenuIcons.text("Taylor's Shop", ChatFormatting.AQUA),
                                MenuIcons.text(", ready to", ChatFormatting.GRAY)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("buy ", ChatFormatting.GRAY),
                                MenuIcons.text("Cosmetics", ChatFormatting.GREEN),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        )
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 20, "838564e28aba98301dbda5fafd86d1da4eaeef12ea94dcf440b883e559311c",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp wizard_tower",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in the ", ChatFormatting.GRAY),
                                MenuIcons.text("Wizard Tower ", ChatFormatting.LIGHT_PURPLE),
                                MenuIcons.text("in the hub.", ChatFormatting.GRAY)
                        )
                ), "Warp not unlocked!");

        setSubWarpLocked(gui, 22, "a1be44e84f012f43fa811727d2d746a10b75dd924376dd80fbcb177683d353ce",
                "Skyblock Hub", ChatFormatting.AQUA, "/warp carnival",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in front of the ", ChatFormatting.GRAY),
                                MenuIcons.text("Carnival ", ChatFormatting.YELLOW),
                                MenuIcons.text("when it's", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("open to take part.", ChatFormatting.GRAY)
                ), "Available during Carnival!");

        setSubWarpLocked(gui, 24, "8893a7d3a92c5c3c124e5c81a4969d61d71751527fe0fbfb6852ca70fb0d0908",
                "SkyBlock Hub", ChatFormatting.AQUA, "/warp stonks",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in Diaz' ", ChatFormatting.GRAY),
                                MenuIcons.text("Trading Center ", ChatFormatting.AQUA),
                                MenuIcons.text("in the", ChatFormatting.GRAY)
                        ),
                        MenuIcons.plain("hub.", ChatFormatting.GRAY)
                ), "Warp not unlocked!");

        MenuIcons.addNavigationRow(gui, 4, "Fast Travel", WarpGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "The End Warps" sub-menu (4x9, {@code reference/guis/284_the_end_warps.md}).
     */
    public static void openEndWarps(ServerPlayer player) {
        ServerGui gui = new ServerGui(4, Component.literal("The End Warps"));

        setSubWarpSkull(gui, 11, MenuIcons.TEX_THE_END, "The End", ChatFormatting.GREEN, "/warp end",
                List.of(
                        MenuIcons.plain("Fight Zealots, mine End Stone, and", ChatFormatting.GRAY),
                        MenuIcons.plain("defeat ancient Dragons!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Main skill", "Combat", ChatFormatting.AQUA),
                        MenuIcons.kv("Island tier", "III", ChatFormatting.YELLOW)
                ), "end");
        setSubWarpSkull(gui, 13, MenuIcons.TEX_DRAGONS_NEST, "The End", ChatFormatting.GREEN, "/warp drag",
                List.of(
                        MenuIcons.plain("Spawn inside the Dragon's Nest, ready", ChatFormatting.GRAY),
                        MenuIcons.plain("to grind Zealots.", ChatFormatting.GRAY)
                ), "drag");
        setSubWarpSkull(gui, 15, MenuIcons.TEX_VOID_SEPULTURE, "The End", ChatFormatting.GREEN, "/warp void",
                List.of(
                        MenuIcons.plain("Spawn inside the dangerous Void", ChatFormatting.GRAY),
                        MenuIcons.plain("Sepulture.", ChatFormatting.GRAY)
                ), "sepulture");

        MenuIcons.addNavigationRow(gui, 3, "Fast Travel", WarpGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "Crimson Isle Warps" sub-menu (5x9, {@code reference/guis/281_crimson_isle_warps.md}).
     */
    public static void openCrimsonWarps(ServerPlayer player) {
        ServerGui gui = new ServerGui(5, Component.literal("Crimson Isle Warps"));

        setSubWarpSkull(gui, 13, MenuIcons.TEX_CRIMSON_ISLE, "Crimson Isle", ChatFormatting.GREEN, "/warp nether",
                List.of(
                        MenuIcons.plain("Fight challenging bosses, discover new", ChatFormatting.GRAY),
                        MenuIcons.plain("Sea Creatures, complete epic quests,", ChatFormatting.GRAY),
                        MenuIcons.plain("and join your favorite faction!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Main skill", "Combat", ChatFormatting.AQUA),
                        MenuIcons.kv("Island tier", "IV", ChatFormatting.YELLOW)
                ), "crimson");
        setSubWarpLocked(gui, 20, "fcde48e63fc2c52abcd3a56d254af95ba0d8ad179f7b7dfea79a13fe55cdeee2",
                "Crimson Isle", ChatFormatting.GREEN, "/warp kuudra",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn at the entrance of the ", ChatFormatting.GRAY),
                                MenuIcons.text("Kuudra", ChatFormatting.RED)
                        ),
                        MenuIcons.line(
                                MenuIcons.text("arena behind the ", ChatFormatting.GRAY),
                                MenuIcons.text("Blazing Volcano", ChatFormatting.GOLD),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        )
                ), "Warp not unlocked!");
        setSubWarpLocked(gui, 21, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08",
                "Crimson Isle", ChatFormatting.GREEN, "/warp wasteland",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in ", ChatFormatting.GRAY),
                                MenuIcons.text("The Wasteland", ChatFormatting.RED),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Scroll found on Crimson Isle!", ChatFormatting.RED),
                        MenuIcons.plain("This scroll is found somewhere on", ChatFormatting.GRAY),
                        MenuIcons.plain("the Crimson Isle!", ChatFormatting.GRAY)
                ), "Warp not unlocked!");
        setSubWarpLocked(gui, 22, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08",
                "Crimson Isle", ChatFormatting.GREEN, "/warp dragontail",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in the center of ", ChatFormatting.GRAY),
                                MenuIcons.text("Dragontail", ChatFormatting.DARK_GREEN),
                                MenuIcons.text(".", ChatFormatting.GRAY)
                        ),
                        Component.empty(),
                        MenuIcons.plain("Scroll found on Crimson Isle!", ChatFormatting.RED),
                        MenuIcons.plain("This scroll is found somewhere on", ChatFormatting.GRAY),
                        MenuIcons.plain("the Crimson Isle!", ChatFormatting.GRAY)
                ), "Warp not unlocked!");
        setSubWarpSkull(gui, 23, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08",
                "Crimson Isle", ChatFormatting.GREEN, "/warp scarleton",
                List.of(MenuIcons.line(
                        MenuIcons.text("Spawn in to the center of ", ChatFormatting.GRAY),
                        MenuIcons.text("Scarleton", ChatFormatting.DARK_PURPLE),
                        MenuIcons.text(".", ChatFormatting.GRAY)
                )), "scarleton");
        setSubWarpSkull(gui, 24, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08",
                "Crimson Isle", ChatFormatting.GREEN, "/warp smold",
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Spawn in front of the ", ChatFormatting.GRAY),
                                MenuIcons.text("Smoldering Tomb", ChatFormatting.RED)
                        ),
                        MenuIcons.plain("full of blazes.", ChatFormatting.GRAY)
                ), "smoldering");

        MenuIcons.addNavigationRow(gui, 4, "Fast Travel", WarpGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setLockedIsland(
            ServerGui gui,
            int slot,
            String tex,
            String name,
            String cmd,
            List<Component> descLines,
            String mainSkill,
            String islandTier
    ) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.addAll(descLines);
        if (mainSkill != null && islandTier != null) {
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("Main skill", mainSkill, ChatFormatting.AQUA));
            lore.add(MenuIcons.kv("Island tier", islandTier, ChatFormatting.YELLOW));
        }
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Warp not unlocked!", ChatFormatting.RED));
        gui.setSlot(slot, MenuIcons.texturedHead(tex, name, ChatFormatting.GREEN, lore));
    }

    private static void setSubWarpSkull(
            ServerGui gui,
            int slot,
            String tex,
            String name,
            ChatFormatting nameColor,
            String cmd,
            List<Component> descLines,
            String warpId
    ) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.addAll(descLines);
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to warp!", ChatFormatting.YELLOW));

        gui.setSlot(slot, MenuIcons.texturedHead(tex, name, nameColor, lore), (p, s, a) -> {
            p.closeContainer();
            WarpManager.warp(p, warpId);
        });
    }

    private static void setSubWarpLocked(
            ServerGui gui,
            int slot,
            String tex,
            String title,
            ChatFormatting titleColor,
            String cmd,
            List<Component> descLines,
            String lockedLine
    ) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.addAll(descLines);
        lore.add(Component.empty());
        lore.add(MenuIcons.plain(lockedLine, ChatFormatting.RED));
        gui.setSlot(slot, MenuIcons.texturedHead(tex, title, titleColor, lore));
    }
}
