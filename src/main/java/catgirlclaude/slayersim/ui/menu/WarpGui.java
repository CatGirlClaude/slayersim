package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.ui.ServerGui;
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
        ServerGui gui = new ServerGui(6, Component.literal("Fast Travel"));

        // Row 1 (slots 10..16): Private Island, SkyBlock Hub, Dungeon Hub, The Barn, The Park, Moonglade Marsh, Torrhus Canyon
        setWarpSkull(gui, 10, MenuIcons.TEX_FAST_TRAVEL, "Private Island", "/warp home",
                "Your very own SkyBlock island!", "Click to warp!", (p, s, a) -> {
                    p.closeContainer();
                    WarpManager.warp(p, "is");
                });

        setWarpSkull(gui, 11, MenuIcons.TEX_HUB, "SkyBlock Hub", "/warp hub",
                "The central hub of SkyBlock with shops, NPCs, and portals.",
                advanced ? "Click to open | Right-Click: /warp hub" : "Click to view warps! (Right-Click to warp)",
                (p, s, action) -> {
                    if (action == ServerGui.ClickAction.RIGHT) {
                        p.closeContainer();
                        WarpManager.warp(p, "hub");
                    } else {
                        openHubWarps(p);
                    }
                });

        setLockedIsland(gui, 12, MenuIcons.TEX_DUNGEONEERING, "Dungeon Hub", "/warp dh", "Access Catacombs dungeon runs.");
        setLockedIsland(gui, 13, "4d3a6bd98ac1833c664c4909ff8d2dc62ce887bdcf3cc5b3848651ae5af6b", "The Barn", "/warp barn", "Harvest wheat and farm animals.");
        setLockedIsland(gui, 14, "a221f813dacee0fef8c59f76894dbb26415478d9ddfc44c2e708a6d3b7549b", "The Park", "/warp park", "Chop oak, birch, and dark oak forests.");
        setLockedIsland(gui, 15, "1d0f7add6063bf27dadb2b62ed0efa809ef28d96b896bf1ee675b4f7b5b1282e", "Moonglade Marsh", "/warp galatea", "Foraging island in the mist.");
        setLockedIsland(gui, 16, "d9a143ba380c167f976fd5f42397feb6aa46b602d3331df7c99b49aaf4a3e6e3", "Torrhus Canyon", "/warp canyon", "Canyon wilderness island.");

        // Row 2 (slots 19..25): Gold Mine, Deep Caverns, Dwarven Mines, Crystal Hollows, Spider's Den, The End, Crimson Isle
        setLockedIsland(gui, 19, "d8573ed917444316b0b28dd9927fd68e56f6625fcfa73ad80b8770d5139891b1", "Gold Mine", "/warp gold", "Mine coal, iron, and gold ores.");
        setLockedIsland(gui, 20, "74213dc6dc4b1641defd333f4a4732cc714dd677718fa10f140a6939c12aa32b", "Deep Caverns", "/warp deep", "Lapis, redstone, emerald, and diamond mines.");
        setLockedIsland(gui, 21, "6b20b23c1aa2be0270f016b4c90d6ee6b8330a17cfef87869d6ad60b2ffbf3b5", "Dwarven Mines", "/warp mines", "Home of Mithril, Titanium, and the Forge.");
        setLockedIsland(gui, 22, "21dbe30b027acbceb612563bd877cd7ebb719ea6ed1399027dcee58bb9049d4a", "Crystal Hollows", "/warp hollows", "Subterranean gemstone caverns.");
        setLockedIsland(gui, 23, "2ff708485e8630e6a54da44c995461619d378dfcf5cf714bc22a069a386a3df2", "Spider's Den", "/warp spider", "Arachnid combat island.");

        setWarpSkull(gui, 24, MenuIcons.TEX_THE_END, "The End", "/warp end",
                "Fight Endermen, Zealots, Dragons, and the Voidgloom Seraph!",
                "Click to view warps! (Right-Click to warp)",
                (p, s, action) -> {
                    if (action == ServerGui.ClickAction.RIGHT) {
                        p.closeContainer();
                        WarpManager.warp(p, "end");
                    } else {
                        openEndWarps(p);
                    }
                });

        setWarpSkull(gui, 25, MenuIcons.TEX_CRIMSON_ISLE, "Crimson Isle", "/warp nether",
                "Challenge fierce Nether bosses and the Inferno Demonlord!",
                "Click to view warps! (Right-Click to warp)",
                (p, s, action) -> {
                    if (action == ServerGui.ClickAction.RIGHT) {
                        p.closeContainer();
                        WarpManager.warp(p, "crimson");
                    } else {
                        openCrimsonWarps(p);
                    }
                });

        // Row 3 (slots 29..33): The Garden, The Rift, Backwater Bayou, Lotus Atoll, Jerry's Workshop
        setLockedIsland(gui, 29, "8a4ff17e84583b4a62005a3e81fbc22f6aee594efe5294b06f3eeffcdf3af282", "The Garden", "/warp garden", "Personal farming plot island.");
        setLockedIsland(gui, 30, "f26192609d6c46ade73e807fc40dbc3a1a1afbb456ae165785b0fe834dd1cb57", "The Rift", "/warp rift", "A fractured parallel dimension.");
        setLockedIsland(gui, 31, "1c0cd33590f64d346d98cdd01606938742e715dda6737353306a44f81c8ba426", "Backwater Bayou", "/warp bayou", "Swamp fishing island.");
        setLockedIsland(gui, 32, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "Lotus Atoll", "/warp atoll", "Tropical island shores.");
        setLockedIsland(gui, 33, "6dd663136cafa11806fdbca6b596afd85166b4ec02142c8d5ac8941d89ab7", "Jerry's Workshop", "/warp jerry", "Winter wonderland island.");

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
                advanced ? Items.LIME_DYE : Items.GRAY_DYE,
                "Advanced Mode",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Show additional convenient fast", ChatFormatting.GRAY),
                        MenuIcons.plain("travel options such as quick", ChatFormatting.GRAY),
                        MenuIcons.plain("Right-Click warping and extra warps", ChatFormatting.GRAY),
                        MenuIcons.plain("obtained from EPIC scrolls.", ChatFormatting.GRAY),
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

        setSubWarpSkull(gui, 10, MenuIcons.TEX_HUB, "SkyBlock Hub", "/warp hub", "Spawn at the center of SkyBlock Hub.", "hub");
        setSubWarpDisabled(gui, 11, "6b7e1056f2b7e988845f83dcaa9e68cb851f614c05f7227e8c87c0d8f87df53f", "Museum", "/warp museum");
        setSubWarpDisabled(gui, 12, "9017b6acf22deb1686293d7cccffe40901aa5aa4a6fa90f8e1217114e1d37302", "Sirius Shack", "/warp da");
        setSubWarpDisabled(gui, 13, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "Hub Ruins", "/warp ruins");
        setSubWarpDisabled(gui, 14, "1efe1d481c24cdb6be07cb1b7e1387a3065897a0534e53af4db694e7da658ab6", "Hub Wizard Tower", "/warp wizard");
        setSubWarpDisabled(gui, 15, "438cf3f8e54afc3b3f91d20a49f324dca1486007fe545399055524c17941f4dc", "Hub Crypts", "/warp crypts");
        setSubWarpDisabled(gui, 16, "18ca0c89bef8c4e7e521b113821ffdf00e7b5eb552a378f9037cbec655dd27c8", "Hub Castle", "/warp castle");

        MenuIcons.addNavigationRow(gui, 4, "Fast Travel", WarpGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "The End Warps" sub-menu (4x9, {@code reference/guis/284_the_end_warps.md}).
     */
    public static void openEndWarps(ServerPlayer player) {
        ServerGui gui = new ServerGui(4, Component.literal("The End Warps"));

        setSubWarpSkull(gui, 11, MenuIcons.TEX_THE_END, "The End", "/warp end", "Spawn at the entrance to The End.", "end");
        setSubWarpSkull(gui, 13, MenuIcons.TEX_DRAGONS_NEST, "The End", "/warp drag", "Spawn inside the Dragon's Nest.", "drag");
        setSubWarpSkull(gui, 15, MenuIcons.TEX_VOID_SEPULTURE, "The End", "/warp void", "Spawn inside the Void Sepulture.", "sepulture");

        MenuIcons.addNavigationRow(gui, 3, "Fast Travel", WarpGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "Crimson Isle Warps" sub-menu (5x9, {@code reference/guis/281_crimson_isle_warps.md}).
     */
    public static void openCrimsonWarps(ServerPlayer player) {
        ServerGui gui = new ServerGui(5, Component.literal("Crimson Isle Warps"));

        setSubWarpSkull(gui, 13, MenuIcons.TEX_CRIMSON_ISLE, "Crimson Isle", "/warp nether",
                "Spawn at the Crimson Isle entrance.", "crimson");
        setSubWarpDisabled(gui, 20, "fcde48e63fc2c52abcd3a56d254af95ba0d8ad179f7b7dfea79a13fe55cdeee2", "Kuudra", "/warp kuudra");
        setSubWarpDisabled(gui, 21, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "The Wasteland", "/warp wasteland");
        setSubWarpDisabled(gui, 22, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "Dragontail", "/warp dragontail");
        setSubWarpSkull(gui, 23, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "Crimson Isle", "/warp scarleton",
                "Spawn in the center of Scarleton.", "scarleton");
        setSubWarpSkull(gui, 24, "f769bbb9fb2316808131e6c2d02ce14e3aab674deb4b558bb265c3141d199b08", "Crimson Isle", "/warp smold",
                "Spawn in front of the Smoldering Tomb.", "smoldering");

        MenuIcons.addNavigationRow(gui, 4, "Fast Travel", WarpGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setWarpSkull(
            ServerGui gui,
            int slot,
            String tex,
            String name,
            String cmd,
            String desc,
            String clickLine,
            ServerGui.ClickHandler handler
    ) {
        gui.setSlot(slot, MenuIcons.texturedHead(
                tex,
                name,
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain(desc, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(clickLine, ChatFormatting.YELLOW)
                )
        ), handler);
    }

    private static void setLockedIsland(ServerGui gui, int slot, String tex, String name, String cmd, String desc) {
        gui.setSlot(slot, MenuIcons.texturedHead(
                tex,
                name,
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain(desc, ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Not imported in SlayerSim!", ChatFormatting.RED)
                )
        ));
    }

    private static void setSubWarpSkull(ServerGui gui, int slot, String tex, String name, String cmd, String desc, String warpId) {
        List<Component> lore = new ArrayList<>();
        lore.add(MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain(desc, ChatFormatting.GRAY));
        lore.add(Component.empty());
        lore.add(MenuIcons.plain("Click to warp!", ChatFormatting.YELLOW));

        gui.setSlot(slot, MenuIcons.texturedHead(tex, name, ChatFormatting.GREEN, lore), (p, s, a) -> {
            p.closeContainer();
            WarpManager.warp(p, warpId);
        });
    }

    private static void setSubWarpDisabled(ServerGui gui, int slot, String tex, String areaName, String cmd) {
        gui.setSlot(slot, MenuIcons.texturedHead(
                tex,
                areaName,
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(cmd, ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Area not mapped in SlayerSim.", ChatFormatting.RED)
                )
        ));
    }
}
