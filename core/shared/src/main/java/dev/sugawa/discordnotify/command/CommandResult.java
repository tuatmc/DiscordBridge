package dev.sugawa.discordnotify.command;

import java.util.List;

/** Whether a command succeeded, and the lines to show to its user. */
public final class CommandResult {
    private final boolean success;
    private final List<String> lines;

    /** Takes the outcome and the lines. */
    public CommandResult(boolean success, List<String> lines) {
        this.success = success;
        this.lines = lines;
    }

    /** Did the command succeed? */
    public boolean success() {
        return success;
    }

    /** The lines to show. */
    public List<String> lines() {
        return lines;
    }

    @Override
    public String toString() {
        return "CommandResult[success=" + success + ", lines=" + lines + "]";
    }
}
