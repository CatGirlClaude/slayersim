package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.TuningStat;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1:1 Hypixel SkyBlock Maxwell "Accessory Bag Thaumaturgy" GUI ({@code reference/guis/357_accessory_bag_thaumaturgy.md})
 * and "(1/1) Accessory Bag" view ({@code reference/guis/214_1_6_accessory_bag.md}).
 */
public final class AccessoryBagGui {

    private static final List<PowerStone> DISPLAYED_POWERS = List.of(
            PowerStone.NONE,
            PowerStone.SCORCHING,
            PowerStone.SLENDER,
            PowerStone.HURTFUL,
            PowerStone.BLOODY,
            PowerStone.ITCHY,
            PowerStone.SHADED,
            PowerStone.SIGHTED,
            PowerStone.SILKY,
            PowerStone.FORTUITOUS,
            PowerStone.SWEET,
            PowerStone.WARRIOR
    );

    private static final int[] POWER_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41
    };

    private AccessoryBagGui() {
    }

    /**
     * Opens 1:1 "Accessory Bag Thaumaturgy" (6x9, {@code reference/guis/357_accessory_bag_thaumaturgy.md}).
     */
    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        int maxTuning = MagicalPower.getMaxTuningPoints(mp);
        int spentTuning = bag.getAllocatedTuningPointsTotal();
        int remaining = Math.max(0, maxTuning - spentTuning);
        PowerStone activeStone = PowerStone.fromId(bag.getSelectedPowerStone());

        ServerGui gui = new ServerGui(6, Component.literal("Accessory Bag Thaumaturgy"));

        // Interior power stone grid (slots 10..41)
        for (int i = 0; i < DISPLAYED_POWERS.size() && i < POWER_SLOTS.length; i++) {
            PowerStone stone = DISPLAYED_POWERS.get(i);
            boolean selected = stone == activeStone;
            StatBlock preview = stone.computeStats(mp);

            List<Component> lore = new ArrayList<>();
            boolean starter = "Starter Power".equalsIgnoreCase(stone.getStoneName());
            if (stone == PowerStone.NONE) {
                lore.add(MenuIcons.plain("Clear your active Power Stone.", ChatFormatting.GRAY));
            } else {
                lore.add(MenuIcons.plain(starter ? "Starter Power" : "Power Stone", ChatFormatting.DARK_GRAY));
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Stats:", ChatFormatting.GRAY));
                appendStatBlockLore(lore, preview);
                if (stone.getUniqueBonusDescription() != null) {
                    lore.add(Component.empty());
                    lore.add(MenuIcons.plain("Unique Power Bonus:", ChatFormatting.GRAY));
                    lore.add(MenuIcons.plain(stone.getUniqueBonusDescription(), ChatFormatting.GOLD));
                }
                lore.add(Component.empty());
                lore.add(MenuIcons.kv("You have", String.format(Locale.ROOT, "%,d Accessory Power", mp), ChatFormatting.GOLD));
            }
            lore.add(Component.empty());
            lore.add(selected
                    ? MenuIcons.plain("Power is selected!", ChatFormatting.GREEN)
                    : MenuIcons.plain("Click to select power!", ChatFormatting.YELLOW));

            Item item = selected ? Items.LIME_STAINED_GLASS_PANE : iconForPower(stone);
            ItemStack powerButton = MenuIcons.button(
                    item,
                    MenuIcons.text(stone.getDisplayName(), ChatFormatting.GREEN),
                    lore,
                    selected
            );
            if (!selected) {
                Identifier modelId = itemModelForPower(stone);
                if (modelId != null) {
                    powerButton.set(DataComponents.ITEM_MODEL, modelId);
                }
            }
            gui.setSlot(POWER_SLOTS[i], powerButton, (p, s, a) -> {
                bag.setSelectedPowerStone(stone.getId());
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p);
            });
        }

        // Fill remaining unused power grid slots up to 41 with black panes; leave 42 & 43 empty per 357 reference
        for (int i = DISPLAYED_POWERS.size(); i < POWER_SLOTS.length; i++) {
            gui.setSlot(POWER_SLOTS[i], ServerGui.glassPaneFiller());
        }

        // Row 5 (slots 47..51): Shortcut, Breakdown, Close, Learn Power, Stats Tuning
        gui.setSlot(47, MenuIcons.texturedHead(
                MenuIcons.TEX_BAGS,
                "Accessory Bag Shortcut",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Quickly access your accessory bag", ChatFormatting.GRAY),
                        MenuIcons.plain("from right here!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> openBag(p, 0));

        List<Component> breakdownLore = new ArrayList<>();
        breakdownLore.add(MenuIcons.plain("From your bag", ChatFormatting.DARK_GRAY));
        breakdownLore.add(Component.empty());
        breakdownLore.add(MenuIcons.kv("Stored Accessories", Integer.toString(bag.getAccessoryIds().size()), ChatFormatting.GOLD));
        if (bag.getSandboxMagicalPowerOverride().isPresent()) {
            breakdownLore.add(MenuIcons.kv("Sandbox MP Override", String.format(Locale.ROOT, "%,d AP", bag.getSandboxMagicalPowerOverride().get()), ChatFormatting.LIGHT_PURPLE));
        }
        breakdownLore.add(Component.empty());
        breakdownLore.add(MenuIcons.kv("Total", String.format(Locale.ROOT, "%,d Accessory Power", mp), ChatFormatting.GOLD));
        gui.setSlot(48, MenuIcons.button(
                Items.FILLED_MAP,
                "Accessories Breakdown",
                ChatFormatting.GREEN,
                breakdownLore
        ));

        gui.setSlot(49, MenuIcons.closeButton(), (p, s, a) -> p.closeContainer());

        gui.setSlot(50, MenuIcons.texturedHead(
                MenuIcons.TEX_LEARN_POWER,
                "Learn Power From Stones",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Combine 9x identical Power Stones", ChatFormatting.GRAY),
                        MenuIcons.plain("that you may find across SkyBlock to", ChatFormatting.GRAY),
                        MenuIcons.plain("permanently unlock their power.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("All powers are unlocked in Sandbox!", ChatFormatting.GREEN)
                )
        ));

        List<Component> tuningLore = new ArrayList<>();
        tuningLore.add(MenuIcons.plain("Optimize your build to your liking by using", ChatFormatting.GRAY));
        tuningLore.add(MenuIcons.plain("Tuning Points.", ChatFormatting.GRAY));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.plain("Gain +1 Tuning Point for every:", ChatFormatting.GRAY));
        tuningLore.add(MenuIcons.plain("• 10 Accessory Power", ChatFormatting.GOLD));
        tuningLore.add(MenuIcons.plain("• 1 Accessory Enrichment", ChatFormatting.YELLOW));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.kv("Your Tuning Points", Integer.toString(maxTuning), ChatFormatting.YELLOW));
        tuningLore.add(MenuIcons.kv("Unassigned Points", Integer.toString(remaining), remaining > 0 ? ChatFormatting.RED : ChatFormatting.GREEN));
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.plain("Your tuning:", ChatFormatting.GRAY));
        boolean anyTuning = false;
        for (TuningStat ts : TuningStat.values()) {
            int pts = bag.getTuningPoints(ts);
            if (pts > 0) {
                anyTuning = true;
                tuningLore.add(MenuIcons.statBonusLine(ts.getStat(), pts * ts.getPerPoint()));
            }
        }
        if (!anyTuning) {
            tuningLore.add(MenuIcons.plain(" None", ChatFormatting.DARK_GRAY));
        }
        tuningLore.add(Component.empty());
        tuningLore.add(MenuIcons.plain("Click to view!", ChatFormatting.YELLOW));

        gui.setSlot(51, MenuIcons.button(
                Items.COMPARATOR,
                "Stats Tuning",
                ChatFormatting.GREEN,
                tuningLore
        ), (p, s, a) -> StatsTuningGui.open(p));

        // Fill Row 0, border cols (0,8), and Row 5 borders with black panes, leaving 42 & 43 empty
        gui.fillBorder(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * 1:1 "(1/N) Accessory Bag" storage view matching {@code reference/guis/214_1_6_accessory_bag.md}.
     */
    public static void openBag(ServerPlayer player, int pageIndex) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        List<String> ids = bag.getAccessoryIds();
        int totalPages = Math.max(1, (int) Math.ceil(ids.size() / 45.0));
        int page = Math.clamp(pageIndex, 0, totalPages - 1);

        ServerGui gui = new ServerGui(6, Component.literal("(" + (page + 1) + "/" + totalPages + ") Accessory Bag"));

        int start = page * 45;
        for (int i = 0; i < 45; i++) {
            int idx = start + i;
            if (idx < ids.size()) {
                String accId = ids.get(idx);
                gui.setSlot(i, MenuIcons.button(
                        Items.PLAYER_HEAD,
                        accId,
                        ChatFormatting.GREEN,
                        List.of(MenuIcons.plain("Stored Accessory", ChatFormatting.GRAY))
                ));
            }
        }

        // Row 5 (45..53)
        for (int col = 0; col < 9; col++) {
            gui.setSlot(5, col, ServerGui.glassPaneFiller());
        }
        if (page > 0) {
            gui.setSlot(45, MenuIcons.button(Items.ARROW, "Previous Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + page, ChatFormatting.YELLOW))), (p, s, a) -> openBag(p, page - 1));
        }
        gui.setSlot(47, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Need more room?",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("You can expand your Accessory Bag", ChatFormatting.GRAY),
                        MenuIcons.plain("via Redstone Collection or Jacobus!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Stored Accessories", Integer.toString(ids.size()), ChatFormatting.GOLD)
                )
        ));
        MenuIcons.addNavigationRow(gui, 5, "Your Bags", BagsGui::open);
        gui.setSlot(50, MenuIcons.button(
                Items.OAK_SIGN,
                "Search",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Find accessories by name!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Use /maxwell to manage Powers!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> open(p));
        gui.setSlot(51, MenuIcons.button(
                Items.HOPPER,
                "Sort",
                ChatFormatting.GREEN,
                List.of(
                        Component.empty(),
                        MenuIcons.plain("▶ Rarity", ChatFormatting.AQUA),
                        MenuIcons.plain("  Game Stage", ChatFormatting.GRAY),
                        MenuIcons.plain("  Alphabetical", ChatFormatting.GRAY)
                )
        ));
        if (page + 1 < totalPages) {
            gui.setSlot(53, MenuIcons.button(Items.ARROW, "Next Page", ChatFormatting.GREEN,
                    List.of(MenuIcons.plain("Page " + (page + 2), ChatFormatting.YELLOW))), (p, s, a) -> openBag(p, page + 1));
        }

        gui.open(player);
    }

    public static void appendStatBlockLore(List<Component> lore, StatBlock stats) {
        boolean any = false;
        for (Stat stat : Stat.values()) {
            double val = stats.get(stat);
            if (Math.abs(val) < 1e-6) {
                continue;
            }
            any = true;
            lore.add(MenuIcons.statBonusLine(stat, val));
        }
        if (!any) {
            lore.add(MenuIcons.plain(" (No stats — increase Magical Power)", ChatFormatting.DARK_GRAY));
        }
    }

    private static Item iconForPower(PowerStone stone) {
        return switch (stone) {
            case NONE -> Items.GLASS;
            case FORTUITOUS -> Items.GOLD_INGOT;
            case SWEET -> Items.BREAD;
            case WARRIOR -> Items.DIAMOND;
            default -> Items.PAPER;
        };
    }

    private static Identifier itemModelForPower(PowerStone stone) {
        String path = switch (stone) {
            case SCORCHING -> "item/power_stones/scorched_books";
            case SLENDER -> "item/power_stones/hazmat_enderman";
            case HURTFUL -> "item/power_stones/magma_urchin";
            case BLOODY -> "item/power_stones/beating_heart";
            case ITCHY -> "item/power_stones/furball";
            case SHADED -> "item/power_stones/dark_orb";
            case SIGHTED -> "item/power_stones/ender_monocle";
            case SILKY -> "item/power_stones/luxurious_spool";
            default -> null;
        };
        return path == null ? null : Identifier.fromNamespaceAndPath("hypixel_skyblock", path);
    }
}
