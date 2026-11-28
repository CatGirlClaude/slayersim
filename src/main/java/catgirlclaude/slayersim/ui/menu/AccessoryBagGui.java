package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.MagicalPower;
import catgirlclaude.slayersim.stats.PowerStone;
import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.stats.StatBlock;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Maxwell Thaumaturgy & Accessory Bag GUI: Sandbox Magical Power controls, live Power Stone
 * stat previews, and navigation to {@link StatsTuningGui}.
 */
public final class AccessoryBagGui {

    private static final List<PowerStone> DISPLAYED_POWERS = List.of(
            PowerStone.HURTFUL,
            PowerStone.SILKY,
            PowerStone.BLOODY,
            PowerStone.SCORCHING,
            PowerStone.SIGHTED,
            PowerStone.ITCHY,
            PowerStone.SLENDER,
            PowerStone.FORTUITOUS,
            PowerStone.SHADED,
            PowerStone.SWEET,
            PowerStone.WARRIOR
    );

    private AccessoryBagGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = MagicalPower.computeEffectiveMp(bag);
        double mult = MagicalPower.computeStatsMultiplier(mp);
        int maxTuning = MagicalPower.getMaxTuningPoints(mp);
        int spentTuning = Math.min(bag.getAllocatedTuningPointsTotal(), maxTuning);
        PowerStone activeStone = PowerStone.fromId(bag.getSelectedPowerStone());

        ServerGui gui = new ServerGui(6, Component.literal("Maxwell — Thaumaturgy"));

        setMpAdjustSlot(gui, 0, 1, "-100 MP", -100, profile, bag);
        setMpAdjustSlot(gui, 0, 2, "-10 MP", -10, profile, bag);

        List<Component> overviewLore = new ArrayList<>();
        overviewLore.add(MenuIcons.plain(String.format(Locale.ROOT, "Magical Power: %,d MP", mp), ChatFormatting.GOLD));
        overviewLore.add(MenuIcons.plain(String.format(Locale.ROOT, "Stats Multiplier: %.2fx", mult), ChatFormatting.AQUA));
        overviewLore.add(MenuIcons.plain("Selected Power: " + activeStone.getDisplayName(), ChatFormatting.YELLOW));
        overviewLore.add(MenuIcons.plain("Tuning Points: " + spentTuning + "/" + maxTuning, ChatFormatting.GREEN));
        overviewLore.add(Component.empty());
        appendStatBlockLore(overviewLore, MagicalPower.computeTotalThaumaturgyStats(bag));
        gui.setSlot(0, 4, MenuIcons.button(
                Items.ENDER_CHEST,
                "Accessory Bag & Magical Power",
                ChatFormatting.GOLD,
                overviewLore
        ));

        setMpAdjustSlot(gui, 0, 6, "+10 MP", 10, profile, bag);
        setMpAdjustSlot(gui, 0, 7, "+100 MP", 100, profile, bag);

        int[] powerSlots = {19, 20, 21, 22, 23, 24, 25, 29, 30, 32, 33};
        for (int i = 0; i < DISPLAYED_POWERS.size() && i < powerSlots.length; i++) {
            PowerStone stone = DISPLAYED_POWERS.get(i);
            boolean selected = stone == activeStone;
            StatBlock preview = stone.computeStats(mp);

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain("Power Stone: " + stone.getStoneName(), ChatFormatting.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Stats at " + mp + " MP:", ChatFormatting.GRAY));
            appendStatBlockLore(lore, preview);
            if (stone.getUniqueBonusDescription() != null) {
                lore.add(Component.empty());
                lore.add(MenuIcons.plain("Unique Power Bonus:", ChatFormatting.GOLD));
                lore.add(MenuIcons.plain(" " + stone.getUniqueBonusDescription(), ChatFormatting.YELLOW));
            }
            lore.add(Component.empty());
            lore.add(MenuIcons.plain(selected ? "Currently Selected!" : "Click to select!",
                    selected ? ChatFormatting.GREEN : ChatFormatting.YELLOW));

            gui.setSlot(powerSlots[i], MenuIcons.button(
                    selected ? Items.NETHER_STAR : iconForPower(stone),
                    (selected ? "[ACTIVE] " : "") + stone.getDisplayName(),
                    selected ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE,
                    lore
            ), (p, s, a) -> {
                bag.setSelectedPowerStone(stone.getId());
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p);
            });
        }

