package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.stats.TuningStat;
import catgirlclaude.slayersim.ui.ServerGui;
import catgirlclaude.slayersim.ui.SkyblockIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1:1 Hypixel SkyBlock "Stats Tuning" GUI (6x9) matching {@code reference/guis/364_stats_tuning.md}:
 * comparator header (slot 4), 2x4 stats on left (19..22, 28..31), 2x4 tuning templates on right
 * (15,16,24,25 active + 33,34,42,43 locked), and saddle/TNT/back/close on bottom row.
 */
public final class StatsTuningGui {

    private static final int[] STAT_SLOTS = {19, 20, 21, 22, 28, 29, 30, 31};
    private static final int[] TEMPLATE_SLOTS = {15, 16, 24, 25};
    private static final String[] TEMPLATE_TEXTURES = {
            MenuIcons.TEX_TUNING_T1,
            MenuIcons.TEX_TUNING_T2,
            MenuIcons.TEX_TUNING_T3,
            MenuIcons.TEX_TUNING_T4
    };
    private static final int[] LOCKED_TEMPLATE_SLOTS = {33, 34, 42, 43};

    private StatsTuningGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        int maxPoints = MagicalPower.getMaxTuningPoints(mp);
        int spent = bag.getAllocatedTuningPointsTotal();
        int remaining = Math.max(0, maxPoints - spent);

        StatBlock totalStats = StatPipeline.getStats(player);

        ServerGui gui = new ServerGui(6, Component.literal("Stats Tuning"));

