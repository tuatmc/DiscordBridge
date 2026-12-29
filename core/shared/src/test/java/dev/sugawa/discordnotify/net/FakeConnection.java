package dev.sugawa.discordnotify.net;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;

/** A connection as seen by a fake server, with the head of its request. */
public final class FakeConnection {
    private final Socket socket;
    private final DataInputStream input;
    private final String requestLine;
    private final Map<String, String> headers = new HashMap<>();

    FakeConnection(Socket socket, int timeoutMillis) throws IOException {
        this.socket = socket;
        socket.setSoTimeout(timeoutMillis);
        input = new DataInputStream(socket.getInputStream());
        requestLine = readLine();
        for (String line = readLine(); !line.isEmpty(); line = readLine()) {
            int colon = line.indexOf(':');
            headers.put(
                    line.substring(0, colon).toLowerCase(Locale.ROOT),
                    line.substring(colon + 1).trim());
        }
    }

    /** Takes the TLS handshake of the client, and reads the head of the request inside. */
    FakeConnection secure(SSLContext context) throws IOException {
        SSLSocket secured = (SSLSocket) context.getSocketFactory().createSocket(socket, "client", 0, true);
        secured.setUseClientMode(false);
        secured.startHandshake();
        return new FakeConnection(secured, socket.getSoTimeout());
    }

    Socket socket() {
        return socket;
    }

    DataInputStream input() {
        return input;
    }

    String requestLine() {
        return requestLine;
    }

    public String path() {
        return requestLine.split(" ")[1];
    }

    /** The value of a header, or null. */
    public String header(String name) {
        return headers.get(name.toLowerCase(Locale.ROOT));
    }

    String readBody() throws IOException {
        byte[] body = new byte[Integer.parseInt(header("Content-Length"))];
        input.readFully(body);
        return new String(body, StandardCharsets.UTF_8);
    }

    /** Sends text with line breaks as CRLF. */
    public void write(String text) throws IOException {
        write(text.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    void write(byte[] bytes) throws IOException {
        socket.getOutputStream().write(bytes);
    }

    /** Sends a reply and closes. */
    public void reply(String status, String body) throws IOException {
        int length = body.getBytes(StandardCharsets.UTF_8).length;
        write("HTTP/1.1 " + status + "\nConnection: close\nContent-Length: " + length + "\n\n" + body);
        drop();
    }

    /** Closes without a reply. */
    public void drop() throws IOException {
        socket.close();
    }

    /** Fails if the client does not close the connection in time. */
    void awaitClosed() throws IOException {
        byte[] ignored = new byte[8192];
        try {
            while (input.read(ignored) >= 0) {
                continue;
            }
        } catch (SocketTimeoutException e) {
            throw new AssertionError("The connection is still open", e);
        } catch (IOException reset) {
            return;
        }
    }

    private String readLine() throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        for (int next = input.read(); next != '\n'; next = input.read()) {
            if (next < 0) {
                throw new EOFException("The client closed the connection");
            }
            if (next != '\r') {
                line.write(next);
            }
        }
        return new String(line.toByteArray(), StandardCharsets.ISO_8859_1);
    }
}
