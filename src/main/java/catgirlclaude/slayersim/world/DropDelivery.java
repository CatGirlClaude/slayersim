package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.collection.CollectionManager;
import catgirlclaude.slayersim.combat.MobHealthManager;
import catgirlclaude.slayersim.data.ProfileManager;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.data.StashManager;
import catgirlclaude.slayersim.items.ItemRegistry;
import catgirlclaude.slayersim.items.SkyblockItem;
import catgirlclaude.slayersim.stats.SkyblockLevelRewards;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * Centralizes SkyBlock drop delivery:
 * <ul>
 *     <li>Default behavior drops items onto the ground at the source position (broken block or slain mob).</li>
 *     <li>When the player has unlocked Auto-Pickup (SkyBlock Level {@value SkyblockLevelRewards#AUTO_PICKUP_UNLOCK_LEVEL}+),
 *         drops are inserted into their inventory first, falling back to ground drops for any overflow when full.</li>
 *     <li>Tracks pending collection credits on ground {@link ItemEntity} drops so collections advance on pickup.</li>
 * </ul>
 */
public final class DropDelivery {

    public enum DeliveryMode {
        AUTO_PICKUP,
        GROUND_DROP
    }

    public record DeliveryResult(DeliveryMode mode, int addedToInventory, int droppedOnGround) {
        public int totalDelivered() {
            return addedToInventory + droppedOnGround;
        }
    }

    public record PendingCollection(String skyblockItemId, int remainingCount) {
        public PendingCollection {
            Objects.requireNonNull(skyblockItemId, "skyblockItemId");
            remainingCount = Math.max(0, remainingCount);
        }
    }

    private record MobDeathContext(UUID entityId, ServerPlayer killer, boolean suppressVanillaDrops) {
    }

    private static final Map<UUID, PendingCollection> PENDING_COLLECTIONS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Deque<ServerPlayer>> BLOCK_BREAK_CONTEXT =
            ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<MobDeathContext> MOB_DEATH_CONTEXT = new ThreadLocal<>();

    private DropDelivery() {
    }

    // -------------------------------------------------------------------------
    // Auto-Pickup Resolution
    // -------------------------------------------------------------------------

    public static DeliveryMode resolveMode(int skyblockLevel) {
        return SkyblockLevelRewards.hasAutoPickup(skyblockLevel)
                ? DeliveryMode.AUTO_PICKUP
                : DeliveryMode.GROUND_DROP;
    }

    public static DeliveryMode resolveMode(SkyblockProfile profile) {
        return resolveMode(SkyblockLevelRewards.computeSkyblockLevel(profile));
    }

    public static boolean shouldAutoPickup(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        return SkyblockLevelRewards.hasAutoPickup(ProfileManager.getProfile(player));
    }

    // -------------------------------------------------------------------------
    // Pure Stack Splitting, Positioning & Orchestration
    // -------------------------------------------------------------------------

    public static List<Integer> splitStackCounts(int totalCount, int maxStackSize) {
        if (totalCount <= 0) {
            return List.of();
        }
        int step = Math.max(1, maxStackSize);
        List<Integer> chunks = new ArrayList<>();
        int remaining = totalCount;
        while (remaining > 0) {
            int chunk = Math.min(remaining, step);
            chunks.add(chunk);
            remaining -= chunk;
        }
        return List.copyOf(chunks);
    }

    public static DeliveryResult deliverWithHandlers(
            DeliveryMode mode,
            int totalCount,
            int maxStackSize,
            IntUnaryOperator inventoryInserter,
            IntConsumer groundDropper
    ) {
        DeliveryMode effectiveMode = mode != null ? mode : DeliveryMode.GROUND_DROP;
        if (totalCount <= 0) {
            return new DeliveryResult(effectiveMode, 0, 0);
        }
        int added = 0;
        int dropped = 0;
        for (int chunk : splitStackCounts(totalCount, maxStackSize)) {
            if (effectiveMode == DeliveryMode.AUTO_PICKUP && inventoryInserter != null) {
                int inserted = Math.clamp(inventoryInserter.applyAsInt(chunk), 0, chunk);
                added += inserted;
                int overflow = chunk - inserted;
                if (overflow > 0) {
                    if (groundDropper != null) {
                        groundDropper.accept(overflow);
                    }
                    dropped += overflow;
                }
            } else {
                if (groundDropper != null) {
                    groundDropper.accept(chunk);
                }
                dropped += chunk;
            }
        }
        return new DeliveryResult(effectiveMode, added, dropped);
    }

    public static Vec3 computeBlockDropPosition(BlockPos pos, DoubleSupplier randomSignedQuarter) {
        Objects.requireNonNull(pos, "pos");
        DoubleSupplier offset = randomSignedQuarter != null ? randomSignedQuarter : () -> 0.0;
        double halfHeight = EntityTypes.ITEM.getHeight() / 2.0;
        double x = pos.getX() + 0.5 + offset.getAsDouble();
        double y = pos.getY() + 0.5 + offset.getAsDouble() - halfHeight;
        double z = pos.getZ() + 0.5 + offset.getAsDouble();
        return new Vec3(x, y, z);
    }

    private static Vec3 randomBlockDropPosition(ServerLevel level, BlockPos pos) {
        return computeBlockDropPosition(pos, () -> Mth.nextDouble(level.getRandom(), -0.25, 0.25));
    }

    // -------------------------------------------------------------------------
    // Live Drop Delivery
    // -------------------------------------------------------------------------

    public static ItemEntity spawnGroundDrop(
            ServerLevel level,
            Vec3 origin,
            ItemStack stack,
            String collectionItemId
    ) {
        if (level == null || origin == null || stack == null || stack.isEmpty()) {
            return null;
        }
        ItemStack copy = stack.copy();
        ItemEntity entity = new ItemEntity(level, origin.x, origin.y, origin.z, copy);
        entity.setDefaultPickUpDelay();
        if (!level.addFreshEntity(entity)) {
            return null;
        }
        if (collectionItemId != null && !collectionItemId.isBlank()) {
            registerPendingCollection(entity.getUUID(), collectionItemId, copy.getCount());
        }
        return entity;
    }

    public static DeliveryResult deliverBlockDrop(
            ServerLevel level,
            BlockPos pos,
            ServerPlayer player,
            SkyblockItem item,
            int totalCount,
            boolean creditCollection
    ) {
        if (level == null || pos == null || item == null || totalCount <= 0) {
            return new DeliveryResult(DeliveryMode.GROUND_DROP, 0, 0);
        }
        String collectionItemId = creditCollection ? item.getSkyblockId() : null;
        return deliverStacks(
                level,
                () -> randomBlockDropPosition(level, pos),
                player,
                item::createItemStack,
                totalCount,
                collectionItemId
        );
    }

    public static DeliveryResult deliverMobDrop(
            ServerLevel level,
            Vec3 origin,
            ServerPlayer player,
            Supplier<ItemStack> stackFactory,
            int totalCount,
            String collectionItemId
    ) {
        if (level == null || origin == null || stackFactory == null || totalCount <= 0) {
            return new DeliveryResult(DeliveryMode.GROUND_DROP, 0, 0);
        }
        return deliverStacks(level, () -> origin, player, stackFactory, totalCount, collectionItemId);
    }

    public static DeliveryResult deliverMobDrop(
            ServerLevel level,
            Vec3 origin,
            ServerPlayer player,
            SkyblockItem item,
            int totalCount,
            boolean creditCollection
    ) {
        if (item == null) {
            return new DeliveryResult(DeliveryMode.GROUND_DROP, 0, 0);
        }
        String collectionItemId = creditCollection ? item.getSkyblockId() : null;
        return deliverMobDrop(level, origin, player, item::createItemStack, totalCount, collectionItemId);
    }

    public static DeliveryResult deliverMobDropStack(
            ServerLevel level,
            Vec3 origin,
            ServerPlayer player,
            ItemStack stack,
            boolean creditCollection
    ) {
        if (stack == null || stack.isEmpty()) {
            return new DeliveryResult(DeliveryMode.GROUND_DROP, 0, 0);
        }
        ItemStack template = stack.copy();
        int totalCount = template.getCount();
        template.setCount(1);
        String collectionItemId = creditCollection ? ItemRegistry.resolveItemId(template) : null;
        return deliverMobDrop(level, origin, player, template::copy, totalCount, collectionItemId);
    }

    private static DeliveryResult deliverStacks(
            ServerLevel level,
            Supplier<Vec3> originSupplier,
            ServerPlayer player,
            Supplier<ItemStack> stackFactory,
            int totalCount,
            String collectionItemId
    ) {
        DeliveryMode mode = (player != null && shouldAutoPickup(player))
                ? DeliveryMode.AUTO_PICKUP
                : DeliveryMode.GROUND_DROP;
        ItemStack probe = stackFactory.get();
        if (probe == null || probe.isEmpty()) {
            return new DeliveryResult(mode, 0, 0);
        }
        int maxStackSize = Math.max(1, probe.getMaxStackSize());
        return deliverWithHandlers(
                mode,
                totalCount,
                maxStackSize,
                chunk -> {
                    ItemStack stack = stackFactory.get();
                    if (stack == null || stack.isEmpty()) {
                        return 0;
                    }
                    stack.setCount(chunk);
                    int before = stack.getCount();
                    player.getInventory().add(stack);
                    int inserted = before - stack.getCount();
                    if (inserted > 0 && collectionItemId != null && !collectionItemId.isBlank()) {
                        CollectionManager.onItemCollected(player, collectionItemId, inserted);
                    }
                    return inserted;
                },
                chunk -> {
                    ItemStack stack = stackFactory.get();
                    if (stack == null || stack.isEmpty()) {
                        return;
                    }
                    stack.setCount(chunk);
                    if (mode == DeliveryMode.AUTO_PICKUP) {
                        StashManager.stashItem(player, stack, true);
                        if (collectionItemId != null && !collectionItemId.isBlank()) {
                            CollectionManager.onItemCollected(player, collectionItemId, chunk);
                        }
                    } else {
                        spawnGroundDrop(level, originSupplier.get(), stack, collectionItemId);
                    }
                }
        );
    }

    // -------------------------------------------------------------------------
    // Pending Ground-Drop Collection Tracking
    // -------------------------------------------------------------------------

    public static void registerPendingCollection(UUID entityId, String skyblockItemId, int count) {
        if (entityId == null || skyblockItemId == null || skyblockItemId.isBlank() || count <= 0) {
            return;
        }
        PENDING_COLLECTIONS.put(entityId, new PendingCollection(skyblockItemId, count));
    }

    public static PendingCollection getPendingCollection(UUID entityId) {
        return entityId == null ? null : PENDING_COLLECTIONS.get(entityId);
    }

    public static PendingCollection consumePendingCollection(UUID entityId, int pickedUpCount) {
        if (entityId == null || pickedUpCount <= 0) {
            return null;
        }
        final PendingCollection[] creditedOut = new PendingCollection[1];
        PENDING_COLLECTIONS.computeIfPresent(entityId, (id, existing) -> {
            int credited = Math.min(pickedUpCount, existing.remainingCount());
            if (credited <= 0) {
                return existing;
            }
            creditedOut[0] = new PendingCollection(existing.skyblockItemId(), credited);
            int remaining = existing.remainingCount() - credited;
            return remaining > 0 ? new PendingCollection(existing.skyblockItemId(), remaining) : null;
        });
        return creditedOut[0];
    }

    public static void transferPendingCollection(UUID sourceId, UUID targetId, int transferredCount) {
        if (sourceId == null || targetId == null || sourceId.equals(targetId) || transferredCount <= 0) {
            return;
        }
        PendingCollection consumed = consumePendingCollection(sourceId, transferredCount);
        if (consumed == null || consumed.remainingCount() <= 0) {
            return;
        }
        PENDING_COLLECTIONS.compute(targetId, (id, existing) -> {
            if (existing == null) {
                return consumed;
            }
            if (!existing.skyblockItemId().equalsIgnoreCase(consumed.skyblockItemId())) {
                return existing;
            }
            return new PendingCollection(existing.skyblockItemId(), existing.remainingCount() + consumed.remainingCount());
        });
    }

    public static void onGroundItemPickedUp(ServerPlayer player, ItemEntity entity, int pickedUpCount) {
        if (player == null || entity == null || pickedUpCount <= 0) {
            return;
        }
        PendingCollection credited = consumePendingCollection(entity.getUUID(), pickedUpCount);
        if (credited != null && credited.remainingCount() > 0) {
            CollectionManager.onItemCollected(player, credited.skyblockItemId(), credited.remainingCount());
        }
    }

    public static void onGroundItemMerged(ItemEntity source, ItemEntity target, int transferredCount) {
        if (source == null || target == null || transferredCount <= 0) {
            return;
        }
        transferPendingCollection(source.getUUID(), target.getUUID(), transferredCount);
    }

    public static void onEntityRemoved(UUID entityId) {
        if (entityId != null) {
            PENDING_COLLECTIONS.remove(entityId);
        }
    }

    // -------------------------------------------------------------------------
    // Thread-Local Contexts for Vanilla Private-Island Blocks & Mobs
    // -------------------------------------------------------------------------

    public static void pushBlockBreakContext(ServerPlayer player) {
        if (player != null) {
            BLOCK_BREAK_CONTEXT.get().push(player);
        }
    }

    public static void popBlockBreakContext() {
        Deque<ServerPlayer> stack = BLOCK_BREAK_CONTEXT.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
        if (stack.isEmpty()) {
            BLOCK_BREAK_CONTEXT.remove();
        }
    }

    public static ServerPlayer getActiveBlockBreakPlayer() {
        Deque<ServerPlayer> stack = BLOCK_BREAK_CONTEXT.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    public static void withMobDeathDropContext(
            ServerPlayer killer,
            LivingEntity target,
            boolean suppressVanillaDrops,
            Runnable action
    ) {
        Objects.requireNonNull(action, "action");
        if (target == null) {
            action.run();
            return;
        }
        MobDeathContext previous = MOB_DEATH_CONTEXT.get();
        MOB_DEATH_CONTEXT.set(new MobDeathContext(target.getUUID(), killer, suppressVanillaDrops));
        try {
            action.run();
        } finally {
            if (previous == null) {
                MOB_DEATH_CONTEXT.remove();
            } else {
                MOB_DEATH_CONTEXT.set(previous);
            }
        }
    }

    public static boolean shouldSuppressVanillaMobDrops(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        MobDeathContext ctx = MOB_DEATH_CONTEXT.get();
        if (ctx != null && ctx.entityId().equals(entity.getUUID())) {
            return ctx.suppressVanillaDrops();
        }
        MobHealthManager.SkyblockMobState state = MobHealthManager.getState(entity.getUUID());
        return state != null && state.shouldSuppressVanillaDrops();
    }

    public static ServerPlayer getActiveMobDropKiller(Entity entity) {
        if (entity == null) {
            return null;
        }
        MobDeathContext ctx = MOB_DEATH_CONTEXT.get();
        if (ctx != null && ctx.entityId().equals(entity.getUUID()) && !ctx.suppressVanillaDrops()) {
            return ctx.killer();
        }
        return null;
    }

    public static void clearAll() {
        PENDING_COLLECTIONS.clear();
        BLOCK_BREAK_CONTEXT.remove();
        MOB_DEATH_CONTEXT.remove();
    }
}
