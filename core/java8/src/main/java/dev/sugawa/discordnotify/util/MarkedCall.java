package dev.sugawa.discordnotify.util;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Connects two mixins. One marks a call with its player, the other one finds the result deeper in the same call. The
 * stack trace shows whether the marked call still runs, because a mixin does not see its end after an exception or a
 * cancel by another mod. Used only on the server thread.
 */
public final class MarkedCall<P, R> {
    /** currentStack, start and the mixin. */
    private static final int FRAMES_ABOVE_MARKED = 3;

    private static final String COMMAND_LIBRARY = "com.mojang.brigadier.";

    private BiConsumer<P, R> listener = (player, result) -> {};
    private P player;
    private List<StackTraceElement> markedStack;

    /** Passes the player and the result of each call to the listener. */
    public void listen(BiConsumer<P, R> listener) {
        this.listener = listener;
    }

    /** Marks the running call. Only the mixin may be between it and this method. */
    public void start(P player) {
        List<StackTraceElement> stack = currentStack();
        this.player = player;
        this.markedStack = stack.subList(FRAMES_ABOVE_MARKED, stack.size());
    }

    /** The result appears. Ignored outside of the marked call, in a command inside of it, and after the first result. */
    public void complete(R result) {
        if (player == null) {
            return;
        }
        List<StackTraceElement> stack = currentStack();
        int depth = stack.size() - markedStack.size();
        if (!isMarkedAt(depth, stack)) {
            player = null;
        } else if (!hasCommand(stack.subList(0, depth))) {
            P actor = player;
            player = null;
            listener.accept(actor, result);
        }
    }

    /** The line in the marked method has changed, but not those in the methods that wait for it. */
    private boolean isMarkedAt(int depth, List<StackTraceElement> stack) {
        return depth > 0
                && isSameMethod(stack.get(depth), markedStack.get(0))
                && stack.subList(depth + 1, stack.size()).equals(markedStack.subList(1, markedStack.size()));
    }

    private static boolean isSameMethod(StackTraceElement one, StackTraceElement other) {
        return one.getClassName().equals(other.getClassName())
                && one.getMethodName().equals(other.getMethodName());
    }

    private static boolean hasCommand(List<StackTraceElement> frames) {
        return frames.stream().anyMatch(frame -> frame.getClassName().startsWith(COMMAND_LIBRARY));
    }

    private static List<StackTraceElement> currentStack() {
        return Arrays.asList(new Throwable().getStackTrace());
    }
}
