package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Jax's Arrow Shop GUI ({@code /jax} or clicking Jax in the Hub) selling all 10
 * SkyBlock Quiver arrow types directly into the player's {@link QuiverStorage}.
 */
public final class JaxShopGui {

    private static final int[] SHOP_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25
    };

    private JaxShopGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        QuiverStorage quiver = profile.getQuiverStorage();
        ArrowType active = quiver.resolveActiveArrow();

        ServerGui gui = new ServerGui(6, Component.literal("Jax's Arrow Shop"));

        gui.setSlot(4, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Jax — Archery Supply",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain(String.format(Locale.ROOT, "Purse: %,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
                        MenuIcons.plain(String.format(Locale.ROOT, "Quiver: %,d / %,d Arrows",
                                quiver.getTotalArrows(), QuiverStorage.MAX_CAPACITY), ChatFormatting.AQUA),
                        MenuIcons.plain("Active Arrow: " + (active == null ? "None" : active.getDisplayName()),
                                active == null ? ChatFormatting.RED : active.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Tip: Claim coins from Centauri (/centauri)!", ChatFormatting.DARK_GRAY)
                )
        ));

        ArrowType[] types = ArrowType.values();
        for (int i = 0; i < types.length && i < SHOP_SLOTS.length; i++) {
            ArrowType type = types[i];
            int owned = quiver.getCount(type);
            double stackPrice = type.getStackPrice64();
            double bulkPrice = stackPrice * 10.0;

            List<Component> lore = new ArrayList<>();
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Damage: +%.0f", type.getBonusDamage()), ChatFormatting.RED));
            if (type.getBonusCritChance() > 0.0) {
                lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Crit Chance: +%.0f%%", type.getBonusCritChance()), ChatFormatting.BLUE));
            }
            lore.add(MenuIcons.plain(type.getPassiveDescription(), ChatFormatting.GRAY));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "In Quiver: %,d", owned), ChatFormatting.AQUA));
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Left-Click: Buy 64 (%,.0f Coins)", stackPrice), ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "Right-Click: Buy 640 (%,.0f Coins)", bulkPrice), ChatFormatting.GOLD));
            lore.add(MenuIcons.plain("Shift-Left: Fill Quiver!", ChatFormatting.GREEN));

            gui.setSlot(SHOP_SLOTS[i], MenuIcons.button(
                    type == ArrowType.MAGMA ? Items.SPECTRAL_ARROW : Items.ARROW,
                    type.getDisplayName(),
                    type.getRarity().getColor(),
                    lore
            ), (p, s, action) -> {
                int requested = switch (action) {
                    case SHIFT_LEFT -> quiver.getRemainingCapacity();
                    case RIGHT -> 640;
                    default -> 64;
                };
                if (quiver.getRemainingCapacity() <= 0) {
                    p.sendSystemMessage(MenuIcons.plain("Your Quiver is full (" + QuiverStorage.MAX_CAPACITY + " arrows)!", ChatFormatting.RED));
                    return;
                }
                int bought = buyArrows(profile, type, requested);
                if (bought <= 0) {
                    p.sendSystemMessage(MenuIcons.plain("Not enough coins! Need coins? Open Centauri (/centauri).", ChatFormatting.RED));
                    return;
                }
                quiver.setSelectedArrow(type);
                profile.markDirty();
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.4f);
                open(p);
            });
        }

        gui.setSlot(38, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Open Quiver",
                ChatFormatting.AQUA,
                List.of(MenuIcons.plain("Select active arrow or manage Quiver", ChatFormatting.GRAY))
        ), (p, s, a) -> QuiverGui.open(p));

        gui.setSlot(42, MenuIcons.button(
                Items.TNT,
                "Clear Quiver",
                ChatFormatting.RED,
                List.of(MenuIcons.plain("Removes all stored arrows from Quiver", ChatFormatting.GRAY))
        ), (p, s, a) -> {
            quiver.clearAll();
            profile.markDirty();
            open(p);
        });

        MenuIcons.addNavigationRow(gui, 5, false);
        gui.fillEmpty(ServerGui.glassPaneFiller());
        gui.open(player);
    }

    /**
     * Pure arrow purchasing logic for Jax's Arrow Shop.
     *
     * @return number of arrows actually bought and inserted into the player's Quiver
     */
    public static int buyArrows(SkyblockProfile profile, ArrowType type, int requestedAmount) {
        if (profile == null || type == null || requestedAmount <= 0) {
            return 0;
        }
        QuiverStorage quiver = profile.getQuiverStorage();
        int room = quiver.getRemainingCapacity();
        if (room <= 0) {
            return 0;
        }
        double unitPrice = type.getPricePerArrow();
        int affordable = unitPrice <= 0.0
                ? requestedAmount
                : (int) Math.floor((profile.getPurse() + 1e-6) / unitPrice);
        int toBuy = Math.min(requestedAmount, Math.min(room, Math.max(0, affordable)));
        if (toBuy <= 0) {
            return 0;
        }
        boolean wasEmpty = quiver.getTotalArrows() == 0;
        int added = quiver.addArrows(type, toBuy);
        if (added <= 0) {
            return 0;
        }
        double totalCost = added * unitPrice;
        profile.setPurse(Math.max(0.0, profile.getPurse() - totalCost));
        if (wasEmpty) {
            quiver.setSelectedArrow(type);
        }
        return added;
    }
}
