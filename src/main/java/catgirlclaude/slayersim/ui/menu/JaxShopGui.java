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
 * 1:1 Hypixel SkyBlock Jax "Forge Arrows" GUI (6x9, {@code reference/guis/354_forge_arrows.md}):
 * Arrow Swapper (10), 11x x64 arrows in slots 11..16 &amp; 19..23, empty interior slots,
 * Sell Item (49), and Open Quiver shortcut (50).
 */
public final class JaxShopGui {

    private static final List<ArrowType> FORGE_ARROWS = List.of(
            ArrowType.FLINT,
            ArrowType.REINFORCED_IRON,
            ArrowType.GOLD_TIPPED,
            ArrowType.REDSTONE_TIPPED,
            ArrowType.EMERALD_TIPPED,
            ArrowType.BOUNCY,
            ArrowType.ICY,
            ArrowType.ARMORSHRED,
            ArrowType.EXPLOSIVE,
            ArrowType.GLUE,
            ArrowType.NANSORB
    );

    private static final int[] SHOP_SLOTS = {
            11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23
    };

    private JaxShopGui() {
    }

    public static void open(ServerPlayer player) {
        SkyblockProfile profile = ProfileManager.getProfile(player);
        QuiverStorage quiver = profile.getQuiverStorage();
        ArrowType active = quiver.resolveActiveArrow();

        ServerGui gui = new ServerGui(6, Component.literal("Forge Arrows"));

        // Border frame first, leaving unused interior slots 24..25, 28..34, 37..43 empty '.' per 354_forge_arrows.md
        gui.fillBorder(ServerGui.glassPaneFiller());

        // Slot 10: Arrow Swapper
        gui.setSlot(10, MenuIcons.button(
                Items.PAPER,
                "Arrow Swapper",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Allows you to select which arrow type", ChatFormatting.GRAY),
                        MenuIcons.plain("to shoot from your Quiver.", ChatFormatting.GRAY),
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

        for (int i = 0; i < FORGE_ARROWS.size() && i < SHOP_SLOTS.length; i++) {
            ArrowType type = FORGE_ARROWS.get(i);
            double stackPrice = type.getStackPrice64();
            int remaining = Math.max(0, quiver.getRemainingCapacity());
            double fillCost = remaining * type.getPricePerArrow();

            List<Component> lore = new ArrayList<>();
            QuiverGui.appendArrowStatAndPassiveLore(lore, type);
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Added directly to your quiver!", ChatFormatting.AQUA));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "%,.0f Coins", stackPrice), ChatFormatting.GOLD));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Fill Quiver Cost", ChatFormatting.GRAY));
            lore.add(MenuIcons.plain(String.format(Locale.ROOT, "%,.0f Coins", fillCost), ChatFormatting.GOLD));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to buy into quiver!", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Right-click to fill quiver!", ChatFormatting.YELLOW));

            gui.setSlot(SHOP_SLOTS[i], MenuIcons.button(
                    Items.ARROW,
                    64,
                    MenuIcons.line(
                            MenuIcons.text(type.getDisplayName() + " ", type.getRarity().getColor()),
                            MenuIcons.text("x64", ChatFormatting.DARK_GRAY)
                    ),
                    lore,
                    type.getRarity().ordinal() >= 2
            ), (p, s, action) -> {
                int requested = action == ServerGui.ClickAction.RIGHT
                        ? quiver.getRemainingCapacity()
                        : 64;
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

        // Row 5 (slots 49 Sell Item, 50 Open Quiver)
        gui.setSlot(49, MenuIcons.button(
                Items.HOPPER,
                "Sell Item",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Click items in your inventory to", ChatFormatting.GRAY),
                        MenuIcons.plain("sell them to this Shop!", ChatFormatting.GRAY)
                )
        ));

        gui.setSlot(50, MenuIcons.texturedHead(
                MenuIcons.TEX_QUIVER,
                "Open Quiver",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Hey, it's a shortcut!", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.plain("Click to open!", ChatFormatting.YELLOW)
                )
        ), (p, s, a) -> QuiverGui.open(p));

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
