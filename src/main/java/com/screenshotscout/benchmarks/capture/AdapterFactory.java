package com.screenshotscout.benchmarks.capture;

import com.screenshotscout.benchmarks.capture.adapters.JvppeteerAdapter;
import com.screenshotscout.benchmarks.capture.adapters.PlaywrightAdapter;
import com.screenshotscout.benchmarks.capture.adapters.ScreenshotScoutAdapter;
import com.screenshotscout.benchmarks.capture.adapters.SeleniumAdapter;

public final class AdapterFactory {
    private AdapterFactory() {
    }

    public static CaptureAdapter get(String tool) {
        return switch (tool) {
            case "playwright" -> new PlaywrightAdapter();
            case "selenium" -> new SeleniumAdapter();
            case "jvppeteer" -> new JvppeteerAdapter();
            case "screenshot_scout" -> new ScreenshotScoutAdapter();
            default -> throw new IllegalArgumentException("Unknown screenshot tool: " + tool);
        };
    }
}
