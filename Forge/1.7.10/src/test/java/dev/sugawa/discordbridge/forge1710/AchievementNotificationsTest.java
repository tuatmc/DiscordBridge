package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AchievementNotificationsTest {
    @Test
    void waitsForTheStatUpdateAndCombinesDuplicatePreEvents() {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        AchievementNotifications notifications = new AchievementNotifications(tasks);
        AtomicBoolean unlocked = new AtomicBoolean();
        AtomicInteger calls = new AtomicInteger();
        notifications.defer("player:achievement", unlocked::get, calls::incrementAndGet);
        notifications.defer("player:achievement", unlocked::get, calls::incrementAndGet);
        assertEquals(0, calls.get());
        unlocked.set(true);
        tasks.tick();
        assertEquals(1, calls.get());
    }

    @Test
    void doesNotNotifyWhenALaterListenerCancelsTheAwardButAllowsARetry() {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        AchievementNotifications notifications = new AchievementNotifications(tasks);
        AtomicBoolean unlocked = new AtomicBoolean();
        AtomicInteger calls = new AtomicInteger();
        notifications.defer("player:achievement", unlocked::get, calls::incrementAndGet);
        tasks.tick();
        assertEquals(0, calls.get());
        notifications.defer("player:achievement", unlocked::get, calls::incrementAndGet);
        unlocked.set(true);
        tasks.tick();
        assertEquals(1, calls.get());
    }

    @Test
    void keepsDifferentPlayersSeparateAndDropsNotificationsAtStop() {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        AchievementNotifications notifications = new AchievementNotifications(tasks);
        AtomicInteger calls = new AtomicInteger();
        notifications.defer("player-one:achievement", () -> true, calls::incrementAndGet);
        notifications.defer("player-two:achievement", () -> true, calls::incrementAndGet);
        tasks.tick();
        assertEquals(2, calls.get());
        notifications.defer("player-one:other", () -> true, calls::incrementAndGet);
        tasks.stop();
        notifications.clear();
        tasks.start();
        tasks.tick();
        assertEquals(2, calls.get());
    }

    @Test
    void aFullQueueDoesNotLeaveTheAchievementPermanentlyPending() {
        ServerTasks tasks = new ServerTasks();
        tasks.start();
        AchievementNotifications notifications = new AchievementNotifications(tasks);
        AtomicInteger calls = new AtomicInteger();
        for (int i = 0; i < 256; i++) {
            tasks.submit(() -> {});
        }
        notifications.defer("player:achievement", () -> true, calls::incrementAndGet);
        for (int i = 0; i < 4; i++) {
            tasks.tick();
        }
        notifications.defer("player:achievement", () -> true, calls::incrementAndGet);
        tasks.tick();
        assertEquals(1, calls.get());
    }
}
