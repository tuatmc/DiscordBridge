package dev.sugawa.discordnotify.net;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** A WebSocket on a socket. One thread opens and reads, another one sends. */
final class SocketWebSocket implements WebSocketLink {
    /** How long one thread may take to finish after the other one. */
    private static final long LAST_WORK_MILLIS = 5000;

    private final URI url;
    private final Duration timeout;
    private final WebSocketEvents events;
    private final Connection connection = new Connection();
    private final FrameWriter writer = new FrameWriter(connection);
    private final MessageAssembler messages = new MessageAssembler();
    private final Object delivery = new Object();
    private final CountDownLatch endReported = new CountDownLatch(1);
    private volatile boolean finished;

    /** Takes the limit for opening, and who receives the events. */
    SocketWebSocket(URI url, Duration timeout, WebSocketEvents events) {
        this.url = url;
        this.timeout = timeout;
        this.events = events;
    }

    /** Starts to open. */
    void start() {
        DaemonThreads.start("DiscordNotify-WebSocket", this::run);
    }

    @Override
    public void send(String text) {
        add(Frame.text(text));
    }

    @Override
    public void close(int code) {
        add(Frame.close(code));
    }

    @Override
    public void abort() {
        finished = true;
        closeConnection();
    }

    private void add(Frame frame) {
        if (!finished) {
            writer.add(frame);
        }
    }

    private void run() {
        try {
            open();
        } catch (IOException | InterruptedException | RuntimeException e) {
            fail(e);
            closeConnection();
            return;
        }
        Thread sending = DaemonThreads.start("DiscordNotify-WebSocket-Send", this::sendWaiting);
        try {
            deliver(() -> events.onOpen(this));
            answerClose(readUntilClose(), sending);
        } catch (IOException | InterruptedException | RuntimeException e) {
            fail(e);
        } finally {
            closeConnection();
            sending.interrupt();
        }
    }

    private void open() throws IOException, InterruptedException {
        TimeLimit.call(timeout, () -> {
            SocketConnector.open(connection, url);
            WebSocketHandshake.perform(connection, url);
            return null;
        });
    }

    private Frame readUntilClose() throws IOException {
        DataInputStream input = new DataInputStream(connection.input());
        while (true) {
            Frame frame = Frame.read(input);
            if (frame.type() == Frame.CLOSE) {
                return frame;
            }
            receive(frame);
        }
    }

    private void receive(Frame frame) throws IOException {
        if (frame.type() == Frame.PING) {
            writer.add(Frame.pong(frame.data()));
        } else if (frame.type() < Frame.CLOSE) {
            messages.add(frame).ifPresent(text -> deliver(() -> events.onText(text)));
        }
    }

    /** Reports the close first, because sending the answer can take long. */
    private void answerClose(Frame close, Thread sending) throws InterruptedException {
        finish(() -> events.onClose(close.closeCode(), close.closeReason()));
        writer.add(Frame.closeLike(close));
        sending.join(LAST_WORK_MILLIS);
    }

    /** After a failure, the reading thread may still find the reason that the peer gave for closing. */
    private void sendWaiting() {
        try {
            writer.run();
        } catch (IOException e) {
            awaitEnd();
            fail(e);
            closeConnection();
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    private void awaitEnd() {
        try {
            endReported.await(LAST_WORK_MILLIS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    /** An EOFException without a message means that the peer cut the connection. */
    private void fail(Exception error) {
        finish(() -> events.onError(error));
    }

    private void finish(Runnable lastEvent) {
        deliver(() -> {
            finished = true;
            lastEvent.run();
        });
        endReported.countDown();
    }

    /** Both threads can report the end. */
    private void deliver(Runnable event) {
        synchronized (delivery) {
            if (!finished) {
                event.run();
            }
        }
    }

    private void closeConnection() {
        try {
            connection.close();
        } catch (IOException e) {
            fail(e);
        }
    }
}
