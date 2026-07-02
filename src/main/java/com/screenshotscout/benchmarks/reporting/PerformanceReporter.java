package com.screenshotscout.benchmarks.reporting;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;

public final class PerformanceReporter {
    public static final List<String> RAW_FIELDS = List.of(
            "tool",
            "kind",
            "run_index",
            "is_warmup",
            "success",
            "wall_time_seconds",
            "peak_ram_mb",
            "cpu_seconds",
            "avg_cores_busy",
            "cpu_load_percent",
            "error"
    );
    public static final List<String> SUMMARY_FIELDS = List.of(
            "tool",
            "kind",
            "successful_runs",
            "median_wall_time_seconds",
            "median_peak_ram_mb",
            "median_cpu_seconds",
            "median_avg_cores_busy",
            "median_cpu_load_percent"
    );

    private PerformanceReporter() {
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

    public static void writeSummary(Path path, List<Map<String, Object>> rows) throws IOException {
        Files.createDirectories(path.getParent());
        List<Map<String, Object>> summaryRows = summarize(rows);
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

    public static List<Map<String, Object>> summarize(List<Map<String, Object>> rows) {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            if (Boolean.TRUE.equals(row.get("is_warmup")) || !Boolean.TRUE.equals(row.get("success"))) {
                continue;
            }
            String key = row.get("tool") + "\u0000" + row.get("kind");
            grouped.computeIfAbsent(key, unused -> new ArrayList<>()).add(row);
        }
        List<Map<String, Object>> summary = new ArrayList<>();
        grouped.entrySet()
                .forEach(entry -> {
                    String[] key = entry.getKey().split("\u0000", -1);
                    List<Map<String, Object>> group = entry.getValue();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("tool", key[0]);
                    row.put("kind", key[1]);
                    row.put("successful_runs", group.size());
                    row.put("median_wall_time_seconds", median(group, "wall_time_seconds"));
                    row.put("median_peak_ram_mb", median(group, "peak_ram_mb"));
                    row.put("median_cpu_seconds", median(group, "cpu_seconds"));
                    row.put("median_avg_cores_busy", median(group, "avg_cores_busy"));
                    row.put("median_cpu_load_percent", median(group, "cpu_load_percent"));
                    summary.add(row);
                });
        return summary;
    }

    private static double median(List<Map<String, Object>> rows, String field) {
        List<Double> values = rows.stream()
                .map(row -> ((Number) row.get(field)).doubleValue())
                .sorted(Comparator.naturalOrder())
                .toList();
        int size = values.size();
        double result = size % 2 == 1
                ? values.get(size / 2)
                : (values.get(size / 2 - 1) + values.get(size / 2)) / 2.0;
        return round(result);
    }

    public static double round(double value) {
        return Math.round(value * 1_000_000d) / 1_000_000d;
    }
}
