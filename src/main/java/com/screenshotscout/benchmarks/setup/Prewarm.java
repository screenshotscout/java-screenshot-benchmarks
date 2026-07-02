package com.screenshotscout.benchmarks.setup;

import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.support.JvppeteerBrowser;
import com.screenshotscout.benchmarks.support.UbolInstaller;
import java.util.List;
import org.openqa.selenium.manager.SeleniumManager;
import org.openqa.selenium.manager.SeleniumManagerOutput.Result;

public final class Prewarm {
    private Prewarm() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("uBOL: " + UbolInstaller.ensure());

        System.setProperty("SE_CACHE_PATH", Config.CACHE_DIR.resolve("selenium").toString());
        Result selenium = SeleniumManager.getInstance().getBinaryPaths(List.of(
                "--browser", "chrome",
                "--browser-version", Config.SELENIUM_CHROME_VERSION,
                "--force-browser-download"
        ));
        System.out.println("Selenium Chrome: " + selenium.getBrowserPath());
        System.out.println("Selenium ChromeDriver: " + selenium.getDriverPath());

        System.out.println("Jvppeteer Chrome: " + JvppeteerBrowser.ensure());
    }
}
