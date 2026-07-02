package com.screenshotscout.benchmarks.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.screenshotscout.benchmarks.Config;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class UbolInstaller {
    public static final String VERSION = "2026.516.1652";
    public static final String ASSET_NAME = "uBOLite_" + VERSION + ".chromium.zip";
    public static final String DOWNLOAD_URL =
            "https://github.com/uBlockOrigin/uBOL-home/releases/download/" + VERSION + "/" + ASSET_NAME;
    public static final List<String> RULESETS = List.of(
            "default",
            "annoyances-cookies",
            "annoyances-overlays",
            "annoyances-social",
            "annoyances-notifications"
    );

    private static final ObjectMapper JSON = new ObjectMapper();

    private UbolInstaller() {
    }

    public static Path ensure() throws IOException, InterruptedException {
        Path extensionDir = Config.CACHE_DIR.resolve("extensions").resolve("ublock_origin_lite").resolve(VERSION);
        if (Files.exists(extensionDir.resolve("manifest.json"))) {
            return extensionDir;
        }

        Files.createDirectories(extensionDir.getParent());
        Path archive = extensionDir.getParent().resolve(ASSET_NAME);
        if (!Files.exists(archive)) {
            download(archive);
        }

        Path tempDir = extensionDir.getParent().resolve(VERSION + ".tmp");
        deleteTree(tempDir);
        Files.createDirectories(tempDir);

        Path extractedRoot;
        try {
            unzip(archive, tempDir);
            extractedRoot = findExtensionRoot(tempDir);
        } catch (IOException ex) {
            deleteTree(tempDir);
            Files.deleteIfExists(archive);
            download(archive);
            Files.createDirectories(tempDir);
            unzip(archive, tempDir);
            extractedRoot = findExtensionRoot(tempDir);
        }
        deleteTree(extensionDir);
        Files.move(extractedRoot, extensionDir, StandardCopyOption.REPLACE_EXISTING);
        deleteTree(tempDir);
        validate(extensionDir);
        return extensionDir;
    }

    public static List<String> extensionArgs(Path extensionDir) {
        String path = extensionDir.toAbsolutePath().normalize().toString();
        return List.of("--disable-extensions-except=" + path, "--load-extension=" + path);
    }

    public static void validate(Path extensionDir) throws IOException {
        if (!Files.exists(extensionDir.resolve("manifest.json"))) {
            throw new IOException("uBOL manifest not found at " + extensionDir.resolve("manifest.json"));
        }
        Path rulesetDetails = extensionDir.resolve("rulesets").resolve("ruleset-details.json");
        if (!Files.exists(rulesetDetails)) {
            return;
        }
        List<Map<String, Object>> details = JSON.readValue(
                Files.readString(rulesetDetails),
                new TypeReference<>() {
                }
        );
        Set<String> available = details.stream()
                .map(item -> item.get("id"))
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .collect(java.util.stream.Collectors.toSet());
        List<String> missing = RULESETS.stream()
                .filter(item -> !"default".equals(item))
                .filter(item -> !available.contains(item))
                .sorted()
                .toList();
        if (!missing.isEmpty()) {
            throw new IOException("uBOL release is missing expected rulesets: " + String.join(", ", missing));
        }
    }

    private static void download(Path archive) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(DOWNLOAD_URL)).GET().build();
        HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(archive));
        if (response.statusCode() >= 400) {
            throw new IOException("Could not download uBOL release, HTTP " + response.statusCode());
        }
    }

    private static void unzip(Path archive, Path destination) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path target = destination.resolve(entry.getName()).normalize();
                if (!target.startsWith(destination)) {
                    throw new IOException("Unsafe ZIP entry: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static Path findExtensionRoot(Path extractedDir) throws IOException {
        if (Files.exists(extractedDir.resolve("manifest.json"))) {
            return extractedDir;
        }
        try (java.util.stream.Stream<Path> stream = Files.walk(extractedDir)) {
            return stream
                    .filter(path -> path.getFileName().toString().equals("manifest.json"))
                    .map(Path::getParent)
                    .findFirst()
                    .orElseThrow(() -> new IOException("Downloaded uBOL archive did not contain manifest.json"));
        }
    }

    private static void deleteTree(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        List<Path> paths = new ArrayList<>();
        try (java.util.stream.Stream<Path> stream = Files.walk(path)) {
            stream.forEach(paths::add);
        }
        paths.sort(java.util.Comparator.reverseOrder());
        for (Path item : paths) {
            Files.deleteIfExists(item);
        }
    }
}
