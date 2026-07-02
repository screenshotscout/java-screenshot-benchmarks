package com.screenshotscout.benchmarks.performance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.capture.CaptureKind;
import com.screenshotscout.benchmarks.reporting.PerformanceReporter;
import com.screenshotscout.benchmarks.support.ManifestReader;
import com.screenshotscout.benchmarks.support.ProcessSampler;
import com.screenshotscout.benchmarks.support.RunMetadata;
import com.screenshotscout.benchmarks.support.RunPaths;
import com.screenshotscout.benchmarks.support.RuntimeClasspath;
import com.screenshotscout.benchmarks.support.Sanitize;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import picocli.CommandLine;

@CommandLine.Command(name = "performance", mixinStandardHelpOptions = true, description = "Run cold-start screenshot performance benchmark.")
public final class PerformanceRun implements Runnable {
    private static final ObjectMapper JSON = new ObjectMapper();

    @CommandLine.Option(names = "--run-id")
    String runId;
    @CommandLine.Option(names = "--tool")
    List<String> tools;
    @CommandLine.Option(names = "--kind", defaultValue = "viewport")
    String kind;

    public int exitCode = 0;

    public static void main(String[] args) {
        PerformanceRun command = new PerformanceRun();
        int code = new CommandLine(command).execute(args);
        System.exit(code == 0 ? command.exitCode : code);
    }

    @Override
    public void run() {
        try {
            ManifestReader.PerformanceConfig config = ManifestReader.readPerformanceConfig();
            List<String> selectedTools = tools == null || tools.isEmpty() ? config.tools() : tools;
            selectedTools.forEach(PerformanceRun::validateTool);
            CaptureKind captureKind = CaptureKind.from(kind);
            int totalRuns = config.warmups() + config.runs();
            RunPaths.Dirs dirs = RunPaths.create(runId);
            Map<String, Object> metadata = RunMetadata.collect(dirs.runId());
            RunMetadata.write(dirs.resultsDir().resolve("run_metadata.json"), metadata);
            int logicalCores = ((Number) metadata.get("cpu_cores_logical")).intValue();
            String classpath = RuntimeClasspath.ensure();

            List<Map<String, Object>> rows = new ArrayList<>();
            Path tempDir = Files.createTempDirectory("screenshot-performance-");
            try {
                for (String tool : selectedTools) {
                    for (int index = 0; index < totalRuns; index++) {
                        Path output = tempDir.resolve(tool + "_" + captureKind.value() + "_" + index + ".png");
                        rows.add(runTrial(
                                classpath,
                                tool,
                                captureKind,
                                index,
                                index < config.warmups(),
                                config.url(),
                                config.selector(),
                                output,
                                config.viewportWidth(),
                                config.viewportHeight(),
                                config.timeoutSeconds(),
                                logicalCores
                        ));
                    }
                }
            } finally {
                deleteTree(tempDir);
            }

            PerformanceReporter.writeRaw(dirs.resultsDir().resolve("performance_raw.csv"), rows);
            PerformanceReporter.writeSummary(dirs.resultsDir().resolve("performance_summary.csv"), rows);
            System.out.println("Wrote results to " + dirs.resultsDir());
        } catch (Exception ex) {
            ex.printStackTrace(System.err);
            exitCode = 1;
        }
    }

    private static void validateTool(String tool) {
        if (!Config.TOOLS.contains(tool)) {
            throw new IllegalArgumentException("Unknown screenshot tool: " + tool);
        }
    }

    private static Map<String, Object> runTrial(
            String classpath,
            String tool,
            CaptureKind kind,
            int runIndex,
            boolean isWarmup,
            String url,
            String selector,
            Path output,
            int viewportWidth,
            int viewportHeight,
            int timeoutSeconds,
            int logicalCores
    ) throws Exception {
        List<String> command = List.of(
                RuntimeClasspath.javaBinary(),
                "-cp",
                classpath,
                Worker.class.getName(),
                "--tool", tool,
                "--kind", kind.value(),
                "--url", url,
                "--selector", selector,
                "--output", output.toString(),
                "--viewport-width", Integer.toString(viewportWidth),
                "--viewport-height", Integer.toString(viewportHeight),
                "--timeout-seconds", Integer.toString(timeoutSeconds)
        );
        long started = System.nanoTime();
        Process process = new ProcessBuilder(command)
                .directory(Config.PROJECT_ROOT.toFile())
                .redirectErrorStream(false)
                .start();
        ProcessSampler sampler = new ProcessSampler(process.pid());
        long peakRss = 0;
        double peakCpu = 0.0;
        while (process.isAlive()) {
            ProcessSampler.Sample sample = sampler.sample();
            peakRss = Math.max(peakRss, sample.rssBytes());
            peakCpu = Math.max(peakCpu, sample.cpuSeconds());
            Thread.sleep(50);
        }
        String stdout = new String(process.getInputStream().readAllBytes());
        String stderr = new String(process.getErrorStream().readAllBytes());
        ProcessSampler.Sample sample = sampler.sample();
        peakRss = Math.max(peakRss, sample.rssBytes());
        peakCpu = Math.max(peakCpu, sample.cpuSeconds());
        int code = process.waitFor();
        double wall = (System.nanoTime() - started) / 1_000_000_000d;
        double avgCoresBusy = wall == 0 ? 0 : peakCpu / wall;
        double cpuLoadPercent = (avgCoresBusy / logicalCores) * 100;

        boolean success = code == 0;
        String error = "";
        String trimmedOut = stdout.trim();
        if (!trimmedOut.isEmpty()) {
            String lastLine = trimmedOut.lines().reduce((first, second) -> second).orElse("");
            try {
                Map<?, ?> payload = JSON.readValue(lastLine, Map.class);
                success = Boolean.TRUE.equals(payload.get("success"));
                Object payloadError = payload.get("error");
                error = payloadError == null ? "" : String.valueOf(payloadError);
            } catch (IOException ex) {
                error = trimmedOut;
            }
        }
        if (!stderr.isBlank() && !success) {
            error = (error + "\n" + stderr.trim()).trim();
        }

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tool", tool);
        row.put("kind", kind.value());
        row.put("run_index", runIndex);
        row.put("is_warmup", isWarmup);
        row.put("success", success);
        row.put("wall_time_seconds", PerformanceReporter.round(wall));
        row.put("peak_ram_mb", PerformanceReporter.round(peakRss / 1024d / 1024d));
        row.put("cpu_seconds", PerformanceReporter.round(peakCpu));
        row.put("avg_cores_busy", PerformanceReporter.round(avgCoresBusy));
        row.put("cpu_load_percent", PerformanceReporter.round(cpuLoadPercent));
        row.put("error", Sanitize.text(error));
        return row;
    }

    private static void deleteTree(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        try (java.util.stream.Stream<Path> stream = Files.walk(path)) {
            for (Path item : stream.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(item);
            }
        }
    }
}
