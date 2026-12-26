package dev.sugawa.discordbridge.forge1710;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

/** 付与前イベントを記録し, 実際の付与を確認してから一度だけ通知する. サーバースレッド専用. */
final class AchievementNotifications {
    private final ServerTasks tasks;
    private final Set<String> pending = new HashSet<>();

    /** 通知を遅延させるサーバーtickキューを受け取る. */
    AchievementNotifications(ServerTasks tasks) {
        this.tasks = tasks;
    }

    /** 同じプレイヤーと実績の待機中イベントをまとめ, 付与後の条件を確かめる. */
    void defer(String key, BooleanSupplier awarded, Runnable notify) {
        if (!pending.add(key)) {
            return;
        }
        boolean accepted = tasks.submit(() -> {
            try {
                if (awarded.getAsBoolean()) {
                    notify.run();
                }
            } finally {
                pending.remove(key);
            }
        });
        if (!accepted) {
            pending.remove(key);
        }
    }

    /** 停止時に待機中の重複判定を解除する. キューも呼出元で停止する. */
    void clear() {
        pending.clear();
    }
}
