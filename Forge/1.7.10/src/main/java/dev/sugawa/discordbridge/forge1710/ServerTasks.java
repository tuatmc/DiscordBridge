package dev.sugawa.discordbridge.forge1710;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** 1.7.10のサーバーtickへ渡す処理. 停止後は受け取らない. */
final class ServerTasks {
    /** サーバースレッドへ渡した同期処理の結果. */
    enum Outcome {
        /** 結果を受け取れた. */
        COMPLETED,
        /** 実行中に例外が発生した. */
        FAILED,
        /** 停止中またはキュー満杯のため受け付けなかった. */
        REJECTED,
        /** 開始前に取り消したため, 後から実行することはない. */
        CANCELLED,
        /** 待機は終了したが, 処理は開始済みで完了する可能性がある. */
        IN_PROGRESS
    }

    /** 同期処理の値または失敗. FAILEDの例外は表示前に秘密を除去する. */
    record CallResult<T>(Outcome outcome, T value, Throwable failure) {}

    private static final int CAPACITY = 256;
    private static final int PER_TICK = 64;

    private final Queue<Runnable> pending = new ArrayDeque<>();
    private Thread owner;

    /** 現在のスレッドをサーバースレッドとして開始する. */
    synchronized void start() {
        cancelPending();
        owner = Thread.currentThread();
    }

    /** Minecraft APIをそのまま使ってよいスレッドか. */
    synchronized boolean isOwnerThread() {
        return owner != null && owner == Thread.currentThread();
    }

    /** 空きがあれば次のサーバーtickへ追加する. */
    synchronized boolean submit(Runnable task) {
        if (owner == null || pending.size() >= CAPACITY) {
            return false;
        }
        pending.add(task);
        return true;
    }

    /** 所有スレッドなら即実行し, 他のスレッドでは上限付きキューと期限付き待機を使う. */
    <T> CallResult<T> call(Supplier<T> operation, Duration timeout) {
        if (timeout.isNegative()) {
            throw new IllegalArgumentException("Timeout must not be negative");
        }
        long nanos = timeout.toNanos();
        PendingCall<T> call = new PendingCall<>(operation);
        boolean immediate;
        synchronized (this) {
            if (owner == null) {
                return new CallResult<>(Outcome.REJECTED, null, null);
            }
            immediate = owner == Thread.currentThread();
            if (!immediate && !submit(call)) {
                return new CallResult<>(Outcome.REJECTED, null, null);
            }
        }
        if (immediate) {
            return invoke(operation);
        }
        try {
            return call.completion.get(nanos, TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            return abandon(call);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return abandon(call);
        } catch (ExecutionException e) {
            return new CallResult<>(Outcome.FAILED, null, e.getCause());
        }
    }

    private <T> CallResult<T> abandon(PendingCall<T> call) {
        if (call.cancelBeforeStart()) {
            synchronized (this) {
                pending.remove(call);
            }
        }
        return call.completion.getNow(new CallResult<>(Outcome.IN_PROGRESS, null, null));
    }

    private static <T> CallResult<T> invoke(Supplier<T> operation) {
        try {
            return new CallResult<>(Outcome.COMPLETED, operation.get(), null);
        } catch (RuntimeException | LinkageError failure) {
            return new CallResult<>(Outcome.FAILED, null, failure);
        }
    }

    /** サーバー側だけで待機中の処理を実行する. */
    void tick() {
        for (int i = 0; i < PER_TICK; i++) {
            Runnable task;
            synchronized (this) {
                if (owner == null) {
                    return;
                }
                if (owner != Thread.currentThread()) {
                    throw new IllegalStateException("Server tasks must run on the server thread");
                }
                task = pending.poll();
            }
            if (task == null) {
                return;
            }
            task.run();
        }
    }

    /** 待機中の処理を破棄し, 以降の追加を拒否する. */
    synchronized void stop() {
        owner = null;
        cancelPending();
    }

    private void cancelPending() {
        for (Runnable task : pending) {
            if (task instanceof PendingCall<?> call) {
                call.cancelBeforeStart();
            }
        }
        pending.clear();
    }

    private static final class PendingCall<T> implements Runnable {
        private enum Stage {
            PENDING,
            STARTED,
            CANCELLED
        }

        private final Supplier<T> operation;
        private final CompletableFuture<CallResult<T>> completion = new CompletableFuture<>();
        private final AtomicReference<Stage> stage = new AtomicReference<>(Stage.PENDING);

        private PendingCall(Supplier<T> operation) {
            this.operation = operation;
        }

        @Override
        public void run() {
            if (stage.compareAndSet(Stage.PENDING, Stage.STARTED)) {
                completion.complete(invoke(operation));
            }
        }

        private boolean cancelBeforeStart() {
            if (!stage.compareAndSet(Stage.PENDING, Stage.CANCELLED)) {
                return false;
            }
            completion.complete(new CallResult<>(Outcome.CANCELLED, null, null));
            return true;
        }
    }
}
