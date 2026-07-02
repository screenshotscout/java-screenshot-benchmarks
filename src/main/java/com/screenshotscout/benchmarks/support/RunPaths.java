package com.screenshotscout.benchmarks.support;

import com.screenshotscout.benchmarks.Config;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class RunPaths {
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private RunPaths() {
    }

    public static String utcTimestamp() {
        return TIMESTAMP.format(Instant.now());
    }

    public static Dirs create(String runId) throws IOException {
        String id = (runId == null || runId.isBlank()) ? utcTimestamp() : runId;
        Path runDir = Config.RUNS_DIR.resolve(id);
        Path screenshotsDir = runDir.resolve("screenshots");
        Path resultsDir = runDir.resolve("results");
        Files.createDirectories(screenshotsDir);
        Files.createDirectories(resultsDir);
        return new Dirs(id, runDir, screenshotsDir, resultsDir);
    }

    public static String safeUrlFilename(String url) {
        URIParts parts = URIParts.parse(url);
        String source = parts.hostAndPath();
        if (!parts.query().isBlank()) {
            source += "_" + parts.query();
        }
        String cleaned = safeSlug(source.isBlank() ? url : source);
        return cleaned + "_" + sha1(url).substring(0, 8);
    }

    public static String safeSlug(String value) {
        StringBuilder builder = new StringBuilder();
        for (char ch : value.toLowerCase().strip().toCharArray()) {
            if (Character.isLetterOrDigit(ch)) {
                builder.append(ch);
            } else if (ch == '-' || ch == '_' || ch == '.' || ch == ' ') {
                builder.append('_');
            }
        }
        String cleaned = builder.toString().replaceAll("^_+|_+$", "");
        return cleaned.isEmpty() ? "page" : cleaned;
    }

    private static String sha1(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte item : bytes) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record Dirs(String runId, Path runDir, Path screenshotsDir, Path resultsDir) {
    }

    private record URIParts(String host, String path, String query) {
        static URIParts parse(String url) {
            try {
                java.net.URI uri = new java.net.URI(url);
                return new URIParts(
                        uri.getHost() == null ? "" : uri.getHost(),
                        uri.getPath() == null ? "" : uri.getPath(),
                        uri.getQuery() == null ? "" : uri.getQuery()
                );
            } catch (Exception ex) {
                return new URIParts("", url, "");
            }
        }

        String hostAndPath() {
            return host + path;
        }
    }
}
