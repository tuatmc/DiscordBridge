package dev.sugawa.discordbridge.forge1710;

/** コマンドの引数や設定値を例外文からログへ漏らさない. */
final class SafeFailure {
    private SafeFailure() {}

    /** 原因の例外文も含め, 種類と発生場所だけの例外を作る. */
    static Throwable withoutMessages(Throwable failure) {
        return withoutMessages(failure, 0);
    }

    private static Throwable withoutMessages(Throwable failure, int depth) {
        Throwable cause =
                failure.getCause() == null || depth >= 8 ? null : withoutMessages(failure.getCause(), depth + 1);
        Throwable safe = new Throwable(failure.getClass().getName(), cause);
        safe.setStackTrace(failure.getStackTrace());
        return safe;
    }
}
