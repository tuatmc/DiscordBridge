package dev.sugawa.discordnotify.command.legacy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordnotify.command.CommandResult;
import dev.sugawa.discordnotify.command.CommandService;
import dev.sugawa.discordnotify.command.legacy.CommandLine.Origin;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class CommandLineTest {
    private static final String TOKEN = "secret-token";

    private final CommandLine commandLine = new CommandLine(commandService());
    private boolean playersAllowed;
    private Throwable failure;

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "help | help",
                "help channel | help channel",
                "help a b | help a b",
                "language ja-JP | setLanguage ja-JP",
                "language  ja JP | setLanguage  ja JP",
                "bottoken set a b | setBotToken a b",
                "bottoken remove | removeBotToken",
                "channel set 1 | setChannel 1",
                "channel get | getChannel",
                "channel remove | removeChannel",
                "reload | reload",
                "message chat | getMessage chat",
                "message chat enable | setMessage chat true",
                "message chat disable | setMessage chat false"
            })
    void runsEveryCommand(String input, String call) {
        assertResult(true, call, run(input, Origin.CONSOLE));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "'' | help",
                "secret-token | help",
                "Reload | help",
                "set bottoken secret-token | help",
                "bot_token set secret-token | help",
                "bottoken | help bottoken",
                "bottoken set | help bottoken",
                "bottoken secret-token | help bottoken",
                "bottoken remove secret-token | help bottoken",
                "language | help language",
                "channel | help channel",
                "channel set | help channel",
                "channel secret-token | help channel",
                "channel get secret-token | help channel",
                "reload secret-token | help reload",
                "message | help message",
                "message chat secret-token | help message",
                "message chat enable secret-token | help message"
            })
    void showsOnlyTheUsageForUnexpectedInput(String input, String call) {
        assertResult(false, call, run(input, Origin.CONSOLE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " set", " set secret-token", " remove", " secret-token", " remove secret-token"})
    void letsPlayersUseBotTokenOnlyIfAllowed(String input) {
        assertResult(false, "refused", run("bottoken" + input, Origin.PLAYER));
        playersAllowed = true;
        assertEquals(
                run("bottoken" + input, Origin.CONSOLE).toString(),
                run("bottoken" + input, Origin.PLAYER).toString());
        assertResult(
                false, "You do not have permission to use this command here.", run("bottoken" + input, Origin.OTHER));
    }

    @ParameterizedTest
    @EnumSource(Origin.class)
    void letsEveryoneUseTheRest(Origin origin) {
        assertResult(true, "reload", run("reload", origin));
    }

    @Test
    void hidesMessagesOfFailures() {
        for (Throwable error : new Throwable[] {new IllegalArgumentException(TOKEN), new NoSuchMethodError(TOKEN)}) {
            failure = error;
            assertResult(
                    false,
                    "The command failed unexpectedly. See the server log.",
                    run("bottoken set " + TOKEN, Origin.CONSOLE));
        }
        StringWriter logged = new StringWriter();
        MessageFreeError.of(new IllegalStateException(TOKEN, new RuntimeException(TOKEN)))
                .printStackTrace(new PrintWriter(logged, true));
        assertTrue(logged.toString().contains("Caused by: java.lang.Throwable: java.lang.RuntimeException"));
        assertFalse(logged.toString().contains(TOKEN));
    }

    @Test
    void doesNotLogMessagesOfFailures() {
        AtomicBoolean messageRead = new AtomicBoolean();
        failure = new IllegalStateException() {
            @Override
            public String getMessage() {
                messageRead.set(true);
                return TOKEN;
            }
        };
        run("bottoken set " + TOKEN, Origin.CONSOLE);
        assertFalse(messageRead.get());
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "'' | 'bottoken channel help language message reload'",
                "'RE' | 'reload'",
                "'help c' | 'channel'",
                "'bottoken ' | 'remove set'",
                "'bottoken s' | 'set'",
                "'bottoken set ' | ''",
                "'channel ' | 'get remove set'",
                "'language ' | ''",
                "'message ' | 'chat death'",
                "'message chat ' | 'disable enable'",
                "'message chat e' | 'enable'",
                "'message chat enable ' | ''"
            })
    void completesTheLastWord(String input, String suggestions) {
        List<String> completed = commandLine.complete(Arrays.asList(input.split(" ", -1)), Origin.PLAYER);
        assertEquals(suggestions, String.join(" ", completed));
    }

    @Test
    void neverSuggestsBotTokenToOthers() {
        assertFalse(commandLine.complete(Arrays.asList(""), Origin.OTHER).contains("bottoken"));
        assertEquals(Collections.emptyList(), commandLine.complete(Arrays.asList("bottoken", ""), Origin.OTHER));
    }

    private CommandResult run(String input, Origin origin) {
        return commandLine.run(input.isEmpty() ? Collections.emptyList() : Arrays.asList(input.split(" ")), origin);
    }

    private static void assertResult(boolean success, String line, CommandResult result) {
        assertEquals(new CommandResult(success, Collections.singletonList(line)).toString(), result.toString());
    }

    /** Answers with the called method and its arguments. */
    private CommandService commandService() {
        return (CommandService) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {CommandService.class}, (proxy, method, arguments) -> {
                    switch (method.getName()) {
                        case "botTokenRefusalForPlayers":
                            return playersAllowed ? Optional.empty() : Optional.of(result(false, "refused"));
                        case "helpTopics":
                            return Arrays.asList("help", "channel");
                        case "messageTypes":
                            return Arrays.asList("death", "chat");
                        default:
                            return call(method.getName(), arguments);
                    }
                });
    }

    private CommandResult call(String method, Object[] arguments) throws Throwable {
        if (failure != null) {
            throw failure;
        }
        StringBuilder call = new StringBuilder(method);
        for (Object argument : arguments == null ? new Object[0] : arguments) {
            call.append(' ').append(argument);
        }
        return result(true, call.toString());
    }

    private static CommandResult result(boolean success, String line) {
        return new CommandResult(success, Collections.singletonList(line));
    }
}
