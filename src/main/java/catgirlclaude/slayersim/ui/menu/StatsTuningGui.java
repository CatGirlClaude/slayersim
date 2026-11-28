package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.stats.TuningStat;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

/**
 * Hypixel SkyBlock style Stats Tuning GUI (1 Tuning Point per 10 Magical Power).
 */
public final class StatsTuningGui {

    private StatsTuningGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        int maxPoints = MagicalPower.getMaxTuningPoints(mp);
        int spent = bag.getAllocatedTuningPointsTotal();
        int remaining = Math.max(0, maxPoints - spent);

        ServerGui gui = new ServerGui(5, Component.literal("Stats Tuning"));

        gui.setSlot(0, 4, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Stats Tuning Overview",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Remaining Points: " + remaining, remaining > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                        MenuIcons.plain("Spent: " + spent + " / " + maxPoints, ChatFormatting.AQUA),
                        MenuIcons.plain(String.format(Locale.ROOT, "Magical Power: %,d MP", mp), ChatFormatting.GOLD)
                )
        ));

        int[] statSlots = {10, 11, 12, 13, 14, 15, 16, 22};
        TuningStat[] stats = TuningStat.values();
        for (int i = 0; i < stats.length; i++) {
            TuningStat ts = stats[i];
            int pts = bag.getTuningPoints(ts);
            double totalBonus = pts * ts.getPerPoint();
            String suffix = ts.getStat().isPercentage() ? "%" : "";

            gui.setSlot(statSlots[i], MenuIcons.button(
                    iconFor(ts),
                    ts.getStat().getIcon() + " " + ts.getStat().getDisplayName() + " (" + pts + " pts)",
                    ts.getStat().getColor(),
                    List.of(
                            MenuIcons.plain(String.format(Locale.ROOT, "Per Point: +%.1f%s", ts.getPerPoint(), suffix), ChatFormatting.GRAY),
                            MenuIcons.plain(String.format(Locale.ROOT, "Current Bonus: +%.1f%s", totalBonus, suffix), ts.getStat().getColor()),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: +1  |  Shift+Left: +10", ChatFormatting.GREEN),
                            MenuIcons.plain("Right-Click: -1 |  Shift+Right: -10", ChatFormatting.RED)
                    )
            ), (p, slot, action) -> {
                int delta = switch (action) {
                    case LEFT -> 1;
                    case SHIFT_LEFT -> 10;
                    case RIGHT -> -1;
                    case SHIFT_RIGHT -> -10;
                    default -> 0;
                };
                if (delta != 0) {
                    bag.adjustTuningPoints(ts, delta, maxPoints);
                    profile.markDirty();
                    StatPipeline.invalidate(p.getUUID());
                    open(p);
                }
            });
        }

        setTemplateSlot(gui, 3, 1, "All Strength", Items.RED_DYE, TuningStat.STRENGTH, maxPoints, profile, bag);
        setTemplateSlot(gui, 3, 2, "All Crit Damage", Items.BLUE_DYE, TuningStat.CRIT_DAMAGE, maxPoints, profile, bag);
        setTemplateSlot(gui, 3, 3, "All Attack Speed", Items.YELLOW_DYE, TuningStat.BONUS_ATTACK_SPEED, maxPoints, profile, bag);
        setTemplateSlot(gui, 3, 5, "All Intelligence", Items.CYAN_DYE, TuningStat.INTELLIGENCE, maxPoints, profile, bag);

        gui.setSlot(3, 6, MenuIcons.button(
                Items.ORANGE_DYE,
                "Balanced Str / CD",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Splits all points 50/50 between Strength and Crit Damage", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            bag.resetTuningPoints();
            int half = maxPoints / 2;
            bag.adjustTuningPoints(TuningStat.STRENGTH, half, maxPoints);
            bag.adjustTuningPoints(TuningStat.CRIT_DAMAGE, maxPoints - half, maxPoints);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        gui.setSlot(3, 7, MenuIcons.button(
                Items.TNT,
                "Reset All Tunings",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Refunds all " + spent + " spent Tuning Points", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            bag.resetTuningPoints();
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        gui.setSlot(4, 3, MenuIcons.button(
                Items.ARROW,
                "Go Back",
                ChatFormatting.GREEN,
                List.of(MenuIcons.plain("To Maxwell — Thaumaturgy", ChatFormatting.GRAY))
        ), (p, slot, action) -> AccessoryBagGui.open(p));
        gui.setSlot(4, 4, MenuIcons.button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Close this menu", ChatFormatting.GRAY))
        ), (p, slot, action) -> p.closeContainer());

        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setTemplateSlot(
            ServerGui gui,
            int row,
            int col,
            String name,
            Item icon,
            TuningStat target,
            int maxPoints,
            SkyblockProfile profile,
            AccessoryBag bag
    ) {
        gui.setSlot(row, col, MenuIcons.button(
                icon,
                "Template: " + name,
                ChatFormatting.YELLOW,
                List.of(MenuIcons.plain("Put all " + maxPoints + " points into " + target.getStat().getDisplayName(), ChatFormatting.GRAY))
        ), (p, s, a) -> {
            bag.resetTuningPoints();
            bag.adjustTuningPoints(target, maxPoints, maxPoints);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });
    }

    private static Item iconFor(TuningStat ts) {
        return switch (ts) {
            case HEALTH -> Items.APPLE;
            case DEFENSE -> Items.IRON_CHESTPLATE;
            case SPEED -> Items.SUGAR;
            case STRENGTH -> Items.BLAZE_POWDER;
            case CRIT_DAMAGE -> Items.DIAMOND_SWORD;
            case CRIT_CHANCE -> Items.FLINT;
            case BONUS_ATTACK_SPEED -> Items.GOLDEN_PICKAXE;
            case INTELLIGENCE -> Items.LAPIS_LAZULI;
        };
    }
}
