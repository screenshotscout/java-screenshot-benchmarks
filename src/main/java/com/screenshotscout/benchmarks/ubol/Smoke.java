package com.screenshotscout.benchmarks.ubol;

import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.capture.AdapterFactory;
import com.screenshotscout.benchmarks.capture.CaptureKind;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ReliabilityCategory;
import com.screenshotscout.benchmarks.support.UbolInstaller;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import picocli.CommandLine;

@CommandLine.Command(name = "ubol-smoke", mixinStandardHelpOptions = true, description = "Validate uBlock Origin Lite setup.")
public final class Smoke implements Runnable {
    @CommandLine.Option(names = "--tool")
    List<String> tools;

    int exitCode = 0;

    public static void main(String[] args) {
        Smoke command = new Smoke();
        int code = new CommandLine(command).execute(args);
        System.exit(code == 0 ? command.exitCode : code);
    }

    @Override
    public void run() {
        try {
            Path extensionDir = UbolInstaller.ensure();
            System.out.println("uBOL " + UbolInstaller.VERSION + ": " + extensionDir);
            System.out.println("Expected rulesets: " + String.join(", ", UbolInstaller.RULESETS));

            List<String> selectedTools = tools == null || tools.isEmpty() ? Config.LOCAL_BROWSER_TOOLS : tools;
            Path tempDir = Files.createTempDirectory("ubol-smoke-");
            boolean failed = false;
            try {
                for (String tool : selectedTools) {
                    if (!Config.LOCAL_BROWSER_TOOLS.contains(tool)) {
                        throw new IllegalArgumentException("uBOL smoke only supports local browser tools: " + tool);
                    }
                    Path output = tempDir.resolve(tool + ".png");
                    CaptureResult result = AdapterFactory.get(tool).capture(new CaptureOptions(
                            Config.DEFAULT_URL,
                            output,
                            CaptureKind.FULL_PAGE,
                            Config.DEFAULT_SELECTOR,
                            Config.DEFAULT_VIEWPORT_WIDTH,
                            Config.DEFAULT_VIEWPORT_HEIGHT,
                            60,
                            0,
                            ReliabilityCategory.ADS,
                            true,
                            false
                    ));
                    if (result.success() && Files.exists(output)) {
                        System.out.println("ok: " + tool);
                    } else {
                        failed = true;
                        System.out.println("failed: " + tool + ": " + result.error());
                    }
                }
            } finally {
                deleteTree(tempDir);
            }
            exitCode = failed ? 1 : 0;
        } catch (Exception ex) {
            ex.printStackTrace(System.err);
            exitCode = 1;
        }
    }

    private static void deleteTree(Path path) throws Exception {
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