        // Slot 4: Comparator Header
        List<Component> headerLore = new ArrayList<>();
        headerLore.add(MenuIcons.plain("Optimize your build to your liking by using", ChatFormatting.GRAY));
        headerLore.add(MenuIcons.line(
                MenuIcons.text("Tuning Points", ChatFormatting.YELLOW),
                MenuIcons.text(".", ChatFormatting.GRAY)
        ));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.line(
                MenuIcons.text("Gain ", ChatFormatting.GRAY),
                MenuIcons.text("+1 Tuning Point ", ChatFormatting.YELLOW),
                MenuIcons.text("for every:", ChatFormatting.GRAY)
        ));
        headerLore.add(MenuIcons.line(
                MenuIcons.text(SkyblockIcons.BULLET_DOT + " ", ChatFormatting.DARK_GRAY),
                MenuIcons.text("10 Accessory Power", ChatFormatting.GOLD)
        ));
        headerLore.add(MenuIcons.line(
                MenuIcons.text(SkyblockIcons.BULLET_DOT + " ", ChatFormatting.DARK_GRAY),
                MenuIcons.text("1 Accessory Enrichment", ChatFormatting.YELLOW)
        ));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.kv("Your Tuning Points", Integer.toString(maxPoints), ChatFormatting.YELLOW));
        headerLore.add(MenuIcons.kv(
                "Unassigned Points",
                remaining > 0 ? remaining + "!!!" : "0",
                remaining > 0 ? ChatFormatting.RED : ChatFormatting.GREEN
        ));
        headerLore.add(Component.empty());
        headerLore.add(MenuIcons.plain("Your tuning:", ChatFormatting.GRAY));
        boolean any = false;
        for (TuningStat ts : TuningStat.values()) {
            int pts = bag.getTuningPoints(ts);
            if (pts > 0) {
                any = true;
                headerLore.add(MenuIcons.statBonusLine(ts.getStat(), pts * ts.getPerPoint()));
            }
        }
        if (!any) {
            headerLore.add(MenuIcons.plain(" None", ChatFormatting.DARK_GRAY));
        }

        gui.setSlot(4, MenuIcons.button(
                Items.COMPARATOR,
                "Stats Tuning",
                ChatFormatting.GREEN,
                headerLore
        ));

        // Left 2x4 stat grid (slots 19,20,21,22 and 28,29,30,31)
        TuningStat[] stats = TuningStat.values();
        for (int i = 0; i < stats.length && i < STAT_SLOTS.length; i++) {
            TuningStat ts = stats[i];
            Stat stat = ts.getStat();
            int pts = bag.getTuningPoints(ts);
            double youHave = totalStats.get(stat);
            String perStr = MenuIcons.formatStatNumber(ts.getPerPoint());

            Component name = MenuIcons.text(stat.getIcon() + " " + stat.getDisplayName(), stat.getColor());
            List<Component> lore = new ArrayList<>();
            appendStatDesc(lore, ts);
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("You have", MenuIcons.formatStatValue(stat, youHave), stat.getColor()));
            lore.add(MenuIcons.plain("------------------------", ChatFormatting.DARK_GRAY));
            lore.add(MenuIcons.kv("Stat has", pts + " points", pts > 0 ? ChatFormatting.YELLOW : ChatFormatting.RED));
            lore.add(MenuIcons.kv("Per point", "+" + perStr + stat.getIcon(), stat.getColor()));
            lore.add(MenuIcons.kv("Points left", Integer.toString(remaining), ChatFormatting.GRAY));
            lore.add(Component.empty());
            if (pts > 0) {
                lore.add(MenuIcons.plain("Left-Click to remove a point!", ChatFormatting.AQUA));
            }
            lore.add(MenuIcons.plain("Right-Click to add a point!", ChatFormatting.YELLOW));
            if (pts > 0 || remaining >= 10) {
                lore.add(MenuIcons.plain("Hold shift for 10 points!", ChatFormatting.DARK_GRAY));
            }

            ItemStack statButton = switch (ts) {
                case CRIT_DAMAGE -> MenuIcons.texturedHead(MenuIcons.TEX_CRIT_DAMAGE, 1, name, lore, false);
                case CRIT_CHANCE -> MenuIcons.texturedHead(MenuIcons.TEX_CRIT_CHANCE, 1, name, lore, false);
                default -> MenuIcons.button(iconFor(ts), name, lore);
            };

            gui.setSlot(STAT_SLOTS[i], statButton, (p, slot, action) -> {
                int delta = switch (action) {
                    case RIGHT -> 1;
                    case SHIFT_RIGHT -> 10;
                    case LEFT -> -1;
                    case SHIFT_LEFT -> -10;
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

        // Right 2x4 Tuning Templates (#1..#4 unlocked, #5..#8 locked)
        for (int i = 0; i < TEMPLATE_SLOTS.length; i++) {
            final int templateIdx = i + 1;
            Map<String, Integer> saved = bag.getTuningTemplate(templateIdx);
            boolean currentlySelected = !saved.isEmpty() && saved.equals(bag.getTuningPoints());
            List<Component> tplLore = new ArrayList<>();
            tplLore.add(Component.empty());
            if (saved.isEmpty()) {
                tplLore.add(MenuIcons.plain("Empty template slot.", ChatFormatting.GRAY));
            } else {
                tplLore.add(MenuIcons.plain("You are loading:", ChatFormatting.GRAY));
                for (TuningStat ts : TuningStat.values()) {
                    int pts = saved.getOrDefault(ts.getId(), 0);
                    if (pts > 0) {
                        tplLore.add(MenuIcons.statBonusLine(ts.getStat(), pts * ts.getPerPoint()));
                    }
                }
            }
            tplLore.add(Component.empty());
            if (currentlySelected) {
                tplLore.add(MenuIcons.plain("Currently selected!", ChatFormatting.GREEN));
            } else if (!saved.isEmpty()) {
                tplLore.add(MenuIcons.plain("Left-click to load!", ChatFormatting.YELLOW));
            }
            tplLore.add(MenuIcons.plain("Right-click to save!", ChatFormatting.YELLOW));

            gui.setSlot(TEMPLATE_SLOTS[i], MenuIcons.texturedHead(
                    TEMPLATE_TEXTURES[i],
                    "Tuning Template #" + templateIdx,
                    currentlySelected ? ChatFormatting.GREEN : ChatFormatting.RED,
                    tplLore
            ), (p, s, action) -> {
                if (action == ServerGui.ClickAction.RIGHT) {
                    bag.saveTuningTemplate(templateIdx, bag.getTuningPoints());
                    profile.markDirty();
                } else {
                    Map<String, Integer> loaded = bag.getTuningTemplate(templateIdx);
                    if (!loaded.isEmpty()) {
                        bag.resetTuningPoints();
                        for (TuningStat ts : TuningStat.values()) {
                            int want = loaded.getOrDefault(ts.getId(), 0);
                            if (want > 0) {
                                bag.adjustTuningPoints(ts, want, maxPoints);
                            }
                        }
                        profile.markDirty();
                        StatPipeline.invalidate(p.getUUID());
                    }
                }
                open(p);
            });
        }

        for (int i = 0; i < LOCKED_TEMPLATE_SLOTS.length; i++) {
            int num = 5 + i;
            gui.setSlot(LOCKED_TEMPLATE_SLOTS[i], MenuIcons.texturedHead(
                    MenuIcons.TEX_LOCKED_SLOT,
                    "Locked Slot",
                    ChatFormatting.RED,
                    List.of(
                            MenuIcons.plain("Tuning Template #" + num, ChatFormatting.DARK_GRAY),
                            Component.empty(),
                            MenuIcons.plain("Save and load your stats tuning in", ChatFormatting.GRAY),
                            MenuIcons.plain("this convenient template slot!", ChatFormatting.GRAY),
                            Component.empty(),
                            MenuIcons.kv("Cost", "10,000 Bits", ChatFormatting.AQUA),
                            Component.empty(),
                            MenuIcons.plain("Click to purchase!", ChatFormatting.YELLOW)
                    )
            ));
        }

        // Row 5 (slots 46, 47, 48, 49)
        gui.setSlot(46, MenuIcons.button(
                Items.SADDLE,
                "Auto-assign Points",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Automatically distribute your", ChatFormatting.GRAY),
                        MenuIcons.plain("remaining tuning points based on how", ChatFormatting.GRAY),
                        MenuIcons.plain("they are currently set.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to auto-assign!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            autoAssignPoints(bag, maxPoints);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        gui.setSlot(47, MenuIcons.button(
                Items.TNT,
                "Clear Points",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Clears all of your tuning points.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to clear!", ChatFormatting.YELLOW)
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

    private static void autoAssignPoints(AccessoryBag bag, int maxPoints) {
        int remaining = Math.max(0, maxPoints - bag.getAllocatedTuningPointsTotal());
        if (remaining <= 0) {
            return;
        }
        int currentTotal = bag.getAllocatedTuningPointsTotal();
        if (currentTotal == 0) {
            int half = remaining / 2;
            bag.adjustTuningPoints(TuningStat.STRENGTH, half, maxPoints);
            bag.adjustTuningPoints(TuningStat.CRIT_DAMAGE, remaining - half, maxPoints);
            return;
        }
        Map<TuningStat, Integer> snapshot = new LinkedHashMap<>();
        for (TuningStat ts : TuningStat.values()) {
            int pts = bag.getTuningPoints(ts);
            if (pts > 0) {
                snapshot.put(ts, pts);
            }
        }
        for (Map.Entry<TuningStat, Integer> e : snapshot.entrySet()) {
            int share = (int) Math.floor((e.getValue() / (double) currentTotal) * remaining);
            if (share > 0) {
                bag.adjustTuningPoints(e.getKey(), share, maxPoints);
            }
        }
        int leftover = Math.max(0, maxPoints - bag.getAllocatedTuningPointsTotal());
        if (leftover > 0 && !snapshot.isEmpty()) {
            TuningStat top = snapshot.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(TuningStat.STRENGTH);
            bag.adjustTuningPoints(top, leftover, maxPoints);
        }
    }

    private static void appendStatDesc(List<Component> lore, TuningStat ts) {
        switch (ts) {
            case HEALTH -> {
                lore.add(MenuIcons.plain("Your Health stat increases your", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("maximum health.", ChatFormatting.GRAY));
            }
            case DEFENSE -> {
                lore.add(MenuIcons.plain("Your Defense stat reduces the", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("damage that you take from enemies.", ChatFormatting.GRAY));
            }
            case SPEED -> {
                lore.add(MenuIcons.plain("Your Speed stat increases how fast", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("you can walk.", ChatFormatting.GRAY));
            }
            case STRENGTH -> {
                lore.add(MenuIcons.plain("Strength increases the damage you", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("deal.", ChatFormatting.GRAY));
            }
            case CRIT_DAMAGE -> {
                lore.add(MenuIcons.plain("Critical Damage multiplies the damage", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("that you deal when you land a", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("Critical Hit.", ChatFormatting.GRAY));
            }
            case CRIT_CHANCE -> {
                lore.add(MenuIcons.plain("Critical Chance is the percent", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("chance that you land a Critical Hit", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("when damaging an enemy.", ChatFormatting.GRAY));
            }
            case BONUS_ATTACK_SPEED -> {
                lore.add(MenuIcons.plain("Attack Speed decreases the time", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("between hits on your opponent.", ChatFormatting.GRAY));
            }
            case INTELLIGENCE -> {
                lore.add(MenuIcons.plain("Intelligence increases the damage of", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("your magical items and your mana", ChatFormatting.GRAY));
                lore.add(MenuIcons.plain("pool.", ChatFormatting.GRAY));
            }
        }
    }

    private static Item iconFor(TuningStat ts) {
        return switch (ts) {
            case HEALTH -> Items.GOLDEN_APPLE;
            case DEFENSE -> Items.IRON_CHESTPLATE;
            case SPEED -> Items.SUGAR;
            case STRENGTH -> Items.BLAZE_POWDER;
            case CRIT_DAMAGE, CRIT_CHANCE -> Items.PLAYER_HEAD;
            case BONUS_ATTACK_SPEED -> Items.GOLDEN_AXE;
            case INTELLIGENCE -> Items.ENCHANTED_BOOK;
        };
    }
}
