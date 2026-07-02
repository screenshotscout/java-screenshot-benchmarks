package com.screenshotscout.benchmarks.support;

import com.screenshotscout.benchmarks.Config;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

public final class ManifestReader {
    private ManifestReader() {
    }

    public static PerformanceConfig readPerformanceConfig() throws IOException {
        TomlParseResult result = Toml.parse(Config.MANIFESTS_DIR.resolve("performance.toml"));
        if (result.hasErrors()) {
            throw new IOException("Could not parse performance.toml: " + result.errors());
        }
        TomlTable performance = result.getTable("performance");
        TomlArray tools = performance.getArray("tools");
        List<String> toolNames = new ArrayList<>();
        for (int index = 0; index < tools.size(); index++) {
            toolNames.add(tools.getString(index));
        }
        return new PerformanceConfig(
                performance.getString("url"),
                performance.getString("selector"),
                Math.toIntExact(performance.getLong("runs")),
                Math.toIntExact(performance.getLong("warmups")),
                Math.toIntExact(performance.getLong("viewport_width")),
                Math.toIntExact(performance.getLong("viewport_height")),
                Math.toIntExact(performance.getLong("timeout_seconds")),
                toolNames
        );
    }

    public static List<ReliabilityPage> readReliabilityManifest(String category, Path path) throws IOException {
        List<ReliabilityPage> pages = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(path);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            parser.forEach(record -> {
                String url = record.get("url").trim();
                if (!url.isBlank()) {
                    pages.add(new ReliabilityPage(category, url));
                }
            });
        }
        return pages;
    }

    public record PerformanceConfig(
            String url,
            String selector,
            int runs,
            int warmups,
            int viewportWidth,
            int viewportHeight,
            int timeoutSeconds,
            List<String> tools
    ) {
    }

    public record ReliabilityPage(String category, String url) {
    }
}
