package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.AccessoryBag;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Sandbox Magical Power, Maxwell Power Stone, and Tuning Points configuration menu
 * (stat scaling formulas wired in Phase 5).
 */
public final class AccessoryBagGui {

    private static final List<String> POWER_STONES = List.of(
            "hurtful", "silky", "bloody", "scorching", "sighted", "itchy", "slender", "fortuitous"
    );

    private AccessoryBagGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        AccessoryBag bag = profile.getAccessoryBag();
        int mp = bag.getSandboxMagicalPowerOverride().orElse(0);
        int tuningPoints = mp / 10;

        ServerGui gui = new ServerGui(5, Component.literal("Accessory Bag & Thaumaturgy"));

        setMpAdjustSlot(gui, 1, 1, "-100 MP", -100, profile, bag);
        setMpAdjustSlot(gui, 1, 2, "-10 MP", -10, profile, bag);
        gui.setSlot(1, 4, MenuIcons.button(
                Items.ENDER_CHEST,
                "Magical Power: " + mp,
                ChatFormatting.GOLD,
                List.of(
                        MenuIcons.plain("Selected Power: " + bag.getSelectedPowerStone(), ChatFormatting.YELLOW),
                        MenuIcons.plain("Available Tuning Points: " + tuningPoints, ChatFormatting.AQUA),
                        MenuIcons.plain("Power Stone stat formulas activate in Phase 5.", ChatFormatting.DARK_GRAY)
                )
        ));
        setMpAdjustSlot(gui, 1, 6, "+10 MP", 10, profile, bag);
        setMpAdjustSlot(gui, 1, 7, "+100 MP", 100, profile, bag);

        // Power stone selectors on Row 2
        for (int i = 0; i < POWER_STONES.size(); i++) {
            String stone = POWER_STONES.get(i);
            boolean selected = stone.equalsIgnoreCase(bag.getSelectedPowerStone());
            int col = i + 1;
            if (col >= 9) {
                break;
            }
            gui.setSlot(2, col, MenuIcons.button(
                    selected ? Items.NETHER_STAR : Items.AMETHYST_SHARD,
                    (selected ? "[SELECTED] " : "") + capitalize(stone),
                    selected ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE,
                    List.of(MenuIcons.plain("Click to select Maxwell Power Stone", ChatFormatting.GRAY))
            ), (p, s, a) -> {
                bag.setSelectedPowerStone(stone);
                profile.markDirty();
                StatPipeline.invalidate(p.getUUID());
                open(p);
            });
        }

        // Quick presets on Row 3
        gui.setSlot(3, 3, MenuIcons.button(
                Items.GOLD_INGOT,
                "Preset: 1,000 MP",
                ChatFormatting.GOLD,
                List.of(MenuIcons.plain("Sets Sandbox Magical Power to 1,000", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            bag.setSandboxMagicalPowerOverride(1_000);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        gui.setSlot(3, 5, MenuIcons.button(
                Items.DIAMOND_BLOCK,
                "Preset: 1,500 MP",
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Sets Sandbox Magical Power to 1,500", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            bag.setSandboxMagicalPowerOverride(1_500);
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 4, true);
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
            int current = bag.getSandboxMagicalPowerOverride().orElse(0);
            bag.setSandboxMagicalPowerOverride(Math.max(0, current + delta));
            profile.markDirty();
            StatPipeline.invalidate(p.getUUID());
            open(p);
        });
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
