package com.tonic.launcher.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonic.launcher.LauncherMain;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;


public final class Versioning
{
    private static final String LAST_UNPINNED_RELEASE = "1.13.10_1";

    private Versioning() {
        // Utility class - prevent instantiation
    }

    public static String getVitaLiteVersion()
    {
        File file = new File(LauncherMain.VITA_DIR.toString(), "version.txt");
        if (!file.exists() || !file.isFile()) {
            return "0.0.0";
        }

        try {
            return Files.readString(file.toPath()).trim();
        } catch (IOException e) {
            return "0.0.0";
        }
    }

    /**
     * Fetches the two newest VitaLite release tags from GitHub API, newer than the last release that could not run an older RuneLite.
     * @return the release tags, newest first
     * @throws IOException if the API request fails
     */
    public static List<String> getLatestReleases() throws IOException {
        final String apiUrl = "https://api.github.com/repos/Tonic-Box/VitaLite/releases?per_page=10";
        final HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        try {
            final HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("User-Agent", "VitaLite-Versioning/1.0")
                    .header("Accept", "application/vnd.github.v3+json")
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();

            final HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new IOException("GitHub API request failed: HTTP " + response.statusCode());
            }

            final List<String> tags = new ArrayList<>();
            for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonArray()) {
                final JsonObject release = element.getAsJsonObject();
                if (release.get("tag_name").getAsString().equals(LAST_UNPINNED_RELEASE)) {
                    break;
                }
                if (!release.get("draft").getAsBoolean() && !release.get("prerelease").getAsBoolean() && tags.size() < 2) {
                    tags.add(release.get("tag_name").getAsString());
                }
            }
            return tags;

        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request was interrupted", e);
        }
    }
}