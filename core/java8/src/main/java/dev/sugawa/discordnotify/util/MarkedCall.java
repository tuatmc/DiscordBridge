package dev.sugawa.discordnotify.util;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Connects two mixins. One marks a call with its player, the other one finds the result deeper in the same call. The
 * stack trace shows whether the marked call still runs, because a mixin does not see its end after an exception or a
 * cancel by another mod. Each thread has its own mark, because other mods can send messages from any thread.
 */
public final class MarkedCall<P, R> {
    /** currentStack, start and the mixin. */
    private static final int FRAMES_ABOVE_MARKED = 3;

    private static final String COMMAND_LIBRARY = "com.mojang.brigadier.";

    private BiConsumer<P, R> listener = (player, result) -> {};
    private final ThreadLocal<Mark<P>> currentMark = new ThreadLocal<>();

    /** Passes the player and the result of each call to the listener. */
    public void listen(BiConsumer<P, R> listener) {
        this.listener = listener;
    }

    /** Marks the running call. Only the mixin may be between it and this method. */
    public void start(P player) {
        List<StackTraceElement> stack = currentStack();
        currentMark.set(new Mark<>(player, stack.subList(FRAMES_ABOVE_MARKED, stack.size())));
    }

    /** The result appears. Ignored outside of the marked call, in a command inside of it, and after the first result. */
    public void complete(R result) {
        Mark<P> mark = currentMark.get();
        if (mark == null) {
            return;
        }
        List<StackTraceElement> stack = currentStack();
        int depth = stack.size() - mark.stack.size();
        if (!mark.isAt(depth, stack)) {
            currentMark.remove();
        } else if (!hasCommand(stack.subList(0, depth))) {
            currentMark.remove();
            listener.accept(mark.player, result);
        }
    }

    private static boolean hasCommand(List<StackTraceElement> frames) {
        return frames.stream().anyMatch(frame -> frame.getClassName().startsWith(COMMAND_LIBRARY));
    }

    private static List<StackTraceElement> currentStack() {
        return Arrays.asList(new Throwable().getStackTrace());
    }

    /** A marked call. */
    private static final class Mark<P> {
        private final P player;
        private final List<StackTraceElement> stack;

        Mark(P player, List<StackTraceElement> stack) {
            this.player = player;
            this.stack = stack;
        }

        /** The line in the marked method has changed, but not those in the methods that wait for it. */
        boolean isAt(int depth, List<StackTraceElement> current) {
            return depth > 0
                    && isSameMethod(current.get(depth), stack.get(0))
                    && current.subList(depth + 1, current.size()).equals(stack.subList(1, stack.size()));
        }

        private static boolean isSameMethod(StackTraceElement one, StackTraceElement other) {
            return one.getClassName().equals(other.getClassName())
                    && one.getMethodName().equals(other.getMethodName());
        }
    }
}
