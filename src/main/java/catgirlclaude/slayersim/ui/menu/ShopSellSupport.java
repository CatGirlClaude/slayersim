package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.ItemData;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.NpcPriceRegistry;
import catgirlclaude.slayersim.stats.StatPipeline;
import catgirlclaude.slayersim.ui.ScoreboardManager;
import catgirlclaude.slayersim.ui.ServerGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Reusable SkyBlock NPC / Booster Cookie shop selling, hover sell-price decoration,
 * and 10-slot LIFO buyback history system.
 *
 * <p>Any sellable {@link ServerGui} can opt in with a single call to
 * {@link #attach(ServerGui, ServerPlayer, int, Consumer)}.</p>
 */
public final class ShopSellSupport {

    public static final int DEFAULT_SELL_SLOT = 49;
    public static final int MAX_BUYBACK_HISTORY = 10;
    public static final long BUYBACK_TTL_MILLIS = 60L * 60L * 1000L;

    private static final int PLAYER_MAIN_AND_HOTBAR_SLOTS = 36;

    public record SoldItemEntry(ItemStack itemStack, double totalPrice, long soldAtMillis) {
        public SoldItemEntry {
            itemStack = itemStack == null ? ItemStack.EMPTY : itemStack.copy();
        }
    }

    private static final Map<UUID, Deque<SoldItemEntry>> BUYBACK_HISTORY = new ConcurrentHashMap<>();
    private static volatile LongSupplier clockMillis = System::currentTimeMillis;

    private ShopSellSupport() {
    }

    /**
     * Attaches the Sell Item / Buyback slot, player-inventory hover price decorator,
     * and player-inventory click-to-sell handler to {@code gui}.
     */
    public static void attach(
            ServerGui gui,
            ServerPlayer player,
            int sellSlot,
            Consumer<ServerPlayer> refreshAction
    ) {
        if (gui == null || player == null) {
            return;
        }
        gui.setSlot(
                sellSlot,
                buildSellOrBuybackSlot(player.getUUID()),
                (p, s, action) -> handleBuybackClick(p, action, refreshAction)
        );
        gui.setPlayerInventoryDisplayDecorator((p, invIndex, realStack) -> decorateForShopHover(realStack));
        gui.setPlayerInventoryClickHandler((p, invIndex, clickedStack, action) ->
                handleInventorySellClick(p, invIndex, action, refreshAction));
    }

    public static double resolveUnitSellPrice(ItemStack stack) {
        if (stack == null || stack.isEmpty() || SkyblockMenuItem.isMenuStar(stack)) {
            return 0.0;
        }
        ItemData data = ItemData.readFrom(stack);
        if (data != null) {
            return NpcPriceRegistry.getPrice(data.id());
        }
        String fallbackId = ItemRegistry.resolveItemId(stack);
        return fallbackId == null ? 0.0 : NpcPriceRegistry.getPrice(fallbackId);
    }

    public static double resolveTotalSellPrice(ItemStack stack) {
        double unit = resolveUnitSellPrice(stack);
        return unit > 0.0 ? unit * stack.getCount() : 0.0;
    }

    public static boolean isSellable(ItemStack stack) {
        return resolveUnitSellPrice(stack) > 0.0;
    }

    public static String formatCoins(double coins) {
        String formatted = MenuIcons.formatStatNumber(coins);
        return formatted + (Math.abs(coins - 1.0) < 1e-6 ? " Coin" : " Coins");
    }

    public static ItemStack decorateForShopHover(ItemStack realStack) {
        if (realStack == null || realStack.isEmpty() || SkyblockMenuItem.isMenuStar(realStack)) {
            return realStack;
        }
        ItemStack copy = realStack.copy();
        double totalPrice = resolveTotalSellPrice(copy);
        if (totalPrice > 0.0) {
            appendLoreLines(copy, List.of(
                    MenuIcons.plain("Sell Price", ChatFormatting.GRAY),
                    MenuIcons.plain(formatCoins(totalPrice), ChatFormatting.GOLD),
                    Component.empty(),
                    MenuIcons.plain("Click to sell!", ChatFormatting.YELLOW)
            ));
        } else {
            appendLoreLines(copy, List.of(
                    MenuIcons.plain("This item cannot be sold!", ChatFormatting.RED)
            ));
        }
        return copy;
    }

    public static ItemStack buildSellOrBuybackSlot(UUID playerId) {
        SoldItemEntry latest = peekBuyback(playerId);
        if (latest == null || latest.itemStack().isEmpty()) {
            return MenuIcons.button(
                    Items.HOPPER,
                    "Sell Item",
                    ChatFormatting.GREEN,
                    List.of(
                            MenuIcons.plain("Click items in your inventory to sell", ChatFormatting.GRAY),
                            MenuIcons.plain("them to this Shop!", ChatFormatting.GRAY)
                    )
            );
        }
        ItemStack icon = latest.itemStack().copy();
        appendLoreLines(icon, List.of(
                MenuIcons.plain("Cost", ChatFormatting.GRAY),
                MenuIcons.plain(formatCoins(latest.totalPrice()), ChatFormatting.GOLD),
                Component.empty(),
                MenuIcons.plain("Click to buyback!", ChatFormatting.YELLOW)
        ));
        return icon;
    }

    public static void handleInventorySellClick(
            ServerPlayer player,
            int invIndex,
            ServerGui.ClickAction action,
            Consumer<ServerPlayer> refreshAction
    ) {
        if (player == null || !isSupportedClick(action)) {
            return;
        }
        if (invIndex < 0 || invIndex >= PLAYER_MAIN_AND_HOTBAR_SLOTS || invIndex == SkyblockMenuItem.HOTBAR_SLOT) {
            return;
        }
        Inventory inventory = player.getInventory();
        ItemStack realStack = inventory.getItem(invIndex);
        if (realStack.isEmpty() || SkyblockMenuItem.isMenuStar(realStack)) {
            return;
        }
        double totalPrice = resolveTotalSellPrice(realStack);
        if (totalPrice <= 0.0) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("That item cannot be sold!", ChatFormatting.RED));
            return;
        }

        ItemStack soldCopy = realStack.copy();
        inventory.setItem(invIndex, ItemStack.EMPTY);
        inventory.setChanged();

        SkyblockProfile profile = ProfileManager.getProfile(player);
        profile.addPurse(totalPrice);
        recordSale(player.getUUID(), soldCopy, totalPrice);
        StatPipeline.invalidate(player.getUUID());

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.3f);
        player.sendSystemMessage(buildSoldMessage(soldCopy, totalPrice));
        ScoreboardManager.updatePlayer(player);
        if (refreshAction != null) {
            refreshAction.accept(player);
        }
    }

    public static void handleBuybackClick(
            ServerPlayer player,
            ServerGui.ClickAction action,
            Consumer<ServerPlayer> refreshAction
    ) {
        if (player == null || !isSupportedClick(action)) {
            return;
        }
        SoldItemEntry latest = peekBuyback(player.getUUID());
        if (latest == null || latest.itemStack().isEmpty()) {
            return;
        }
        SkyblockProfile profile = ProfileManager.getProfile(player);
        if (profile.getPurse() + 1e-6 < latest.totalPrice()) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("You don't have enough coins!", ChatFormatting.RED));
            return;
        }
        Inventory inventory = player.getInventory();
        if (!canInsertIntoContainer(inventory, latest.itemStack())) {
            MenuIcons.playErrorSound(player);
            player.sendSystemMessage(MenuIcons.plain("Your inventory is full!", ChatFormatting.RED));
            return;
        }

        SoldItemEntry popped = popBuyback(player.getUUID());
        if (popped == null) {
            return;
        }
        profile.setPurse(Math.max(0.0, profile.getPurse() - popped.totalPrice()));
        insertIntoContainer(inventory, popped.itemStack().copy());
        inventory.setChanged();
        StatPipeline.invalidate(player.getUUID());

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.4f);
        player.sendSystemMessage(buildBuybackMessage(popped.itemStack(), popped.totalPrice()));
        ScoreboardManager.updatePlayer(player);
        if (refreshAction != null) {
            refreshAction.accept(player);
        }
    }

    public static void recordSale(UUID playerId, ItemStack soldStack, double totalPrice) {
        if (playerId == null || soldStack == null || soldStack.isEmpty() || totalPrice <= 0.0) {
            return;
        }
        long now = clockMillis.getAsLong();
        Deque<SoldItemEntry> deque = BUYBACK_HISTORY.computeIfAbsent(playerId, id -> new ArrayDeque<>());
        synchronized (deque) {
            pruneExpiredLocked(deque, now);
            while (deque.size() >= MAX_BUYBACK_HISTORY) {
                deque.removeLast();
            }
            deque.addFirst(new SoldItemEntry(soldStack.copy(), totalPrice, now));
        }
    }

    public static SoldItemEntry peekBuyback(UUID playerId) {
        if (playerId == null) {
            return null;
        }
        Deque<SoldItemEntry> deque = BUYBACK_HISTORY.get(playerId);
        if (deque == null) {
            return null;
        }
        long now = clockMillis.getAsLong();
        synchronized (deque) {
            pruneExpiredLocked(deque, now);
            if (deque.isEmpty()) {
                BUYBACK_HISTORY.remove(playerId, deque);
                return null;
            }
            return deque.peekFirst();
        }
    }

    public static SoldItemEntry popBuyback(UUID playerId) {
        if (playerId == null) {
            return null;
        }
        Deque<SoldItemEntry> deque = BUYBACK_HISTORY.get(playerId);
        if (deque == null) {
            return null;
        }
        long now = clockMillis.getAsLong();
        synchronized (deque) {
            pruneExpiredLocked(deque, now);
            SoldItemEntry entry = deque.pollFirst();
            if (deque.isEmpty()) {
                BUYBACK_HISTORY.remove(playerId, deque);
            }
            return entry;
        }
    }

    public static int getBuybackHistorySize(UUID playerId) {
        if (playerId == null) {
            return 0;
        }
        Deque<SoldItemEntry> deque = BUYBACK_HISTORY.get(playerId);
        if (deque == null) {
            return 0;
        }
        long now = clockMillis.getAsLong();
        synchronized (deque) {
            pruneExpiredLocked(deque, now);
            return deque.size();
        }
    }

    public static boolean canInsertIntoContainer(Container container, ItemStack stack) {
        if (container == null || stack == null || stack.isEmpty()) {
            return false;
        }
        int remaining = stack.getCount();
        int maxStack = stack.getMaxStackSize();
        int limit = Math.min(PLAYER_MAIN_AND_HOTBAR_SLOTS, container.getContainerSize());

        for (int i = 0; i < limit && remaining > 0; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack slotStack = container.getItem(i);
            if (slotStack.isEmpty()) {
                remaining -= maxStack;
            } else if (ItemStack.isSameItemSameComponents(slotStack, stack)) {
                int space = maxStack - slotStack.getCount();
                if (space > 0) {
                    remaining -= space;
                }
            }
        }
        return remaining <= 0;
    }

    public static void insertIntoContainer(Container container, ItemStack stack) {
        if (container == null || stack == null || stack.isEmpty()) {
            return;
        }
        int remaining = stack.getCount();
        int maxStack = stack.getMaxStackSize();
        int limit = Math.min(PLAYER_MAIN_AND_HOTBAR_SLOTS, container.getContainerSize());

        for (int i = 0; i < limit && remaining > 0; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            ItemStack slotStack = container.getItem(i);
            if (!slotStack.isEmpty() && ItemStack.isSameItemSameComponents(slotStack, stack)) {
                int space = maxStack - slotStack.getCount();
                if (space > 0) {
                    int add = Math.min(remaining, space);
                    slotStack.grow(add);
                    remaining -= add;
                }
            }
        }
        for (int i = 0; i < limit && remaining > 0; i++) {
            if (i == SkyblockMenuItem.HOTBAR_SLOT) {
                continue;
            }
            if (container.getItem(i).isEmpty()) {
                int add = Math.min(remaining, maxStack);
                container.setItem(i, stack.copyWithCount(add));
                remaining -= add;
            }
        }
    }

    public static Component buildSoldMessage(ItemStack soldStack, double totalPrice) {
        return buildTransactionMessage("You sold ", soldStack, totalPrice);
    }

    public static Component buildBuybackMessage(ItemStack boughtStack, double totalPrice) {
        return buildTransactionMessage("You bought back ", boughtStack, totalPrice);
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) {
            BUYBACK_HISTORY.remove(playerId);
        }
    }

    public static void clearAll() {
        BUYBACK_HISTORY.clear();
    }

    public static void setClockForTests(LongSupplier testClock) {
        clockMillis = testClock == null ? System::currentTimeMillis : testClock;
    }

    public static void resetClock() {
        clockMillis = System::currentTimeMillis;
    }

    private static Component buildTransactionMessage(String prefix, ItemStack stack, double totalPrice) {
        MutableComponent msg = Component.literal(prefix).withStyle(ChatFormatting.GREEN)
                .append(stack.getHoverName().copy());
        if (stack.getCount() > 1) {
            msg.append(Component.literal(" x" + stack.getCount()).withStyle(ChatFormatting.DARK_GRAY));
        }
        msg.append(Component.literal(" for ").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(formatCoins(totalPrice)).withStyle(ChatFormatting.GOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GREEN));
        return msg;
    }

    private static void appendLoreLines(ItemStack stack, List<Component> toAppend) {
        ItemLore existing = stack.get(DataComponents.LORE);
        List<Component> lines = existing != null ? new ArrayList<>(existing.lines()) : new ArrayList<>();
        if (!lines.isEmpty() && !lines.getLast().getString().isEmpty()) {
            lines.add(Component.empty());
        }
        lines.addAll(toAppend);
        stack.set(DataComponents.LORE, new ItemLore(lines));
    }

    private static void pruneExpiredLocked(Deque<SoldItemEntry> deque, long now) {
        deque.removeIf(entry -> now - entry.soldAtMillis() > BUYBACK_TTL_MILLIS);
    }

    private static boolean isSupportedClick(ServerGui.ClickAction action) {
        return action == ServerGui.ClickAction.LEFT
                || action == ServerGui.ClickAction.RIGHT
                || action == ServerGui.ClickAction.SHIFT_LEFT
                || action == ServerGui.ClickAction.SHIFT_RIGHT;
    }
}
