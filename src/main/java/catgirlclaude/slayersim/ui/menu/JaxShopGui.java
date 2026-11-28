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
 * Hypixel SkyBlock Jax Arrow Shop GUI (6x9, {@code /jax} or clicking Jax in the Hub)
 * selling all SkyBlock Quiver arrow types directly into {@link QuiverStorage}.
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

        ServerGui gui = new ServerGui(6, Component.literal("Jax"));

        gui.setSlot(4, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Jax — Arrow Shop",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Purchase specialty arrows straight", ChatFormatting.GRAY),
                        MenuIcons.plain("into your Quiver!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Purse", String.format(Locale.ROOT, "%,.0f Coins", profile.getPurse()), ChatFormatting.GOLD),
                        MenuIcons.line(
                                MenuIcons.text("Quiver: ", ChatFormatting.GRAY),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d", quiver.getTotalArrows()), ChatFormatting.YELLOW),
                                MenuIcons.text("/", ChatFormatting.GOLD),
                                MenuIcons.text(String.format(Locale.ROOT, "%,d", QuiverStorage.MAX_CAPACITY), ChatFormatting.YELLOW)
                        ),
                        MenuIcons.kv("Selected Arrow", active == null ? "None" : active.getDisplayName(),
                                active == null ? ChatFormatting.RED : active.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Claim coins from Centauri (/centauri)!", ChatFormatting.DARK_GRAY)
                )
        ));

        ArrowType[] types = ArrowType.values();
        for (int i = 0; i < types.length && i < SHOP_SLOTS.length; i++) {
            ArrowType type = types[i];
            int owned = quiver.getCount(type);
            double stackPrice = type.getStackPrice64();
            double bulkPrice = stackPrice * 10.0;

            List<Component> lore = new ArrayList<>();
            QuiverGui.appendArrowStatAndPassiveLore(lore, type);
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
            lore.add(MenuIcons.line(
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f Coins", stackPrice), ChatFormatting.GOLD),
                    MenuIcons.text(" (64x)", ChatFormatting.DARK_GRAY)
            ));
            lore.add(MenuIcons.line(
                    MenuIcons.text(String.format(Locale.ROOT, "%,.0f Coins", bulkPrice), ChatFormatting.GOLD),
                    MenuIcons.text(" (640x)", ChatFormatting.DARK_GRAY)
            ));
            lore.add(Component.empty());
            lore.add(MenuIcons.kv("In Quiver", String.format(Locale.ROOT, "%,d", owned), ChatFormatting.AQUA));
            lore.add(MenuIcons.plain("Left-Click to buy 64!", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Right-Click to buy 640!", ChatFormatting.GOLD));
            lore.add(MenuIcons.plain("Shift-Left-Click to fill Quiver!", ChatFormatting.GREEN));

            gui.setSlot(SHOP_SLOTS[i], MenuIcons.button(
                    type == ArrowType.MAGMA ? Items.SPECTRAL_ARROW : Items.ARROW,
                    MenuIcons.text(type.getDisplayName(), type.getRarity().getColor()),
                    lore,
                    type == active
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
                List.of(
                        MenuIcons.plain("Inspect and manage all arrows", ChatFormatting.GRAY),
                        MenuIcons.plain("inside your Quiver.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> QuiverGui.open(p));

        gui.setSlot(40, MenuIcons.button(
                Items.PAPER,
                "Arrow Swapper",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Cycles your active Quiver arrow", ChatFormatting.GRAY),
                        MenuIcons.plain("through owned arrow types.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.kv("Selected", active == null ? "None" : active.getDisplayName(),
                                active == null ? ChatFormatting.RED : active.getRarity().getColor()),
                        Component.empty(),
                        MenuIcons.plain("Click to cycle arrow!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> {
            QuiverGui.cycleNextOwnedArrow(quiver);
            profile.markDirty();
            open(p);
        });

        gui.setSlot(42, MenuIcons.button(
                Items.TNT,
                "Empty Quiver",
                ChatFormatting.RED,
                List.of(
                        MenuIcons.plain("Removes all stored arrows from", ChatFormatting.GRAY),
                        MenuIcons.plain("your Quiver.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to clear!", ChatFormatting.YELLOW)
                )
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
