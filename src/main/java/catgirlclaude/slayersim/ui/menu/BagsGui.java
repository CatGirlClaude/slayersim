package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock "Your Bags" submenu (4x9) grouping Accessory Bag, Potion Bag,
 * Quiver, Fishing Bag, and Sack of Sacks.
 */
public final class BagsGui {

    private BagsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        PowerStone activeStone = PowerStone.fromId(bag.getSelectedPowerStone());
        int maxTuning = MagicalPower.getMaxTuningPoints(mp);
        int spentTuning = Math.min(bag.getAllocatedTuningPointsTotal(), maxTuning);

        ServerGui gui = new ServerGui(4, Component.literal("Your Bags"));

        gui.setSlot(1, 2, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Accessory Bag",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A special bag which can hold Talismans,", ChatFormatting.GRAY),
                        MenuIcons.plain("Rings, Artifacts, and Relics.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(String.format(Locale.ROOT, "Magical Power: %,d", mp), ChatFormatting.GOLD),
                        MenuIcons.plain("Selected Power: " + activeStone.getDisplayName(), ChatFormatting.YELLOW),
                        MenuIcons.plain("Tuning Points: " + spentTuning + "/" + maxTuning, ChatFormatting.AQUA),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> AccessoryBagGui.open(p));

        gui.setSlot(1, 3, MenuIcons.texturedHead(
                MenuIcons.TEX_POTION_BAG,
                "Potion Bag",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A handy bag for holding your", ChatFormatting.GRAY),
                        MenuIcons.plain("potions in!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        QuiverStorage quiver = profile.getQuiverStorage();
        ArrowType activeArrow = quiver.resolveActiveArrow();
        gui.setSlot(1, 4, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Quiver",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A masterfully crafted quiver", ChatFormatting.GRAY),
                        MenuIcons.plain("which holds any kind of arrow.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain(String.format(Locale.ROOT, "Arrows: %,d / %,d", quiver.getTotalArrows(), QuiverStorage.MAX_CAPACITY), ChatFormatting.AQUA),
                        MenuIcons.plain("Active: " + (activeArrow == null ? "Empty" : activeArrow.getDisplayName()),
                                activeArrow == null ? ChatFormatting.RED : activeArrow.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> QuiverGui.open(p));

        gui.setSlot(1, 5, MenuIcons.texturedHead(
                MenuIcons.TEX_FISHING_BAG,
                "Fishing Bag",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A useful bag which can hold all", ChatFormatting.GRAY),
                        MenuIcons.plain("types of fish, bait, and gear!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        gui.setSlot(1, 6, MenuIcons.texturedHead(
                MenuIcons.TEX_SACK_OF_SACKS,
                "Sack of Sacks",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A special bag which can hold", ChatFormatting.GRAY),
                        MenuIcons.plain("different Sacks inside it!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Coming soon in SlayerSim!", ChatFormatting.DARK_GRAY)
                )
        ));

        MenuIcons.addNavigationRow(gui, 3, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
