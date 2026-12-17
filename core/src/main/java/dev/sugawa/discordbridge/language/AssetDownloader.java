package dev.sugawa.discordbridge.language;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Mojangの配布元からアセットを取得する. */
final class AssetDownloader {
    private static final int TIMEOUT_SECONDS = 60;

    private final HttpClient http;
    private final URI versionManifest;
    private final URI assetObjects;

    /** バージョンの一覧とアセットの配布元 (末尾は/) を指定する. */
    AssetDownloader(HttpClient http, URI versionManifest, URI assetObjects) {
        this.http = http;
        this.versionManifest = versionManifest;
        this.assetObjects = assetObjects;
    }

    /** SHA-1を確かめたアセットの中身. そのバージョンに無いアセットなら空. */
    Optional<byte[]> download(String version, String assetName) throws IOException {
        JsonObject versionDetails = fetchLinkedJson(findVersion(version));
        JsonObject assets =
                fetchLinkedJson(versionDetails.getAsJsonObject("assetIndex")).getAsJsonObject("objects");
        JsonObject asset = assets.getAsJsonObject(assetName);
        if (asset == null) {
            return Optional.empty();
        }
        String hash = asset.get("hash").getAsString();
        return Optional.of(fetchVerified(assetObjects.resolve(hash.substring(0, 2) + "/" + hash), hash));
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
        HttpResponse<byte[]> response =
                await(http.sendAsync(HttpRequest.newBuilder(url).build(), HttpResponse.BodyHandlers.ofByteArray()));
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + ": " + url);
        }
        return response.body();
    }

    private static <T> T await(CompletableFuture<T> response) throws IOException {
        try {
            return response.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw new IOException("Download failed", e.getCause());
        } catch (TimeoutException e) {
            response.cancel(true);
            throw new IOException("Download timed out", e);
        } catch (InterruptedException e) {
            response.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("Download interrupted", e);
        }
    }

    private static JsonObject parse(byte[] json) {
        return JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String sha1(byte[] body) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(body));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
