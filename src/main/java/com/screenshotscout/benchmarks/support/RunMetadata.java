package com.screenshotscout.benchmarks.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;

public final class RunMetadata {
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

    private RunMetadata() {
    }

    public static Map<String, Object> collect(String runId) {
        SystemInfo info = new SystemInfo();
        CentralProcessor processor = info.getHardware().getProcessor();
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("run_id", runId);
        metadata.put("measured_at_utc", ISO.format(Instant.now()));
        metadata.put("cpu_cores_logical", processor.getLogicalProcessorCount());
        metadata.put("cpu_cores_physical", processor.getPhysicalProcessorCount());
        metadata.put("cpu_model", processor.getProcessorIdentifier().getName());
        metadata.put("total_ram_mb", Math.round(info.getHardware().getMemory().getTotal() / 1024d / 1024d));
        metadata.put("os", info.getOperatingSystem().toString());
        metadata.put("java_version", System.getProperty("java.version"));
        metadata.put("maven_version", commandFirstLine(List.of(RuntimeClasspath.mavenBinary(), "-v")));
        return metadata;
    }

    public static void write(Path path, Map<String, Object> metadata) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, JSON.writeValueAsString(metadata) + System.lineSeparator());
    }

    private static String commandFirstLine(List<String> command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "unavailable";
            }
            String output = new String(process.getInputStream().readAllBytes()).trim();
            return output.lines()
                    .filter(line -> !line.isBlank())
                    .findFirst()
                    .orElse("unavailable");
        } catch (Exception ex) {
            return "unavailable";
        }
    }
}
