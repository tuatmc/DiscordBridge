package dev.sugawa.discordnotify.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MarkedCallTest {
    private final MarkedCall<String, String> chat = new MarkedCall<>();
    private final List<String> results = new ArrayList<>();

    @BeforeEach
    void collectResults() {
        chat.listen((player, text) -> results.add(player + ": " + text));
    }

    @Test
    void findsTheFirstResultInTheCall() {
        broadcast("Alex", () -> {
            chat.complete("hi");
            chat.complete("again");
        });
        assertEquals(Collections.singletonList("Alex: hi"), results);
    }

    @Test
    void forgetsACallWithoutResult() {
        broadcast("Alex", () -> {});
        chat.complete("from the console");
        assertEquals(Collections.emptyList(), results);
    }

    @Test
    void forgetsAFailedCall() {
        assertThrows(
                IllegalStateException.class,
                () -> broadcast("Alex", () -> {
                    throw new IllegalStateException();
                }));
        chat.complete("from the console");
        broadcast("Steve", () -> chat.complete("hello"));
        assertEquals(Collections.singletonList("Steve: hello"), results);
    }

    @Test
    void ignoresOtherThreads() {
        broadcast("Alex", () -> {
            CompletableFuture.runAsync(() -> chat.complete("log")).join();
            CompletableFuture.runAsync(() -> broadcast("Steve", () -> {})).join();
            chat.complete("hi");
        });
        assertEquals(Collections.singletonList("Alex: hi"), results);
    }

    /** Stands for the marked method of the game. */
    private void broadcast(String player, Runnable rest) {
        mixin(player);
        rest.run();
    }

    private void mixin(String player) {
        chat.start(player);
    }
}
