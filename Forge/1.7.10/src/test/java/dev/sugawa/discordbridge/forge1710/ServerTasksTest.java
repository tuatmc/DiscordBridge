package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class ServerTasksTest {
    @Test
    void runsWorkerSubmissionsOnlyOnServerTick() throws InterruptedException {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        Thread owner = Thread.currentThread();
        AtomicReference<Thread> executedBy = new AtomicReference<>();
        Thread worker = new Thread(() -> assertTrue(tasks.submit(() -> executedBy.set(Thread.currentThread()))));
        worker.start();
        worker.join();
        assertEquals(null, executedBy.get());
        tasks.tick();
        assertEquals(owner, executedBy.get());
    }

    @Test
    void rejectsWorkBeforeStartAndAfterStopAndDropsPendingMessages() {
        ServerTasks tasks = new ServerTasks();
        AtomicInteger calls = new AtomicInteger();
        assertFalse(tasks.submit(calls::incrementAndGet));
        tasks.start();
        assertTrue(tasks.submit(calls::incrementAndGet));
        tasks.stop();
        assertFalse(tasks.submit(calls::incrementAndGet));
        tasks.tick();
        tasks.start();
        tasks.tick();
        assertEquals(0, calls.get());
    }

    @Test
    void boundsTheQueueAndTheWorkDoneInOneTick() {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        AtomicInteger calls = new AtomicInteger();
        for (int i = 0; i < 256; i++) {
            assertTrue(tasks.submit(calls::incrementAndGet));
        }
        assertFalse(tasks.submit(calls::incrementAndGet));
        tasks.tick();
        assertEquals(64, calls.get());
        tasks.tick();
        tasks.tick();
        tasks.tick();
        assertEquals(256, calls.get());
    }

    @Test
    void rejectsDrainingFromOtherThreadsWithoutLosingQueuedWork() throws InterruptedException {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        AtomicInteger calls = new AtomicInteger();
        tasks.submit(calls::incrementAndGet);
        AtomicReference<IllegalStateException> error = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                tasks.tick();
            } catch (IllegalStateException caught) {
                error.set(caught);
            }
        });
        worker.start();
        worker.join();
        assertNotNull(error.get());
        assertEquals(0, calls.get());
        tasks.tick();
        assertEquals(1, calls.get());
    }
}
