package com.screenshotscout.benchmarks.capture;

import com.screenshotscout.benchmarks.Config;
import java.nio.file.Path;

public record CaptureOptions(
        String url,
        Path outputPath,
        CaptureKind kind,
        String selector,
        int viewportWidth,
        int viewportHeight,
        int timeoutSeconds,
        int settleSeconds,
        ReliabilityCategory reliabilityCategory,
        boolean useUbol,
        boolean useStealth
) {
    public CaptureOptions(String url, Path outputPath) {
        this(
                url,
                outputPath,
                CaptureKind.VIEWPORT,
                Config.DEFAULT_SELECTOR,
                Config.DEFAULT_VIEWPORT_WIDTH,
                Config.DEFAULT_VIEWPORT_HEIGHT,
                Config.DEFAULT_TIMEOUT_SECONDS,
                0,
                null,
                false,
                false
        );
    }

    public boolean isFullPage() {
        return kind == CaptureKind.FULL_PAGE || reliabilityCategory == ReliabilityCategory.FULL_PAGE;
    }

    public boolean isSelector() {
        return kind == CaptureKind.SELECTOR;
    }
}
