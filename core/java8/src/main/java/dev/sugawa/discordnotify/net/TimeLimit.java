package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Limits the total time of blocking work, including name resolution, which cannot be cancelled. */
final class TimeLimit {
    private TimeLimit() {}

    /** Runs on another thread. After a timeout or an interrupt, the caller has to close what the task waits for. */
    static <T> T call(Duration timeout, Callable<T> task) throws IOException, InterruptedException {
        FutureTask<T> result = new FutureTask<>(task);
        DaemonThreads.start("DiscordNotify-Http", result);
        try {
            return result.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new SocketTimeoutException("no response within " + timeout.toMillis() + " ms");
        } catch (ExecutionException e) {
            throw ioException(e.getCause());
        }
    }

    private static IOException ioException(Throwable cause) {
        return cause instanceof IOException
                ? (IOException) cause
                : new IOException(cause.getClass().getName(), cause);
    }
}
