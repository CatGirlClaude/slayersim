package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.TuningStat;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock "Your Bags" submenu (6x9) matching {@code reference/guis/197_your_bags.md}:
 * Sack of Sacks (20), Potion Bag (21), Quiver (22), Accessory Bag (23), Time Pocket (24).
 */
public final class BagsGui {

    private BagsGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        PowerStone activeStone = PowerStone.fromId(bag.getSelectedPowerStone());

        ServerGui gui = new ServerGui(6, Component.literal("Your Bags"));

        // Slot 20: Sack of Sacks
        gui.setSlot(20, MenuIcons.texturedHead(
                MenuIcons.TEX_SACK_OF_SACKS,
                "Sack of Sacks",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A sack which contains other sacks.", ChatFormatting.GRAY),
                        MenuIcons.plain("Sackception!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /sacks", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ));

        // Slot 21: Potion Bag
        gui.setSlot(21, MenuIcons.texturedHead(
                MenuIcons.TEX_POTION_BAG,
                "Potion Bag",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A handy bag for holding your", ChatFormatting.GRAY),
                        MenuIcons.plain("Potions in.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /potionbag", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ));

        // Slot 22: Quiver
        gui.setSlot(22, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Quiver",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("A masterfully crafted Quiver which", ChatFormatting.GRAY),
                        MenuIcons.plain("holds any kind of projectile you can", ChatFormatting.GRAY),
                        MenuIcons.plain("think of!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Also accessible via /quiver", ChatFormatting.DARK_GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, slot, action) -> QuiverGui.open(p));

        // Slot 23: Accessory Bag
        List<Component> accLore = new ArrayList<>();
        accLore.add(MenuIcons.plain("A special bag which can hold", ChatFormatting.GRAY));
        accLore.add(MenuIcons.plain("Talismans, Rings, Artifacts, and Orbs", ChatFormatting.GRAY));
        accLore.add(MenuIcons.plain("within it. All will still work while in this", ChatFormatting.GRAY));
        accLore.add(MenuIcons.plain("bag!", ChatFormatting.GRAY));
        accLore.add(Component.empty());
        accLore.add(MenuIcons.kv("Accessory Power", String.format(Locale.ROOT, "%,d", mp), ChatFormatting.GOLD));
        accLore.add(Component.empty());
        accLore.add(MenuIcons.kv("Selected Power", activeStone.getDisplayName(), ChatFormatting.GREEN));
        StatBlock stoneStats = activeStone.computeScaledBaseStats(mp);
        AccessoryBagGui.appendStatBlockLore(accLore, stoneStats);
        if (activeStone.getUniqueBonusDescription() != null) {
            accLore.add(Component.empty());
            accLore.add(MenuIcons.plain("Unique Power Bonus:", ChatFormatting.GRAY));
            AccessoryBagGui.appendStatBlockLore(accLore, activeStone.getUniqueBonus());
        }
        accLore.add(Component.empty());
        accLore.add(MenuIcons.plain("Tuning:", ChatFormatting.GRAY));
        boolean anyTuning = false;
        for (TuningStat ts : TuningStat.values()) {
            int pts = bag.getTuningPoints(ts);
            if (pts > 0) {
                anyTuning = true;
                Stat st = ts.getStat();
                accLore.add(MenuIcons.statBonusLine(st, pts * ts.getPerPoint()));
            }
        }
        if (!anyTuning) {
            accLore.add(MenuIcons.plain(" None", ChatFormatting.DARK_GRAY));
        }
        accLore.add(Component.empty());
        accLore.add(MenuIcons.plain("Also accessible via /accessorybag", ChatFormatting.DARK_GRAY));
        accLore.add(Component.empty());
        accLore.add(MenuIcons.plain("Click to open!", ChatFormatting.YELLOW));

        gui.setSlot(23, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Accessory Bag",
                ChatFormatting.GREEN,
                accLore
        ), (p, slot, action) -> {
            if (action == ServerGui.ClickAction.RIGHT) {
                AccessoryBagGui.open(p);
            } else {
                AccessoryBagGui.openBag(p, 0);
            }
        });

        // Slot 24: Time Pocket
        gui.setSlot(24, MenuIcons.button(
                Items.DYE.gray(),
                "Time Pocket",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("A bag which holds items that evolve", ChatFormatting.GRAY),
                        MenuIcons.plain("over time. Time flows twice as fast in", ChatFormatting.GRAY),
                        MenuIcons.plain("here!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Requires ", ChatFormatting.RED),
                                MenuIcons.text("Timite Rift Collection II", ChatFormatting.GREEN),
                                MenuIcons.text(".", ChatFormatting.RED)
                        )
                )
        ));

        MenuIcons.addNavigationRow(gui, 5, "SkyBlock Menu", SkyblockMenuGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }
}
