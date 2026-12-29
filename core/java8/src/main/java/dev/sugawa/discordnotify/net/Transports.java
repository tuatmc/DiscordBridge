package dev.sugawa.discordnotify.net;

/** Creates the transport of this core. */
public final class Transports {
    private Transports() {}

    /** Creates a transport with the default proxy selector and SSLContext of the JVM. */
    public static Transport create() {
        return new SocketTransport();
    }
}
