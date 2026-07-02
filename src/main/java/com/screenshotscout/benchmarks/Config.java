package com.screenshotscout.benchmarks;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class Config {
    public static final Path PROJECT_ROOT = Path.of("").toAbsolutePath().normalize();
    public static final Path MANIFESTS_DIR = PROJECT_ROOT.resolve("manifests");
    public static final Path RUNS_DIR = PROJECT_ROOT.resolve("runs");
    public static final Path CACHE_DIR = PROJECT_ROOT.resolve(".cache");

    public static final String DEFAULT_URL = "https://screenshotscout.com/";
    public static final String DEFAULT_SELECTOR = "#pricing";
    public static final int DEFAULT_VIEWPORT_WIDTH = 1920;
    public static final int DEFAULT_VIEWPORT_HEIGHT = 1080;
    public static final int DEFAULT_TIMEOUT_SECONDS = 120;
    public static final String SELENIUM_CHROME_VERSION = "149";

    public static final List<String> TOOLS = List.of(
            "playwright",
            "selenium",
            "jvppeteer",
            "screenshot_scout"
    );
    public static final List<String> LOCAL_BROWSER_TOOLS = List.of(
            "playwright",
            "selenium",
            "jvppeteer"
    );

    public static final Map<String, Path> RELIABILITY_MANIFESTS = Map.of(
            "ads", MANIFESTS_DIR.resolve("reliability_ads.csv"),
            "cookie_banners", MANIFESTS_DIR.resolve("reliability_cookie_banners.csv"),
            "full_page", MANIFESTS_DIR.resolve("reliability_full_page.csv"),
            "bot_protection", MANIFESTS_DIR.resolve("reliability_bot_protection.csv")
    );

    private Config() {
    }
}
