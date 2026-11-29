package catgirlclaude.slayersim.world;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PendingJoinQueueTest {

    @BeforeEach
    @AfterEach
    void resetQueue() {
        PendingJoinQueue.clear();
    }

    @Test
    void scheduleDoesNotRunSynchronously() {
        UUID playerId = UUID.randomUUID();
        AtomicBoolean ran = new AtomicBoolean(false);

        PendingJoinQueue.schedule(playerId, () -> ran.set(true));

        assertFalse(ran.get(), "Task must not run synchronously on schedule");
        assertEquals(1, PendingJoinQueue.size());
        assertTrue(PendingJoinQueue.hasPending(playerId));

        PendingJoinQueue.drainAll();

        assertTrue(ran.get(), "Task should run when drained");
        assertEquals(0, PendingJoinQueue.size());
        assertFalse(PendingJoinQueue.hasPending(playerId));
    }

    @Test
    void drainAllRunsTasksInOrderAndEmptiesQueue() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        List<String> executed = new ArrayList<>();

        PendingJoinQueue.schedule(first, () -> executed.add("first"));
        PendingJoinQueue.schedule(second, () -> executed.add("second"));

        PendingJoinQueue.drainAll();
        assertEquals(List.of("first", "second"), executed);
        assertEquals(0, PendingJoinQueue.size());

        PendingJoinQueue.drainAll();
        assertEquals(List.of("first", "second"), executed);
    }

    @Test
    void cancelRemovesPendingTask() {
        UUID playerId = UUID.randomUUID();
        AtomicBoolean ran = new AtomicBoolean(false);

        PendingJoinQueue.schedule(playerId, () -> ran.set(true));
        PendingJoinQueue.cancel(playerId);

        assertEquals(0, PendingJoinQueue.size());
        assertFalse(PendingJoinQueue.hasPending(playerId));

        PendingJoinQueue.drainAll();
        assertFalse(ran.get());
    }

    @Test
    void rescheduleReplacesPreviousTaskForSamePlayer() {
        UUID playerId = UUID.randomUUID();
        List<String> executed = new ArrayList<>();

        PendingJoinQueue.schedule(playerId, () -> executed.add("old"));
        PendingJoinQueue.schedule(playerId, () -> executed.add("new"));

        assertEquals(1, PendingJoinQueue.size());
        PendingJoinQueue.drainAll();

        assertEquals(List.of("new"), executed);
    }

    @Test
    void clearDiscardsAllTasks() {
        AtomicBoolean ran = new AtomicBoolean(false);
        PendingJoinQueue.schedule(UUID.randomUUID(), () -> ran.set(true));

        PendingJoinQueue.clear();
        assertEquals(0, PendingJoinQueue.size());

        PendingJoinQueue.drainAll();
        assertFalse(ran.get());
    }

    @Test
    void exceptionInOneTaskDoesNotPreventSubsequentTasks() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        AtomicBoolean secondRan = new AtomicBoolean(false);

        PendingJoinQueue.schedule(first, () -> {
            throw new RuntimeException("boom");
        });
        PendingJoinQueue.schedule(second, () -> secondRan.set(true));

        PendingJoinQueue.drainAll();

        assertTrue(secondRan.get(), "Second task must still execute after first throws");
        assertEquals(0, PendingJoinQueue.size());
    }
}
