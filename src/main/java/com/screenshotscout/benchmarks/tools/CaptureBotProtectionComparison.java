package com.screenshotscout.benchmarks.tools;

import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.capture.AdapterFactory;
import com.screenshotscout.benchmarks.capture.CaptureKind;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ReliabilityCategory;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import picocli.CommandLine;

@CommandLine.Command(
        name = "capture-bot-protection-comparison",
        mixinStandardHelpOptions = true,
        description = "Capture plain and bot-protection full-page screenshots for one URL."
)
public final class CaptureBotProtectionComparison implements Runnable {
    @CommandLine.Option(names = "--tool", required = true)
    String tool;
    @CommandLine.Option(names = "--url", required = true)
    String url;
    @CommandLine.Option(names = "--output-dir", required = true)
    Path outputDir;

    int exitCode = 0;

    public static void main(String[] args) {
        CaptureBotProtectionComparison command = new CaptureBotProtectionComparison();
        int code = new CommandLine(command).execute(args);
        System.exit(code == 0 ? command.exitCode : code);
    }

    @Override
    public void run() {
        try {
            validateTool();
            Files.createDirectories(outputDir);

            String toolSlug = slug(tool.replace('_', '-'));
            String urlSlug = urlSlug(url);
            Path plainOutput = outputDir.resolve(
                    "java-screenshot-" + toolSlug + "-full-page-" + urlSlug + ".png"
            );
            Path botProtectionOutput = outputDir.resolve(
                    "java-screenshot-" + toolSlug + "-full-page-bot-protection-" + urlSlug + ".png"
            );

            CaptureResult plain = capture(plainOutput, null, false);
            CaptureResult botProtection = capture(
                    botProtectionOutput,
                    ReliabilityCategory.BOT_PROTECTION,
                    usesStealth(tool)
            );

            printResult("plain", plain, plainOutput);
            printResult("bot_protection", botProtection, botProtectionOutput);
            exitCode = plain.success() && botProtection.success() ? 0 : 1;
        } catch (Exception ex) {
            ex.printStackTrace(System.err);
            exitCode = 1;
        }
    }

    private CaptureResult capture(Path output, ReliabilityCategory category, boolean useStealth) {
        return AdapterFactory.get(tool).capture(new CaptureOptions(
                url,
                output,
                CaptureKind.FULL_PAGE,
                Config.DEFAULT_SELECTOR,
                Config.DEFAULT_VIEWPORT_WIDTH,
                Config.DEFAULT_VIEWPORT_HEIGHT,
                Config.DEFAULT_TIMEOUT_SECONDS,
                2,
                category,
                false,
                useStealth
        ));
    }

    private void validateTool() {
        if (!Config.TOOLS.contains(tool)) {
            throw new IllegalArgumentException("Unknown screenshot tool: " + tool);
        }
    }

    private static boolean usesStealth(String tool) {
        return "playwright".equals(tool);
    }

    private static void printResult(String mode, CaptureResult result, Path output) {
        if (result.success()) {
            System.out.println("ok: " + mode + " -> " + output);
        } else {
            System.out.println("failed: " + mode + " -> " + output + ": " + result.error());
        }
    }

    private static String urlSlug(String value) {
        try {
            URI uri = URI.create(value);
            String source = uri.getHost() == null ? value : uri.getHost();
            if (uri.getPath() != null && !uri.getPath().isBlank() && !"/".equals(uri.getPath())) {
                source += "-" + uri.getPath();
            }
            if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
                source += "-" + uri.getQuery();
            }
            return slug(source);
        } catch (Exception ex) {
            return slug(value);
        }
    }

    private static String slug(String value) {
        String cleaned = value.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return cleaned.isBlank() ? "page" : cleaned;
    }
}
