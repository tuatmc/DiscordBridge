package dev.sugawa.discordnotify.discord.rest;

import java.time.Duration;

/** The wait before sending again. */
@FunctionalInterface
interface RetryWait {
    /** True after the wait. False to stop without sending again. */
    boolean await(Duration duration) throws InterruptedException;
}
