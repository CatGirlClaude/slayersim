package catgirlclaude.slayersim.world;

import catgirlclaude.slayersim.Slayersim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Thread-safe queue of deferred post-join actions keyed by player UUID.
 * <p>
 * {@code MinecraftServer.execute(...)} runs synchronously when invoked from the server thread
 * (such as inside {@code ServerPlayConnectionEvents.JOIN} / {@code PlayerList.placeNewPlayer}),
 * so cross-dimension warps must be queued here and drained on the next server tick instead.
 */
public final class PendingJoinQueue {

    private static final Map<UUID, Runnable> PENDING = new LinkedHashMap<>();

    private PendingJoinQueue() {
    }

    /**
     * Schedules or replaces a deferred join task for the given player.
     * Never executes {@code task} synchronously.
     */
    public static synchronized void schedule(UUID playerId, Runnable task) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(task, "task");
        PENDING.put(playerId, task);
    }

    /**
     * Cancels any pending join task for the given player.
     */
    public static synchronized void cancel(UUID playerId) {
        if (playerId != null) {
            PENDING.remove(playerId);
        }
    }

    /**
     * Atomically snapshots and clears all queued tasks, then executes them in FIFO order.
     * Exceptions from individual tasks are logged so remaining tasks continue executing.
     */
    public static void drainAll() {
        List<Runnable> tasks;
        synchronized (PendingJoinQueue.class) {
            if (PENDING.isEmpty()) {
                return;
            }
            tasks = new ArrayList<>(PENDING.values());
            PENDING.clear();
        }

        for (Runnable task : tasks) {
            try {
                task.run();
            } catch (Throwable t) {
                Slayersim.LOGGER.error("Failed executing deferred join task", t);
            }
        }
    }

    /**
     * Discards all queued join tasks without executing them.
     */
    public static synchronized void clear() {
        PENDING.clear();
    }

    /**
     * Returns the number of currently queued tasks.
     */
    public static synchronized int size() {
        return PENDING.size();
    }

    /**
     * Returns whether a task is currently queued for the given player.
     */
    public static synchronized boolean hasPending(UUID playerId) {
        return playerId != null && PENDING.containsKey(playerId);
    }
}
