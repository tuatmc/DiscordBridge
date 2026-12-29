package dev.sugawa.discordnotify.net;

/** Starts threads that do not keep the server alive. */
final class DaemonThreads {
    private DaemonThreads() {}

    /** Starts a thread. */
    static Thread start(String name, Runnable task) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }
}
