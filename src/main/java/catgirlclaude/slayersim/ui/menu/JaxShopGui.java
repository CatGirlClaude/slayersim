package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.QuiverStorage;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ArrowType;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.items.utility.ArrowSwapperItem;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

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

        // Slot 10: Arrow Swapper (354_forge_arrows.md)
        ItemStack swapperButton = MenuIcons.button(
                Items.PAPER,
                "Arrow Swapper",
                ChatFormatting.GREEN,
                List.of(
                        MenuIcons.plain("Select the arrow type you want to", ChatFormatting.GRAY),
                        MenuIcons.plain("take priority in your quiver.", ChatFormatting.GRAY),
                        Component.empty(),
                        MenuIcons.line(
                                MenuIcons.text("Selected: ", ChatFormatting.GREEN),
                                MenuIcons.text(active == null ? "None" : active.getDisplayName(),
                                        active == null ? ChatFormatting.RED : active.getRarity().getColor())
                        ),
                        Component.empty(),
                        MenuIcons.plain("Left-click: Previous arrow", ChatFormatting.YELLOW),
                        MenuIcons.plain("Right-click: Next arrow", ChatFormatting.YELLOW),
                        Component.empty(),
                        MenuIcons.bold("UNCOMMON", ChatFormatting.GREEN),
                        Component.empty(),
                        MenuIcons.plain("Cost", ChatFormatting.GRAY),
                        MenuIcons.plain("1,000 Coins", ChatFormatting.GOLD),
                        Component.empty(),
                        MenuIcons.plain("Click to trade!", ChatFormatting.YELLOW)
                )
        );
        swapperButton.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("hypixel_skyblock", "item/uncategorized/arrow_swapper"));
        swapperButton.set(DataComponents.TOOLTIP_STYLE, Rarity.UNCOMMON.getTooltipStyleId());
        gui.setSlot(10, swapperButton, (p, s, a) -> {
            if (profile.getPurse() + 1e-6 < 1_000.0) {
                p.sendSystemMessage(MenuIcons.plain("Not enough coins! Need 1,000 Coins (use /centauri).", ChatFormatting.RED));
                return;
            }
            profile.setPurse(Math.max(0.0, profile.getPurse() - 1_000.0));
            ItemStack swapper = ItemRegistry.createStack(ArrowSwapperItem.ID);
            if (!p.getInventory().add(swapper)) {
                p.drop(swapper, false);
            }
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.3f);
            p.sendSystemMessage(MenuIcons.plain("Purchased Arrow Swapper!", ChatFormatting.GREEN));
            open(p);
        });

        for (int i = 0; i < FORGE_ARROWS.size() && i < SHOP_SLOTS.length; i++) {
            ArrowType type = FORGE_ARROWS.get(i);
            int remaining = Math.max(0, quiver.getRemainingCapacity());

            List<Component> lore = new ArrayList<>();
            QuiverGui.appendArrowStatAndPassiveLore(lore, type);
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Added directly to your quiver!", ChatFormatting.AQUA));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Cost", ChatFormatting.GRAY));
            lore.add(formatCostLine(type, 64));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Fill Quiver Cost", ChatFormatting.GRAY));
            lore.add(formatCostLine(type, Math.max(64, remaining)));
            lore.add(Component.empty());
            lore.add(MenuIcons.plain("Click to buy into quiver!", ChatFormatting.YELLOW));
            lore.add(MenuIcons.plain("Right-click to fill quiver!", ChatFormatting.YELLOW));

            ItemStack arrowButton = MenuIcons.button(
                    Items.ARROW,
                    64,
                    MenuIcons.line(
                            MenuIcons.text(type.getDisplayName() + " ", type.getRarity().getColor()),
                            MenuIcons.text("x64", ChatFormatting.DARK_GRAY)
                    ),
                    lore,
                    type.getRarity().ordinal() >= 2
            );
            arrowButton.set(DataComponents.ITEM_MODEL, type.getItemModelId());
            arrowButton.set(DataComponents.TOOLTIP_STYLE, type.getRarity().getTooltipStyleId());
            gui.setSlot(SHOP_SLOTS[i], arrowButton, (p, s, action) -> {
                int requested = action == ServerGui.ClickAction.RIGHT
                        ? quiver.getRemainingCapacity()
                        : 64;
                if (quiver.getRemainingCapacity() <= 0) {
                    p.sendSystemMessage(MenuIcons.plain("Your Quiver is full (" + QuiverStorage.MAX_CAPACITY + " arrows)!", ChatFormatting.RED));
                    return;
                }
                int bought;
                if (type.usesItemCost()) {
                    String reqId = type.getCostItemId();
                    int available = countInventoryItems(p.getInventory(), reqId);
                    bought = buyArrowsWithMaterials(profile, type, requested, available,
                            used -> consumeInventoryItems(p.getInventory(), reqId, used));
                    if (bought <= 0) {
                        SkyblockItem reqItem = ItemRegistry.get(reqId);
                        String reqName = reqItem != null ? reqItem.getDisplayName() : reqId;
                        p.sendSystemMessage(MenuIcons.plain(
                                "You need " + type.getCostItemAmountPer64() + "x " + reqName + " (grab from /centauri)!",
                                ChatFormatting.RED
                        ));
                        return;
                    }
                } else {
                    bought = buyArrows(profile, type, requested);
                    if (bought <= 0) {
                        p.sendSystemMessage(MenuIcons.plain("Not enough coins! Need coins? Open Centauri (/centauri).", ChatFormatting.RED));
                        return;
                    }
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

    /**
     * Pure material-based arrow purchasing logic for Jax's Arrow Shop.
     *
     * @return number of arrows actually bought and inserted into the player's Quiver
     */
    public static int buyArrowsWithMaterials(
            SkyblockProfile profile,
            ArrowType type,
            int requestedAmount,
            int availableItems,
            IntConsumer consumeItems
    ) {
        if (profile == null || type == null || !type.usesItemCost() || requestedAmount <= 0 || availableItems <= 0) {
            return 0;
        }
        QuiverStorage quiver = profile.getQuiverStorage();
        int room = quiver.getRemainingCapacity();
        int targetArrows = Math.min(requestedAmount, room);
        if (targetArrows <= 0) {
            return 0;
        }

        int neededForTarget = type.getRequiredItemsForArrows(targetArrows);
        int toBuy;
        int itemCost;
        if (availableItems >= neededForTarget) {
            toBuy = targetArrows;
            itemCost = neededForTarget;
        } else {
            int maxBatches = availableItems / type.getCostItemAmountPer64();
            if (maxBatches <= 0) {
                return 0;
            }
            toBuy = Math.min(targetArrows, maxBatches * 64);
            itemCost = maxBatches * type.getCostItemAmountPer64();
        }

        boolean wasEmpty = quiver.getTotalArrows() == 0;
        int added = quiver.addArrows(type, toBuy);
        if (added <= 0) {
            return 0;
        }
        if (consumeItems != null) {
            consumeItems.accept(itemCost);
        }
        if (wasEmpty) {
            quiver.setSelectedArrow(type);
        }
        return added;
    }

    private static Component formatCostLine(ArrowType type, int arrowCount) {
        if (!type.usesItemCost()) {
            double coins = arrowCount * type.getPricePerArrow();
            return MenuIcons.plain(String.format(Locale.ROOT, "%,.0f Coins", coins), ChatFormatting.GOLD);
        }
        SkyblockItem reqItem = ItemRegistry.get(type.getCostItemId());
        String name = reqItem != null ? reqItem.getDisplayName() : type.getCostItemId();
        ChatFormatting color = reqItem != null ? reqItem.getBaseRarity().getColor() : Rarity.UNCOMMON.getColor();
        int count = type.getRequiredItemsForArrows(arrowCount);
        if (count <= 1) {
            return MenuIcons.plain(name, color);
        }
        return MenuIcons.line(
                MenuIcons.text(name + " ", color),
                MenuIcons.text("x" + count, ChatFormatting.DARK_GRAY)
        );
    }

    private static int countInventoryItems(Inventory inv, String skyblockId) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            ItemData data = ItemData.readFrom(stack);
            if (data != null && skyblockId.equalsIgnoreCase(data.id())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeInventoryItems(Inventory inv, String skyblockId, int amountToConsume) {
        int remaining = amountToConsume;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            ItemData data = ItemData.readFrom(stack);
            if (data != null && skyblockId.equalsIgnoreCase(data.id())) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }
}
