package dev.sugawa.discordnotify.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.CommandNode;
import dev.sugawa.discordnotify.command.CommandResult;
import dev.sugawa.discordnotify.command.CommandService;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.commands.HelpCommand;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BridgeCommandsTest {
    private static final String TOKEN = "secret-token";

    private final List<String> calls = new ArrayList<>();
    private final List<String> shown = new ArrayList<>();
    private final List<CommandSourceStack> players = new ArrayList<>();
    private int requiredLevel = 3;
    private boolean playersAllowed;
    private Throwable failure;
    private Commands commands;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @BeforeEach
    void register() {
        commands = new Commands(dispatcher -> {
            BridgeCommands.register(dispatcher, commandService(), players::contains);
            HelpCommand.register(dispatcher);
            dispatcher.register(Commands.literal("lowered")
                    .redirect(
                            dispatcher.getRoot(),
                            context -> context.getSource().withPermission(LevelBasedPermissionSet.GAMEMASTER)));
        });
    }

    @Test
    void checksTheRequiredLevelEveryTime() throws CommandSyntaxException {
        assertThrows(CommandSyntaxException.class, () -> execute("discordnotify reload", gameMaster()));
        requiredLevel = 2;
        assertEquals(1, execute("discordnotify reload", gameMaster()));
    }

    @Test
    void checksThePermissionOfTheSourceChangedAfterParsing() throws CommandSyntaxException {
        requiredLevel = 2;
        assertEquals(0, execute("lowered discordnotify bottoken set " + TOKEN, console()));
        assertEquals(List.of(), calls);
    }

    @Test
    void doesNotShowTheTokenWhenTheServiceThrows() throws CommandSyntaxException {
        failure = new IllegalArgumentException("invalid " + TOKEN);
        assertEquals(0, execute("discordnotify bottoken set " + TOKEN, console()));
        assertEquals(1, shown.size());
        assertFalse(shown.getFirst().contains(TOKEN));
    }

    @Test
    void keepsRunningWhenTheLoaderApiCannotBeLinked() throws CommandSyntaxException {
        failure = new NoSuchMethodError("loader api " + TOKEN);
        assertEquals(0, execute("discordnotify reload", console()));
        assertEquals(List.of("The command failed unexpectedly. See the server log."), shown);
        failure = null;
        assertEquals(1, execute("discordnotify reload", console()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " set", " set TOKEN", " remove", " TOKEN", " remove TOKEN"})
    void refusesPlayersUnlessAllowed(String input) throws CommandSyntaxException {
        assertEquals(0, execute("discordnotify bottoken" + input.replace("TOKEN", TOKEN), player()));
        assertEquals(List.of("refused"), shown);
        assertEquals(List.of(), calls);
    }

    @Test
    void letsAllowedPlayersChangeTheToken() throws CommandSyntaxException {
        playersAllowed = true;
        assertEquals(1, execute("discordnotify bottoken set " + TOKEN, player()));
        assertEquals(1, execute("discordnotify bottoken remove", player()));
        assertEquals(List.of("setBotToken", "removeBotToken"), calls);
    }

    @Test
    void neverLetsOthersUseBotToken() throws CommandSyntaxException {
        playersAllowed = true;
        CommandSourceStack weakPlayer = player(LevelBasedPermissionSet.GAMEMASTER);
        assertThrows(CommandSyntaxException.class, () -> execute("discordnotify bottoken remove", weakPlayer));
        requiredLevel = 2;
        assertEquals(0, execute("discordnotify bottoken remove", gameMaster()));
        assertEquals(List.of(), calls);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "bottoken TOKEN",
                "bottoken remove TOKEN",
                "bot_token set TOKEN",
                "set bottoken TOKEN",
                "channel TOKEN",
                "channel get TOKEN",
                "reload TOKEN",
                "message chat TOKEN",
                "message chat enable TOKEN"
            })
    void showsOnlyTheUsageForUnexpectedInput(String input) throws CommandSyntaxException {
        assertEquals(0, execute("discordnotify " + input.replace("TOKEN", TOKEN), console()));
        assertEquals(List.of("help"), calls);
        assertEquals(List.of("done"), shown);
    }

    @Test
    void catchesUnexpectedInputOfPlayersOnlyUnderBotToken() throws CommandSyntaxException {
        playersAllowed = true;
        assertEquals(0, execute("discordnotify bottoken " + TOKEN, player()));
        assertEquals(List.of("help"), calls);
        for (String input : List.of("relaod", "reload x", "channel gte")) {
            assertThrows(CommandSyntaxException.class, () -> execute("discordnotify " + input, player()));
        }
    }

    @Test
    void stillSuggestsTheExpectedArguments() {
        assertEquals(List.of("disable", "enable"), suggestions("discordnotify message chat "));
        assertEquals(List.of("set"), suggestions("discordnotify bottoken s"));
    }

    @Test
    void hidesTheCatcherForTheConsoleWhilePlayersType() {
        assertTrue(type("discordnotify reload x").parseResults().getReader().canRead());
        assertFalse(type("discordnotify bottoken x").parseResults().getReader().canRead());
    }

    /** Forge and NeoForge send equal nodes to the client as one. */
    @Test
    void hasNoNodesEqualToThoseOfOtherCommands() {
        assertNotEquals(lastNode("help x"), lastNode("discordnotify help x"));
        assertNotEquals(lastNode("discordnotify bottoken remove"), lastNode("discordnotify channel remove"));
    }

    /** The receiver of debug function cannot be silenced. */
    @Test
    void refusesFunctionsOfTheConsole() throws CommandSyntaxException {
        CommandSource tracer = new RecordingSource() {
            @Override
            public boolean alwaysAccepts() {
                return true;
            }
        };
        for (CommandSourceStack function :
                List.of(console().withSuppressedOutput(), console().withSource(tracer))) {
            assertFalse(CommandOrigin.isEnteredByUser(function));
            assertEquals(0, execute("discordnotify bottoken remove", function));
        }
        assertEquals(List.of(), calls);
    }

    private CommandNode<SuggestionContext> lastNode(String input) {
        return type(input).parseResults().getContext().getNodes().getLast().getNode();
    }

    private List<String> suggestions(String input) {
        return type(input).computeSuggestions().join().getList().stream()
                .map(Suggestion::getText)
                .toList();
    }

    /** Parses what a player with level 4 is typing. */
    private SuggestionBox.Result type(String input) {
        return commands.suggestionBox().parse(input, (SuggestionContext) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {SuggestionContext.class},
                (proxy, method, arguments) -> LevelBasedPermissionSet.OWNER));
    }

    private int execute(String command, CommandSourceStack source) throws CommandSyntaxException {
        return commands.parseBox()
                .parse(command, new ParseContext.Simple(source.permissions(), null, null, null))
                .unpack()
                .executeAll(source, (context, success, result) -> {});
    }

    private CommandSourceStack console() {
        return source(LevelBasedPermissionSet.OWNER);
    }

    private CommandSourceStack gameMaster() {
        return source(LevelBasedPermissionSet.GAMEMASTER);
    }

    private CommandSourceStack source(LevelBasedPermissionSet permissions) {
        return new CommandSourceStack(
                new RecordingSource(), Vec3.ZERO, Vec2.ZERO, null, permissions, Component.literal("test"), null);
    }

    private CommandSourceStack player() {
        return player(LevelBasedPermissionSet.ADMIN);
    }

    private CommandSourceStack player(LevelBasedPermissionSet permissions) {
        CommandSourceStack player = source(permissions);
        players.add(player);
        return player;
    }

    private CommandService commandService() {
        return (CommandService) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {CommandService.class}, (proxy, method, arguments) -> {
                    if (method.getName().equals("requiredLevel")) {
                        return requiredLevel;
                    }
                    if (method.getName().equals("botTokenRefusalForPlayers")) {
                        return playersAllowed
                                ? Optional.empty()
                                : Optional.of(new CommandResult(false, List.of("refused")));
                    }
                    if (failure != null) {
                        throw failure;
                    }
                    calls.add(method.getName());
                    return new CommandResult(true, List.of("done"));
                });
    }

    private class RecordingSource implements CommandSource {
        @Override
        public void sendSystemMessage(Component message) {
            shown.add(message.getString());
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return true;
        }
    }
}
