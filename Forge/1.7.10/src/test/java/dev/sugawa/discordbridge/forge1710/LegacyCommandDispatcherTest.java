package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordbridge.command.CommandResult;
import dev.sugawa.discordbridge.command.CommandService;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class LegacyCommandDispatcherTest {
    private final AtomicInteger requiredLevel = new AtomicInteger(3);
    private final List<String> actions = new ArrayList<>();
    private final List<Throwable> failures = new ArrayList<>();
    private final List<Thread> serviceThreads = new ArrayList<>();
    private boolean allowPlayerToken;
    private boolean tokenFailure;
    private final CommandService service = (CommandService) Proxy.newProxyInstance(
            CommandService.class.getClassLoader(), new Class<?>[] {CommandService.class}, (proxy, method, args) -> {
                serviceThreads.add(Thread.currentThread());
                return switch (method.getName()) {
                    case "requiredLevel" -> requiredLevel.get();
                    case "botTokenRefusalForPlayers" ->
                        allowPlayerToken
                                ? Optional.empty()
                                : Optional.of(
                                        new CommandResult(false, List.of("Players cannot configure the bot token.")));
                    case "helpTopics" -> List.of("help", "language", "bottoken", "channel", "reload", "message");
                    case "messageTypes" -> List.of("chat", "death");
                    case "help" -> new CommandResult(true, List.of("Usage: discordbridge help"));
                    default -> {
                        if (tokenFailure && method.getName().equals("setBotToken")) {
                            throw new IllegalArgumentException(
                                    "secret-test-value", new IllegalStateException("nested-secret-test-value"));
                        }
                        actions.add(method.getName() + ":" + Arrays.toString(args == null ? new Object[0] : args));
                        yield new CommandResult(true, List.of("Done."));
                    }
                };
            });
    private final LegacyCommandDispatcher dispatcher = new LegacyCommandDispatcher(service, failures::add);

    @Test
    void checksTheCurrentPermissionOnEveryInvocation() {
        assertTrue(execute(3, LegacyCommandDispatcher.Origin.PLAYER, "reload").success());
        requiredLevel.set(4);
        assertFalse(execute(3, LegacyCommandDispatcher.Origin.PLAYER, "reload").success());
        assertEquals(List.of("reload:[]"), actions);
    }

    @Test
    void onlyHumanConsoleOrExplicitlyAllowedPlayersMayChangeTokens() {
        assertFalse(execute(4, LegacyCommandDispatcher.Origin.AUTOMATION, "bottoken", "set", "fake")
                .success());
        assertFalse(execute(4, LegacyCommandDispatcher.Origin.PLAYER, "bottoken", "remove")
                .success());
        assertFalse(execute(3, LegacyCommandDispatcher.Origin.CONSOLE, "bottoken", "remove")
                .success());
        assertTrue(actions.isEmpty());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "bottoken", "set", "fake")
                .success());
        allowPlayerToken = true;
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.PLAYER, "bottoken", "remove")
                .success());
        assertEquals(List.of("setBotToken:[fake]", "removeBotToken:[]"), actions);
    }

    @Test
    void tokenFailuresLeakNeitherReplyNorNestedExceptionMessages() {
        tokenFailure = true;
        CommandResult result =
                execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "bottoken", "set", "secret-test-value");
        assertFalse(result.success());
        assertFalse(String.join("\n", result.lines()).contains("secret-test-value"));
        assertEquals(1, failures.size());
        StringWriter log = new StringWriter();
        failures.getFirst().printStackTrace(new PrintWriter(log));
        assertFalse(log.toString().contains("secret-test-value"));
        assertTrue(log.toString().contains("IllegalArgumentException"));
        assertTrue(log.toString().contains("IllegalStateException"));
    }

    @Test
    void malformedCommandsDoNotMutateConfigurationOrEchoTheirInput() {
        for (String[] args : List.of(
                new String[] {"bottoken", "remove", "do-not-echo"},
                new String[] {"bottoken", "set"},
                new String[] {"channel", "remove", "extra"},
                new String[] {"reload", "extra"},
                new String[] {"message", "chat", "other"},
                new String[] {"unknown", "do-not-echo"})) {
            CommandResult result = execute(4, LegacyCommandDispatcher.Origin.CONSOLE, args);
            assertFalse(result.success());
            assertFalse(String.join("\n", result.lines()).contains("do-not-echo"));
        }
        assertTrue(actions.isEmpty());
    }

    @Test
    void routesAllConfigCommandsWithoutChangingTheirArgumentValues() {
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "language", "ja_jp")
                .success());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "channel", "set", "123")
                .success());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "channel", "get")
                .success());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "channel", "remove")
                .success());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "message", "chat")
                .success());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "message", "chat", "enable")
                .success());
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE, "message", "death", "disable")
                .success());
        assertEquals(
                List.of(
                        "setLanguage:[ja_jp]",
                        "setChannel:[123]",
                        "getChannel:[]",
                        "removeChannel:[]",
                        "getMessage:[chat]",
                        "setMessage:[chat, true]",
                        "setMessage:[death, false]"),
                actions);
    }

    @Test
    void emptyInputShowsHelpAndNeverMutatesSettings() {
        assertTrue(execute(4, LegacyCommandDispatcher.Origin.CONSOLE).success());
        assertTrue(actions.isEmpty());
    }

    @Test
    void offThreadDispatchChecksOriginPermissionsAndServiceOnTheServerThread() throws InterruptedException {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        Thread owner = Thread.currentThread();
        LegacyCommandExecution execution = new LegacyCommandExecution(tasks, Duration.ofSeconds(5), failures::add);
        AtomicReference<Thread> originThread = new AtomicReference<>();
        AtomicReference<Thread> permissionThread = new AtomicReference<>();
        AtomicReference<CommandResult> result = new AtomicReference<>();
        Thread worker = new Thread(() -> result.set(execution.execute(() -> {
            originThread.set(Thread.currentThread());
            return dispatcher.execute(
                    level -> {
                        permissionThread.set(Thread.currentThread());
                        return level <= 4;
                    },
                    LegacyCommandDispatcher.Origin.CONSOLE,
                    new String[] {"bottoken", "remove"});
        })));
        worker.setDaemon(true);
        worker.start();
        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (worker.getState() != Thread.State.TIMED_WAITING && worker.isAlive() && System.nanoTime() < deadline) {
            Thread.sleep(1);
        }
        assertEquals(Thread.State.TIMED_WAITING, worker.getState());
        assertTrue(actions.isEmpty());
        tasks.tick();
        worker.join(2000);
        assertFalse(worker.isAlive());
        assertTrue(result.get().success());
        assertEquals(owner, originThread.get());
        assertEquals(owner, permissionThread.get());
        assertTrue(serviceThreads.stream().allMatch(thread -> thread == owner));
        assertEquals(List.of("removeBotToken:[]"), actions);
    }

    private CommandResult execute(int level, LegacyCommandDispatcher.Origin origin, String... args) {
        return dispatcher.execute(required -> level >= required, origin, args);
    }
}
