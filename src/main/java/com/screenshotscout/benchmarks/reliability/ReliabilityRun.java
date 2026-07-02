package com.screenshotscout.benchmarks.reliability;

import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.capture.AdapterFactory;
import com.screenshotscout.benchmarks.capture.CaptureKind;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ReliabilityCategory;
import com.screenshotscout.benchmarks.reporting.ReliabilityReporter;
import com.screenshotscout.benchmarks.support.ManifestReader;
import com.screenshotscout.benchmarks.support.RunMetadata;
import com.screenshotscout.benchmarks.support.RunPaths;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import picocli.CommandLine;

@CommandLine.Command(name = "reliability", mixinStandardHelpOptions = true, description = "Capture reliability screenshots.")
public final class ReliabilityRun implements Runnable {
    @CommandLine.Option(names = "--run-id")
    String runId;
    @CommandLine.Option(names = "--tool")
    List<String> tools;
    @CommandLine.Option(names = "--category")
    List<String> categories;

    public int exitCode = 0;

    public static void main(String[] args) {
        ReliabilityRun command = new ReliabilityRun();
        int code = new CommandLine(command).execute(args);
        System.exit(code == 0 ? command.exitCode : code);
    }

    @Override
    public void run() {
        try {
            List<String> selectedTools = tools == null || tools.isEmpty() ? Config.TOOLS : tools;
            selectedTools.forEach(this::validateTool);
            List<String> selectedCategories = categories == null || categories.isEmpty()
                    ? List.of("ads", "cookie_banners", "full_page", "bot_protection")
                    : categories;
            selectedCategories.forEach(this::validateCategory);

            RunPaths.Dirs dirs = RunPaths.create(runId);
            RunMetadata.write(dirs.resultsDir().resolve("run_metadata.json"), RunMetadata.collect(dirs.runId()));
            List<ManifestReader.ReliabilityPage> pages = new ArrayList<>();
            for (String category : selectedCategories) {
                pages.addAll(ManifestReader.readReliabilityManifest(category, Config.RELIABILITY_MANIFESTS.get(category)));
            }

            boolean failed = false;
            List<Map<String, Object>> rows = new ArrayList<>();
            for (ManifestReader.ReliabilityPage page : pages) {
                ReliabilityCategory category = ReliabilityCategory.from(page.category());
                for (String tool : selectedTools) {
                    Path output = dirs.screenshotsDir()
                            .resolve("reliability")
                            .resolve(page.category())
                            .resolve(tool)
                            .resolve(RunPaths.safeUrlFilename(page.url()) + ".png");
                    CaptureResult result = AdapterFactory.get(tool).capture(new CaptureOptions(
                            page.url(),
                            output,
                            kindForCategory(category),
                            Config.DEFAULT_SELECTOR,
                            Config.DEFAULT_VIEWPORT_WIDTH,
                            Config.DEFAULT_VIEWPORT_HEIGHT,
                            Config.DEFAULT_TIMEOUT_SECONDS,
                            2,
                            category,
                            usesUbol(tool, category),
                            usesStealth(tool, category)
                    ));
                    if (result.success()) {
                        System.out.println("ok: " + page.category() + "/" + tool + "/" + page.url());
                    } else {
                        failed = true;
                        System.out.println("failed: " + page.category() + "/" + tool + "/" + page.url() + ": " + result.error());
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("category", page.category());
                    row.put("url", page.url());
                    row.put("tool", tool);
                    row.put("screenshot", dirs.runDir().relativize(output).toString().replace('\\', '/'));
                    row.put("capture_success", Boolean.toString(result.success()));
                    row.put("capture_error", result.error());
                    row.put("result", "");
                    row.put("notes", "");
                    rows.add(row);
                }
            }
            ReliabilityReporter.writeRaw(dirs.resultsDir().resolve("reliability_raw.csv"), rows);
            System.out.println("Wrote screenshots to " + dirs.screenshotsDir());
            System.out.println("Wrote raw reliability rows to " + dirs.resultsDir().resolve("reliability_raw.csv"));
            exitCode = failed ? 1 : 0;
        } catch (Exception ex) {
            ex.printStackTrace(System.err);
            exitCode = 1;
        }
    }

    private void validateTool(String tool) {
        if (!Config.TOOLS.contains(tool)) {
            throw new IllegalArgumentException("Unknown screenshot tool: " + tool);
        }
    }

    private void validateCategory(String category) {
        if (!Config.RELIABILITY_MANIFESTS.containsKey(category)) {
            throw new IllegalArgumentException("Unknown reliability category: " + category);
        }
    }

    private static CaptureKind kindForCategory(ReliabilityCategory category) {
        if (category == ReliabilityCategory.ADS || category == ReliabilityCategory.FULL_PAGE) {
            return CaptureKind.FULL_PAGE;
        }
        return CaptureKind.VIEWPORT;
    }

    private static boolean usesUbol(String tool, ReliabilityCategory category) {
        return !"screenshot_scout".equals(tool)
                && (category == ReliabilityCategory.ADS || category == ReliabilityCategory.COOKIE_BANNERS);
    }

    private static boolean usesStealth(String tool, ReliabilityCategory category) {
        if (category != ReliabilityCategory.BOT_PROTECTION) {
            return false;
        }
        return "playwright".equals(tool);
    }
}
