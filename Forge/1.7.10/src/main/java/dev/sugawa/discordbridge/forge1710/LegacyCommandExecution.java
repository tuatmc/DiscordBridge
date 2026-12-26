package dev.sugawa.discordbridge.forge1710;

import dev.sugawa.discordbridge.command.CommandResult;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** RCONを含む呼出元から, 権限判定ごとサーバースレッドへコマンドを渡す. */
final class LegacyCommandExecution {
    private final ServerTasks tasks;
    private final Duration timeout;
    private final Consumer<Throwable> failures;

    /** 待機期限と, 秘密を除去済みの例外の送り先を受け取る. */
    LegacyCommandExecution(ServerTasks tasks, Duration timeout, Consumer<Throwable> failures) {
        this.tasks = tasks;
        this.timeout = timeout;
        this.failures = failures;
    }

    /** 判定と変更を同じサーバースレッド上で行い, 固定文だけで待機失敗を説明する. */
    CommandResult execute(Supplier<CommandResult> action) {
        ServerTasks.CallResult<CommandResult> result = tasks.call(action, timeout);
        return switch (result.outcome()) {
            case COMPLETED -> result.value();
            case REJECTED ->
                failure("The server is stopping or its command queue is full. The command was not executed.");
            case CANCELLED ->
                failure(
                        "The command wait ended before execution. The queued command was cancelled and will not run later.");
            case IN_PROGRESS ->
                failure(
                        "The command wait ended after execution started. The settings may still change. Check the server state before retrying.");
            case FAILED -> {
                failures.accept(SafeFailure.withoutMessages(result.failure()));
                yield failure("The command failed unexpectedly. See the server log.");
            }
        };
    }

    private static CommandResult failure(String message) {
        return new CommandResult(false, List.of(message));
    }
}
