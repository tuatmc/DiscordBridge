package dev.sugawa.discordnotify.language;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.net.HttpCall;
import dev.sugawa.discordnotify.net.HttpReply;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.util.Json;
import java.io.IOException;
import java.math.BigInteger;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** Downloads assets from Mojang. */
final class AssetDownloader {
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final Transport transport;
    private final URI versionManifest;
    private final URI assetObjects;

    /** Takes the version manifest and the place of the assets, which ends with a slash. */
    AssetDownloader(Transport transport, URI versionManifest, URI assetObjects) {
        this.transport = transport;
        this.versionManifest = versionManifest;
        this.assetObjects = assetObjects;
    }

    /** The first of the assets that the version has, with a verified SHA-1. Empty if it has none. */
    Optional<byte[]> download(String version, List<String> assetNames) throws IOException {
        JsonObject versionDetails = fetchLinkedJson(findVersion(version));
        JsonObject assets =
                fetchLinkedJson(versionDetails.getAsJsonObject("assetIndex")).getAsJsonObject("objects");
        for (String assetName : assetNames) {
            if (assets.has(assetName)) {
                return Optional.of(fetchObject(assets.getAsJsonObject(assetName)));
            }
        }
        return Optional.empty();
    }

    private byte[] fetchObject(JsonObject asset) throws IOException {
        String hash = asset.get("hash").getAsString();
        return fetchVerified(assetObjects.resolve(hash.substring(0, 2) + "/" + hash), hash);
    }

    private JsonObject findVersion(String version) throws IOException {
        for (JsonElement entry : parse(fetch(versionManifest)).getAsJsonArray("versions")) {
            JsonObject candidate = entry.getAsJsonObject();
            if (candidate.get("id").getAsString().equals(version)) {
                return candidate;
            }
        }
        throw new IOException("Minecraft " + version + " is not in " + versionManifest);
    }

    private JsonObject fetchLinkedJson(JsonObject link) throws IOException {
        URI url = URI.create(link.get("url").getAsString());
        return parse(fetchVerified(url, link.get("sha1").getAsString()));
    }

    private byte[] fetchVerified(URI url, String sha1) throws IOException {
        byte[] body = fetch(url);
        if (!sha1(body).equalsIgnoreCase(sha1)) {
            throw new IOException("SHA-1 mismatch: " + url);
        }
        return body;
    }

    private byte[] fetch(URI url) throws IOException {
        HttpReply reply = exchange(url);
        if (reply.status() != 200) {
            throw new IOException("HTTP " + reply.status() + ": " + url);
        }
        return reply.body();
    }

    private HttpReply exchange(URI url) throws IOException {
        try {
            return transport.exchange(HttpCall.get(url), TIMEOUT);
        } catch (SocketTimeoutException e) {
            throw new IOException("Download timed out", e);
        } catch (IOException e) {
            throw new IOException("Download failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Download interrupted", e);
        }
    }

    private static JsonObject parse(byte[] json) {
        return Json.parse(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String sha1(byte[] body) {
        try {
            return String.format(
                    "%040x",
                    new BigInteger(1, MessageDigest.getInstance("SHA-1").digest(body)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
