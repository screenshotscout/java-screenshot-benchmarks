package com.screenshotscout.benchmarks;

import com.screenshotscout.benchmarks.performance.PerformanceRun;
import com.screenshotscout.benchmarks.reliability.ReliabilityRun;
import com.screenshotscout.benchmarks.support.RunPaths;
import java.util.ArrayList;
import java.util.List;
import picocli.CommandLine;

@CommandLine.Command(name = "benchmark", mixinStandardHelpOptions = true, description = "Run performance and reliability benchmarks into one run folder.")
public final class BenchmarkRun implements Runnable {
    @CommandLine.Option(names = "--run-id")
    String runId;
    @CommandLine.Option(names = "--tool")
    List<String> tools;
    @CommandLine.Option(names = "--performance-kind", defaultValue = "viewport")
    String performanceKind;
    @CommandLine.Option(names = "--category")
    List<String> categories;

    int exitCode = 0;

    public static void main(String[] args) {
        BenchmarkRun command = new BenchmarkRun();
        int code = new CommandLine(command).execute(args);
        System.exit(code == 0 ? command.exitCode : code);
    }

    @Override
    public void run() {
        String id = runId == null || runId.isBlank() ? RunPaths.utcTimestamp() : runId;
        System.out.println("Run id: " + id);
        System.out.println("Run folder: " + Config.RUNS_DIR.resolve(id));

        List<String> performanceArgs = new ArrayList<>(List.of("--run-id", id, "--kind", performanceKind));
        List<String> reliabilityArgs = new ArrayList<>(List.of("--run-id", id));
        for (String tool : tools == null ? List.<String>of() : tools) {
            performanceArgs.add("--tool");
            performanceArgs.add(tool);
            reliabilityArgs.add("--tool");
            reliabilityArgs.add(tool);
        }
        for (String category : categories == null ? List.<String>of() : categories) {
            reliabilityArgs.add("--category");
            reliabilityArgs.add(category);
        }

        System.out.println("\nRunning performance benchmark...");
        PerformanceRun performance = new PerformanceRun();
        int performanceCode = new CommandLine(performance).execute(performanceArgs.toArray(String[]::new));
        if (performanceCode == 0) {
            performanceCode = performance.exitCode;
        }

        System.out.println("\nRunning reliability screenshots...");
        ReliabilityRun reliability = new ReliabilityRun();
        int reliabilityCode = new CommandLine(reliability).execute(reliabilityArgs.toArray(String[]::new));
        if (reliabilityCode == 0) {
            reliabilityCode = reliability.exitCode;
        }

        System.out.println("Run folder: " + Config.RUNS_DIR.resolve(id));
        System.out.println("After grading reliability_raw.csv, create the summary with:");
        System.out.println("mvn compile exec:java \"-Dexec.mainClass=com.screenshotscout.benchmarks.reliability.Summarize\" \"-Dexec.args="
                + Config.RUNS_DIR.resolve(id).resolve("results").resolve("reliability_raw.csv") + "\"");
        exitCode = performanceCode != 0 || reliabilityCode != 0 ? 1 : 0;
    }
}
