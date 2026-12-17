package dev.sugawa.discordbridge.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import dev.sugawa.discordbridge.command.CommandResult;
import dev.sugawa.discordbridge.command.CommandService;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BridgeCommandsTest {
    private static final String TOKEN = "secret-token";

    private final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
    private final List<String> calls = new ArrayList<>();
    private final List<String> shown = new ArrayList<>();
    private final List<CommandSourceStack> players = new ArrayList<>();
    private int requiredLevel = 3;
    private boolean playersAllowed;
    private RuntimeException failure;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @BeforeEach
    void register() {
        BridgeCommands.register(dispatcher, commandService(), players::contains);
        dispatcher.register(Commands.literal("lowered")
                .redirect(
                        dispatcher.getRoot(),
                        context -> context.getSource().withPermission(LevelBasedPermissionSet.GAMEMASTER)));
    }

    @Test
    void checksTheRequiredLevelEveryTime() throws CommandSyntaxException {
        assertThrows(CommandSyntaxException.class, () -> execute("discordbridge reload", gameMaster()));
        requiredLevel = 2;
        assertEquals(1, execute("discordbridge reload", gameMaster()));
    }

    @Test
    void checksThePermissionOfTheSourceChangedAfterParsing() throws CommandSyntaxException {
        requiredLevel = 2;
        assertEquals(0, execute("lowered discordbridge bottoken set " + TOKEN, console()));
        assertEquals(List.of(), calls);
    }

    @Test
    void doesNotShowTheTokenWhenTheServiceThrows() throws CommandSyntaxException {
        failure = new IllegalArgumentException("invalid " + TOKEN);
        assertEquals(0, execute("discordbridge bottoken set " + TOKEN, console()));
        assertEquals(1, shown.size());
        assertFalse(shown.getFirst().contains(TOKEN));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " set", " set TOKEN", " remove", " TOKEN", " remove TOKEN"})
    void refusesPlayersUnlessAllowed(String input) throws CommandSyntaxException {
        assertEquals(0, execute("discordbridge bottoken" + input.replace("TOKEN", TOKEN), player()));
        assertEquals(List.of("refused"), shown);
        assertEquals(List.of(), calls);
    }

    @Test
    void letsAllowedPlayersChangeTheToken() throws CommandSyntaxException {
        playersAllowed = true;
        assertEquals(1, execute("discordbridge bottoken set " + TOKEN, player()));
        assertEquals(1, execute("discordbridge bottoken remove", player()));
        assertEquals(List.of("setBotToken", "removeBotToken"), calls);
    }

    @Test
    void neverLetsOthersUseBotToken() {
        playersAllowed = true;
        CommandSourceStack weakPlayer = player(LevelBasedPermissionSet.GAMEMASTER);
        assertThrows(CommandSyntaxException.class, () -> execute("discordbridge bottoken remove", weakPlayer));
        requiredLevel = 2;
        assertThrows(CommandSyntaxException.class, () -> execute("discordbridge bottoken remove", gameMaster()));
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
        assertEquals(0, execute("discordbridge " + input.replace("TOKEN", TOKEN), console()));
        assertEquals(List.of("help"), calls);
        assertEquals(List.of("done"), shown);
    }

    @Test
    void catchesUnexpectedInputOfPlayersOnlyUnderBotToken() throws CommandSyntaxException {
        playersAllowed = true;
        assertEquals(0, execute("discordbridge bottoken " + TOKEN, player()));
        assertEquals(List.of("help"), calls);
        for (String input : List.of("relaod", "reload x", "channel gte")) {
            assertThrows(CommandSyntaxException.class, () -> execute("discordbridge " + input, player()));
        }
    }

    @Test
    void stillSuggestsTheExpectedArguments() {
        assertEquals(List.of("disable", "enable"), suggestions("discordbridge message chat "));
        assertEquals(List.of("set"), suggestions("discordbridge bottoken s"));
    }

    private List<String> suggestions(String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, console())).join().getList().stream()
                .map(Suggestion::getText)
                .toList();
    }

    private int execute(String command, CommandSourceStack source) throws CommandSyntaxException {
        return dispatcher.execute(command, source);
    }

    private CommandSourceStack console() {
        return source(LevelBasedPermissionSet.OWNER);
    }

    private CommandSourceStack gameMaster() {
        return source(LevelBasedPermissionSet.GAMEMASTER);
    }

    private CommandSourceStack source(LevelBasedPermissionSet permissions) {
        return Commands.createCompilationContext(permissions).withSource(new RecordingSource());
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

    private final class RecordingSource implements CommandSource {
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