        setMpPresetSlot(gui, 4, 1, 500, Items.IRON_INGOT, ChatFormatting.WHITE, profile, bag);
        setMpPresetSlot(gui, 4, 2, 1_000, Items.GOLD_INGOT, ChatFormatting.GOLD, profile, bag);
        setMpPresetSlot(gui, 4, 6, 1_300, Items.DIAMOND, ChatFormatting.AQUA, profile, bag);
        setMpPresetSlot(gui, 4, 7, 1_600, Items.NETHERITE_INGOT, ChatFormatting.LIGHT_PURPLE, profile, bag);

        gui.setSlot(4, 4, MenuIcons.button(
                Items.REDSTONE_TORCH,
                "Stats Tuning (" + spentTuning + "/" + maxTuning + ")",
                ChatFormatting.YELLOW,
                List.of(
                        MenuIcons.plain("Spend 1 Tuning Point per 10 Magical Power.", ChatFormatting.GRAY),
                        MenuIcons.plain("Click to open Stats Tuning!", ChatFormatting.GREEN)
                )
        ), (p, s, a) -> StatsTuningGui.open(p));

        MenuIcons.addNavigationRow(gui, 5, true);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    private static void setMpAdjustSlot(
            ServerGui gui,
            int row,
            int col,
            String label,
            int delta,
            SkyblockProfile profile,
            AccessoryBag bag
    ) {
        gui.setSlot(row, col, MenuIcons.button(
                delta > 0 ? Items.LIME_DYE : Items.RED_DYE,
                label,
                delta > 0 ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(MenuIcons.plain("Adjust Sandbox Magical Power by " + delta, ChatFormatting.GRAY))
        ), (p, s, a) -> {
            int current = MagicalPower.computeEffectiveMp(bag);
            bag.setSandboxMagicalPowerOverride(Math.max(0, current + delta));
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });
    }

    private static void setMpPresetSlot(
            ServerGui gui,
            int row,
            int col,
            int presetMp,
            Item icon,
            ChatFormatting color,
            SkyblockProfile profile,
            AccessoryBag bag
    ) {
        gui.setSlot(row, col, MenuIcons.button(
                icon,
                String.format(Locale.ROOT, "Preset: %,d MP", presetMp),
                color,
                List.of(MenuIcons.plain(String.format(Locale.ROOT, "Sets Magical Power to %,d MP", presetMp), ChatFormatting.GRAY))
        ), (p, s, a) -> {
            bag.setSandboxMagicalPowerOverride(presetMp);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });
    }

    private static void appendStatBlockLore(List<Component> lore, StatBlock stats) {
        boolean any = false;
        for (Stat stat : Stat.values()) {
            double val = stats.get(stat);
            if (Math.abs(val) < 1e-6) {
                continue;
            }
            any = true;
            String suffix = stat.isPercentage() ? "%" : "";
            String formatted = Math.abs(val - Math.rint(val)) < 1e-6
                    ? String.format(Locale.ROOT, "%.0f", val)
                    : String.format(Locale.ROOT, "%.1f", val);
            lore.add(MenuIcons.plain(" " + stat.getIcon() + " +" + formatted + suffix + " " + stat.getDisplayName(), stat.getColor()));
        }
        if (!any) {
            lore.add(MenuIcons.plain(" (No stats — increase Magical Power)", ChatFormatting.DARK_GRAY));
        }
    }

    private static Item iconForPower(PowerStone stone) {
        return switch (stone) {
            case HURTFUL -> Items.MAGMA_CREAM;
            case SILKY -> Items.STRING;
            case BLOODY -> Items.REDSTONE;
            case SCORCHING -> Items.BLAZE_POWDER;
            case SIGHTED -> Items.ENDER_EYE;
            case ITCHY -> Items.RABBIT_FOOT;
            case SLENDER -> Items.ENDER_PEARL;
            case FORTUITOUS -> Items.EMERALD;
            case SHADED -> Items.OBSIDIAN;
            case SWEET -> Items.SUGAR;
            case WARRIOR -> Items.IRON_SWORD;
            default -> Items.AMETHYST_SHARD;
        };
    }
}
