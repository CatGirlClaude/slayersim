package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.Stat;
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
 * Hypixel SkyBlock "Stats Tuning" GUI (6x9): 1 Tuning Point per 10 Magical Power,
 * 8 authentic tunable stats, Tuning Templates, and Reset button.
 */
public final class StatsTuningGui {

    private static final int[] STAT_SLOTS = {19, 20, 21, 22, 23, 24, 25, 31};

    private StatsTuningGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        int maxPoints = MagicalPower.getMaxTuningPoints(mp);
        int spent = bag.getAllocatedTuningPointsTotal();
        int remaining = Math.max(0, maxPoints - spent);

        ServerGui gui = new ServerGui(6, Component.literal("Stats Tuning"));

        gui.setSlot(4, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Stats Tuning",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Spend Tuning Points earned from", ChatFormatting.GRAY),
                        MenuIcons.plain("Magical Power to fine-tune your stats.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Magical Power", String.format(Locale.ROOT, "%,d MP", mp), ChatFormatting.GOLD),
                        MenuIcons.kv("Unassigned Points", Integer.toString(remaining), remaining > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                        MenuIcons.line(
                                MenuIcons.text("Assigned Points: ", ChatFormatting.GRAY),
                                MenuIcons.text(Integer.toString(spent), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(Integer.toString(maxPoints), ChatFormatting.YELLOW)
                        )
                )
        ));

        TuningStat[] stats = TuningStat.values();
        for (int i = 0; i < stats.length && i < STAT_SLOTS.length; i++) {
            TuningStat ts = stats[i];
            Stat stat = ts.getStat();
            int pts = bag.getTuningPoints(ts);
            double totalBonus = pts * ts.getPerPoint();
            String perStr = MenuIcons.formatStatValue(stat, ts.getPerPoint());
            String totalStr = MenuIcons.formatStatValue(stat, totalBonus);

            gui.setSlot(STAT_SLOTS[i], MenuIcons.button(
                    iconFor(ts),
                    MenuIcons.text(stat.getIcon() + " " + stat.getDisplayName(), stat.getColor()),
                    List.of(
                            MenuIcons.line(
                                    MenuIcons.text("Each point grants ", ChatFormatting.GRAY),
                                    MenuIcons.text("+" + perStr + " " + stat.getIcon() + " " + stat.getDisplayName(), stat.getColor()),
                                    MenuIcons.text(".", ChatFormatting.GRAY)
                            ),
                            Component.empty(),
                            MenuIcons.kv("Points Allocated", Integer.toString(pts), ChatFormatting.YELLOW),
                            MenuIcons.line(
                                    MenuIcons.text("Stat Bonus: ", ChatFormatting.GRAY),
                                    MenuIcons.text("+" + totalStr + " " + stat.getIcon() + " " + stat.getDisplayName(), stat.getColor())
                            ),
                            Component.empty(),
                            MenuIcons.plain("Left-Click: +1  |  Shift-Left: +10", ChatFormatting.YELLOW),
                            MenuIcons.plain("Right-Click: -1 |  Shift-Right: -10", ChatFormatting.AQUA)
                    ),
                    pts > 0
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

        // Row 4: Tuning Templates (slots 37, 38, 39, 41, 42) & Reset (slot 43)
        setTemplateSlot(gui, 37, 1, "All Strength", Items.RED_DYE, TuningStat.STRENGTH, maxPoints, profile, bag);
        setTemplateSlot(gui, 38, 2, "All Crit Damage", Items.BLUE_DYE, TuningStat.CRIT_DAMAGE, maxPoints, profile, bag);
        setTemplateSlot(gui, 39, 3, "All Attack Speed", Items.YELLOW_DYE, TuningStat.BONUS_ATTACK_SPEED, maxPoints, profile, bag);
        setTemplateSlot(gui, 41, 4, "All Intelligence", Items.CYAN_DYE, TuningStat.INTELLIGENCE, maxPoints, profile, bag);

        gui.setSlot(42, MenuIcons.button(
                Items.ORANGE_DYE,
                "Tuning Template #5 (Balanced)",
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Preset: 50/50 Strength & Crit Damage", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to load!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            bag.resetTuningPoints();
            int half = maxPoints / 2;
            bag.adjustTuningPoints(TuningStat.STRENGTH, half, maxPoints);
            bag.adjustTuningPoints(TuningStat.CRIT_DAMAGE, maxPoints - half, maxPoints);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        gui.setSlot(43, MenuIcons.button(
                Items.TNT,
                "Reset Stat Tunings",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Removes all points from every stat.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Points Refunded", Integer.toString(spent), ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.plain("Click to reset!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            bag.resetTuningPoints();
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, "Accessory Bag Thaumaturgy", AccessoryBagGui::open);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setTemplateSlot(
            ServerGui gui,
            int slot,
            int templateNumber,
            String label,
            Item icon,
            TuningStat target,
            int maxPoints,
            SkyblockProfile profile,
            AccessoryBag bag
    ) {
        gui.setSlot(slot, MenuIcons.button(
                icon,
                "Tuning Template #" + templateNumber + " (" + label + ")",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.line(
                                MenuIcons.text("Preset: All ", ChatFormatting.GRAY),
                                MenuIcons.text(Integer.toString(maxPoints), ChatFormatting.GOLD),
                                MenuIcons.text(" pts into ", ChatFormatting.GRAY),
                                MenuIcons.text(target.getStat().getDisplayName(), target.getStat().getColor())
                        ),
                        Component.empty(),
                        MenuIcons.plain("Click to load!", ChatFormatting.YELLOW)
                )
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
