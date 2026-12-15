package dev.sugawa.discordbridge.discord.rest;

import java.time.Duration;

/** 送り直す前の待ち. */
@FunctionalInterface
interface RetryWait {
    /** 待ち終えたら true. 送り直さずにやめるなら false. */
    boolean await(Duration duration) throws InterruptedException;
}
