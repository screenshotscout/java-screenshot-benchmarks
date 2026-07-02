package com.screenshotscout.benchmarks.capture.adapters;

import com.ruiyun.jvppeteer.api.core.Browser;
import com.ruiyun.jvppeteer.api.core.ElementHandle;
import com.ruiyun.jvppeteer.api.core.Page;
import com.ruiyun.jvppeteer.cdp.core.Puppeteer;
import com.ruiyun.jvppeteer.cdp.entities.GoToOptions;
import com.ruiyun.jvppeteer.cdp.entities.LaunchOptions;
import com.ruiyun.jvppeteer.cdp.entities.ScreenshotOptions;
import com.ruiyun.jvppeteer.cdp.entities.Viewport;
import com.ruiyun.jvppeteer.common.PuppeteerLifeCycle;
import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.capture.CaptureAdapter;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ChromiumArguments;
import com.screenshotscout.benchmarks.support.JvppeteerBrowser;
import com.screenshotscout.benchmarks.support.UbolInstaller;
import java.nio.file.Files;
import java.util.List;

public final class JvppeteerAdapter implements CaptureAdapter {
    @Override
    public String name() {
        return "jvppeteer";
    }

    @Override
    public CaptureResult capture(CaptureOptions options) {
        Browser browser = null;
        try {
            Files.createDirectories(options.outputPath().getParent());
            String executablePath = JvppeteerBrowser.ensure();
            LaunchOptions launchOptions = LaunchOptions.builder()
                    .headless(true)
                    .cacheDir(Config.CACHE_DIR.resolve("jvppeteer").toString())
                    .defaultViewport(new Viewport(options.viewportWidth(), options.viewportHeight()))
                    .args(ChromiumArguments.commandLine(options.useUbol()
                            ? UbolInstaller.extensionArgs(UbolInstaller.ensure())
                            : List.of()))
                    .build();
            launchOptions.setExecutablePath(executablePath);
            browser = Puppeteer.launch(launchOptions);
            Page page = browser.newPage();
            page.setViewport(new Viewport(options.viewportWidth(), options.viewportHeight()));

            GoToOptions goToOptions = new GoToOptions();
            goToOptions.setTimeout(options.timeoutSeconds() * 1000);
            goToOptions.setWaitUntil(List.of(PuppeteerLifeCycle.load));
            page.goTo(options.url(), goToOptions);
            if (options.settleSeconds() > 0) {
                Thread.sleep(options.settleSeconds() * 1000L);
            }

            if (options.isFullPage()) {
                ScreenshotOptions screenshotOptions = new ScreenshotOptions(options.outputPath().toString());
                screenshotOptions.setFullPage(true);
                page.screenshot(screenshotOptions);
            } else if (options.isSelector()) {
                ElementHandle element = page.waitForSelector(options.selector());
                element.screenshot(options.outputPath().toString());
            } else {
                page.screenshot(options.outputPath().toString());
            }
            return CaptureResult.success(name(), options);
        } catch (Throwable throwable) {
            return CaptureResult.failure(name(), options, throwable);
        } finally {
            if (browser != null) {
                try {
                    browser.close();
                } catch (Exception ignored) {
                    // Nothing useful to do during adapter cleanup.
                }
            }
        }
    }
}
