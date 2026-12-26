package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordbridge.command.CommandResult;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class LegacyCommandExecutionTest {
    private static final CommandResult OK = new CommandResult(true, List.of("Done."));
    private final ServerTasks tasks = new ServerTasks();
    private final AtomicReference<Throwable> loggedFailure = new AtomicReference<>();

    @Test
    void ownerThreadExecutesImmediatelyWithoutWaitingForItsOwnTick() {
        tasks.start();
        AtomicReference<Thread> executed = new AtomicReference<>();
        CommandResult result = executor(Duration.ZERO).execute(() -> {
            executed.set(Thread.currentThread());
            return OK;
        });
        assertTrue(result.success());
        assertEquals(Thread.currentThread(), executed.get());
    }

    @Test
    void workerDispatchRunsTheWholePermissionOriginAndActionClosureOnTheOwner() throws InterruptedException {
        tasks.start();
        Thread owner = Thread.currentThread();
        AtomicReference<Thread> permissionThread = new AtomicReference<>();
        AtomicReference<Thread> originThread = new AtomicReference<>();
        AtomicReference<Thread> actionThread = new AtomicReference<>();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = worker(() -> result.set(executor(Duration.ofSeconds(5)).execute(() -> {
            permissionThread.set(Thread.currentThread());
            originThread.set(Thread.currentThread());
            actionThread.set(Thread.currentThread());
            return OK;
        })));
        awaitWaiting(worker);
        assertEquals(null, actionThread.get());
        tasks.tick();
        finish(worker);
        assertTrue(result.get().success());
        assertEquals(owner, permissionThread.get());
        assertEquals(owner, originThread.get());
        assertEquals(owner, actionThread.get());
    }

    @Test
    void timeoutBeforeStartCancelsTheTaskAndNeverMutatesLater() throws InterruptedException {
        tasks.start();
        AtomicInteger mutations = new AtomicInteger();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = worker(() -> result.set(executor(Duration.ZERO).execute(() -> {
            mutations.incrementAndGet();
            return OK;
        })));
        finish(worker);
        assertFalse(result.get().success());
        assertTrue(text(result.get()).contains("will not run later"));
        tasks.tick();
        assertEquals(0, mutations.get());
    }

    @Test
    void stoppingCancelsQueuedCallsAndReleasesTheirWaiters() throws InterruptedException {
        tasks.start();
        AtomicInteger mutations = new AtomicInteger();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = worker(() -> result.set(executor(Duration.ofSeconds(8)).execute(() -> {
            mutations.incrementAndGet();
            return OK;
        })));
        awaitWaiting(worker);
        tasks.stop();
        finish(worker);
        assertFalse(result.get().success());
        assertTrue(text(result.get()).contains("cancelled"));
        tasks.start();
        tasks.tick();
        assertEquals(0, mutations.get());
    }

    @Test
    void interruptionCancelsBeforeStartAndPreservesInterruptStatus() throws InterruptedException {
        tasks.start();
        AtomicInteger mutations = new AtomicInteger();
        AtomicBoolean interrupted = new AtomicBoolean();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = worker(() -> {
            result.set(executor(Duration.ofSeconds(8)).execute(() -> {
                mutations.incrementAndGet();
                return OK;
            }));
            interrupted.set(Thread.currentThread().isInterrupted());
        });
        awaitWaiting(worker);
        worker.interrupt();
        finish(worker);
        tasks.tick();
        assertFalse(result.get().success());
        assertTrue(interrupted.get());
        assertEquals(0, mutations.get());
    }

    @Test
    void aStartedCallMayCompleteAfterTimeoutAndTheReplySaysSo() throws InterruptedException {
        tasks.start();
        CountDownLatch waiterReturned = new CountDownLatch(1);
        AtomicInteger mutations = new AtomicInteger();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = worker(() -> {
            result.set(executor(Duration.ofSeconds(2)).execute(() -> {
                awaitLatch(waiterReturned);
                mutations.incrementAndGet();
                return OK;
            }));
            waiterReturned.countDown();
        });
        awaitWaiting(worker);
        tasks.tick();
        finish(worker);
        assertFalse(result.get().success());
        assertTrue(text(result.get()).contains("after execution started"));
        assertTrue(text(result.get()).contains("settings may still change"));
        assertEquals(1, mutations.get());
        tasks.tick();
        assertEquals(1, mutations.get());
    }

    @Test
    void aFullQueueRejectsOffThreadCommandsWithoutExecutingThem() throws InterruptedException {
        tasks.start();
        for (int i = 0; i < 256; i++) {
            tasks.submit(() -> {});
        }
        AtomicInteger mutations = new AtomicInteger();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = worker(() -> result.set(executor(Duration.ofSeconds(5)).execute(() -> {
            mutations.incrementAndGet();
            return OK;
        })));
        finish(worker);
        assertFalse(result.get().success());
        assertTrue(text(result.get()).contains("queue is full"));
        tasks.tick();
        assertEquals(0, mutations.get());
    }

    @Test
    void failuresOutsideTheCommandParserStillDoNotExposeSecrets() {
        tasks.start();
        CommandResult result = executor(Duration.ZERO).execute(() -> {
            throw new IllegalStateException("secret-test-value", new IllegalArgumentException("nested-secret"));
        });
        assertFalse(result.success());
        assertFalse(text(result).contains("secret"));
        assertNotNull(loggedFailure.get());
        StringWriter log = new StringWriter();
        loggedFailure.get().printStackTrace(new PrintWriter(log));
        assertFalse(log.toString().contains("secret-test-value"));
        assertFalse(log.toString().contains("nested-secret"));
        assertTrue(log.toString().contains("IllegalStateException"));
    }

    private LegacyCommandExecution executor(Duration timeout) {
        return new LegacyCommandExecution(tasks, timeout, loggedFailure::set);
    }

    private static Thread worker(Runnable operation) {
        Thread worker = new Thread(operation, "test-rcon-worker");
        worker.setDaemon(true);
        worker.start();
        return worker;
    }

    private static void awaitWaiting(Thread worker) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (worker.isAlive() && worker.getState() != Thread.State.TIMED_WAITING && System.nanoTime() < deadline) {
            Thread.sleep(1);
        }
        assertEquals(Thread.State.TIMED_WAITING, worker.getState());
    }

    private static void finish(Thread worker) throws InterruptedException {
        worker.join(2000);
        assertFalse(worker.isAlive(), "Worker did not finish within the test deadline");
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Test interrupted", e);
        }
    }

    private static String text(CommandResult result) {
        return String.join("\n", result.lines());
    }
}
