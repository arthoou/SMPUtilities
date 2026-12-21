package com.arthou.smputilities.core.modsync;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Whether a file the server offers is a published mod: one downloaded from
 * Modrinth's or CurseForge's own servers, or one whose SHA-512 Modrinth knows.
 * A file that is neither came from somewhere else (the server's own host, any
 * other site) and is shown with a warning that must be waited out before it
 * can be accepted, as AutoModpack does.
 */
public final class ModPlatforms {
    /** The download hosts of Modrinth and CurseForge. */
    private static final Set<String> PLATFORM_HOSTS = Set.of("cdn.modrinth.com", "edge.forgecdn.net", "mediafilez.forgecdn.net");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private ModPlatforms() {
    }

    /** Downloaded straight from Modrinth or CurseForge. */
    public static boolean fromPlatform(ModEntry entry) {
        if (entry.hosted()) {
            return false;
        }
        try {
            String host = URI.create(entry.url()).getHost();
            return host != null && PLATFORM_HOSTS.contains(host.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** The file names, among these entries, that are not published on Modrinth or CurseForge. */
    public static Set<String> unlisted(List<ModEntry> entries) {
        Set<String> unlisted = new LinkedHashSet<>();
        for (ModEntry entry : entries) {
            if (!fromPlatform(entry) && !onModrinth(entry.sha512())) {
                unlisted.add(entry.fileName());
            }
        }
        return unlisted;
    }

    /** Asks Modrinth whether it has a file with this SHA-512; unreachable counts as no. */
    static boolean onModrinth(String sha512) {
        if (sha512 == null || !sha512.matches("[0-9a-fA-F]{128}")) {
            return false;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.modrinth.com/v2/version_file/" + sha512.toLowerCase(Locale.ROOT) + "?algorithm=sha512"))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "SMPutilities mod sync")
                .GET()
                .build();
            return HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
