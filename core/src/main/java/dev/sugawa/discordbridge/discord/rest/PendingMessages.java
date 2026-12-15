package dev.sugawa.discordbridge.discord.rest;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/** 送信待ちの列. 閉じると, 待っているスレッドを起こす. */
final class PendingMessages {
    /** 送信待ちの上限. */
    static final int CAPACITY = 100;

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition changed = lock.newCondition();
    private final Deque<OutgoingMessage> messages = new ArrayDeque<>();
    private boolean closed;

    /** 末尾に加える. あふれて先頭を捨てたら true. 閉じた後は加えない. */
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

    /** 先頭を取り出す. 無ければ待つ. 閉じたら空. */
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

    /** 閉じられるまで長くて duration だけ待つ. 閉じたら false. */
    boolean waitUnlessClosed(Duration duration) throws InterruptedException {
        lock.lock();
        try {
            long remaining = TimeUnit.NANOSECONDS.convert(duration);
            while (!closed && remaining > 0) {
                remaining = changed.awaitNanos(remaining);
            }
            return !closed;
        } finally {
            lock.unlock();
        }
    }

    /** 閉じて, 捨てた件数を返す. 既に閉じていれば空. */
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
