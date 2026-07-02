package com.screenshotscout.benchmarks.reliability;

import com.screenshotscout.benchmarks.reporting.ReliabilityReporter;
import java.nio.file.Path;
import picocli.CommandLine;

@CommandLine.Command(name = "summarize", mixinStandardHelpOptions = true, description = "Summarize manually graded reliability rows.")
public final class Summarize implements Runnable {
    @CommandLine.Parameters(index = "0")
    Path rawCsv;

    int exitCode = 0;

    public static void main(String[] args) {
        Summarize command = new Summarize();
        int code = new CommandLine(command).execute(args);
        System.exit(code == 0 ? command.exitCode : code);
    }

    @Override
    public void run() {
        try {
            Path output = rawCsv.resolveSibling("reliability_summary.csv");
            ReliabilityReporter.writeSummary(output, ReliabilityReporter.readRaw(rawCsv));
            System.out.println("Wrote summary to " + output);
        } catch (Exception ex) {
            System.out.println("error: " + ex.getMessage());
            exitCode = 1;
        }
    }
}
