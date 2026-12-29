package dev.sugawa.discordnotify.discord.rest;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/** Messages that wait to be sent. Closing wakes up the waiting thread. */
final class PendingMessages {
    /** The most messages that can wait. */
    static final int CAPACITY = 100;

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final Deque<OutgoingMessage> messages = new ArrayDeque<>();
    private boolean closed;

    /** Adds to the end. True if the first was dropped because it was full. Adds nothing after closing. */
    boolean add(OutgoingMessage message) {
        lock.lock();
        try {
            if (closed) {
                return false;
            }
            boolean full = messages.size() == CAPACITY;
            if (full) {
                messages.removeFirst();
            }
            messages.addLast(message);
            changed.signalAll();
            return full;
        } finally {
            lock.unlock();
        }
    }

    /** Takes the first message, or waits for one. Empty after closing. */
    Optional<OutgoingMessage> take() throws InterruptedException {
        lock.lock();
        try {
            while (!closed && messages.isEmpty()) {
                changed.await();
            }
            return Optional.ofNullable(messages.pollFirst());
        } finally {
            lock.unlock();
        }
    }

    /** Waits for the duration, or until closed. False if closed. */
    boolean waitUnlessClosed(Duration duration) throws InterruptedException {
        lock.lock();
        try {
            long remaining = TimeUnit.MILLISECONDS.toNanos(duration.toMillis());
            while (!closed && remaining > 0) {
                remaining = changed.awaitNanos(remaining);
            }
            return !closed;
        } finally {
            lock.unlock();
        }
    }

    /** Closes and returns the number of dropped messages. Empty if already closed. */
    Optional<Integer> close() {
        lock.lock();
        try {
            if (closed) {
                return Optional.empty();
            }
            closed = true;
            int discarded = messages.size();
            messages.clear();
            changed.signalAll();
            return Optional.of(discarded);
        } finally {
            lock.unlock();
        }
    }
}
