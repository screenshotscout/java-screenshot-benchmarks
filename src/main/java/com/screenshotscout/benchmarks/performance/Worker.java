package com.screenshotscout.benchmarks.performance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.screenshotscout.benchmarks.capture.AdapterFactory;
import com.screenshotscout.benchmarks.capture.CaptureKind;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import java.nio.file.Path;
import picocli.CommandLine;

@CommandLine.Command(name = "worker", mixinStandardHelpOptions = true)
public final class Worker implements Runnable {
    private static final ObjectMapper JSON = new ObjectMapper();

    @CommandLine.Option(names = "--tool", required = true)
    String tool;
    @CommandLine.Option(names = "--url", required = true)
    String url;
    @CommandLine.Option(names = "--output", required = true)
    Path output;
    @CommandLine.Option(names = "--selector", defaultValue = "#pricing")
    String selector;
    @CommandLine.Option(names = "--kind", defaultValue = "viewport")
    String kind;
    @CommandLine.Option(names = "--viewport-width", defaultValue = "1920")
    int viewportWidth;
    @CommandLine.Option(names = "--viewport-height", defaultValue = "1080")
    int viewportHeight;
    @CommandLine.Option(names = "--timeout-seconds", defaultValue = "120")
    int timeoutSeconds;

    int exitCode = 0;

    public static void main(String[] args) {
        Worker worker = new Worker();
        int code = new CommandLine(worker).execute(args);
        System.exit(code == 0 ? worker.exitCode : code);
    }

    @Override
    public void run() {
        try {
            CaptureResult result = AdapterFactory.get(tool).capture(new CaptureOptions(
                    url,
                    output,
                    CaptureKind.from(kind),
                    selector,
                    viewportWidth,
                    viewportHeight,
                    timeoutSeconds,
                    0,
                    null,
                    false,
                    false
            ));
            System.out.println(JSON.writeValueAsString(result));
            exitCode = result.success() ? 0 : 1;
        } catch (Exception ex) {
            ex.printStackTrace(System.err);
            exitCode = 1;
        }
    }
}
