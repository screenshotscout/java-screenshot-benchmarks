package com.screenshotscout.benchmarks.reporting;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

public final class ReliabilityReporter {
    public static final List<String> RAW_FIELDS = List.of(
            "category",
            "url",
            "tool",
            "screenshot",
            "capture_success",
            "capture_error",
            "result",
            "notes"
    );
    public static final List<String> SUMMARY_FIELDS = List.of(
            "category",
            "tool",
            "total",
            "pass",
            "fail",
            "na",
            "success_rate"
    );
    private static final Set<String> VALID_RESULTS = Set.of("", "pass", "fail", "na");

    private ReliabilityReporter() {
    }

    public static void writeRaw(Path path, List<Map<String, Object>> rows) throws IOException {
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path);
             org.apache.commons.csv.CSVPrinter printer = CSVFormat.DEFAULT.builder()
                     .setHeader(RAW_FIELDS.toArray(String[]::new))
                     .build()
                     .print(writer)) {
            for (Map<String, Object> row : rows) {
                printer.printRecord(RAW_FIELDS.stream().map(row::get).toList());
            }
        }
    }

    public static List<Map<String, String>> readRaw(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            if (!parser.getHeaderMap().keySet().containsAll(RAW_FIELDS)) {
                throw new IllegalArgumentException("Missing required reliability columns.");
            }
            List<Map<String, String>> rows = new ArrayList<>();
            parser.forEach(record -> {
                Map<String, String> row = new LinkedHashMap<>();
                RAW_FIELDS.forEach(field -> row.put(field, record.get(field)));
                rows.add(row);
            });
            return rows;
        }
    }

    public static void writeSummary(Path path, List<Map<String, String>> rows) throws IOException {
        List<Map<String, Object>> summaryRows = summarize(rows);
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path);
             org.apache.commons.csv.CSVPrinter printer = CSVFormat.DEFAULT.builder()
                     .setHeader(SUMMARY_FIELDS.toArray(String[]::new))
                     .build()
                     .print(writer)) {
            for (Map<String, Object> row : summaryRows) {
                printer.printRecord(SUMMARY_FIELDS.stream().map(row::get).toList());
            }
        }
    }

    public static List<Map<String, Object>> summarize(List<Map<String, String>> rows) {
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        List<String> invalid = new ArrayList<>();
        int blankCount = 0;
        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            String result = row.getOrDefault("result", "").trim().toLowerCase();
            if (!VALID_RESULTS.contains(result)) {
                invalid.add("line " + line + ": " + result);
                continue;
            }
            if (result.isBlank()) {
                blankCount++;
            }
            String key = row.get("category") + "\u0000" + row.get("tool");
            Map<String, Object> group = grouped.computeIfAbsent(key, unused -> {
                Map<String, Object> created = new LinkedHashMap<>();
                created.put("category", row.get("category"));
                created.put("tool", row.get("tool"));
                created.put("total", 0);
                created.put("pass", 0);
                created.put("fail", 0);
                created.put("na", 0);
                return created;
            });
            group.put("total", (int) group.get("total") + 1);
            if (!result.isBlank()) {
                group.put(result, (int) group.get(result) + 1);
            }
        }
        if (!invalid.isEmpty()) {
            throw new IllegalArgumentException("Invalid result values: " + String.join("; ", invalid));
        }
        if (blankCount > 0) {
            throw new IllegalArgumentException(blankCount + " reliability rows still have blank result values. Grade every row before summarizing.");
        }
        List<Map<String, Object>> summary = new ArrayList<>(grouped.values());
        for (Map<String, Object> group : summary) {
            int pass = (int) group.get("pass");
            int fail = (int) group.get("fail");
            int denominator = pass + fail;
            group.put("success_rate", denominator == 0 ? "" : PerformanceReporter.round((double) pass / denominator));
        }
        return summary;
    }
}
