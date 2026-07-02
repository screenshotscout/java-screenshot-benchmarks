package com.screenshotscout.benchmarks.capture.adapters;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.screenshotscout.benchmarks.capture.CaptureAdapter;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ChromiumArguments;
import com.screenshotscout.benchmarks.support.UbolInstaller;
import io.github.kihdev.playwright.stealth4j.Stealth4j;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class PlaywrightAdapter implements CaptureAdapter {
    @Override
    public String name() {
        return "playwright";
    }

    @Override
    public CaptureResult capture(CaptureOptions options) {
        try {
            Files.createDirectories(options.outputPath().getParent());
            try (Playwright playwright = Playwright.create()) {
                if (options.useUbol()) {
                    captureWithExtension(playwright, options);
                } else {
                    captureNormal(playwright, options);
                }
            }
            return CaptureResult.success(name(), options);
        } catch (Throwable throwable) {
            return CaptureResult.failure(name(), options, throwable);
        }
    }

    private void captureNormal(Playwright playwright, CaptureOptions options) {
        try (Browser browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions()
                        .setHeadless(true)
                        .setArgs(ChromiumArguments.commandLine(List.of()))
        )) {
            BrowserContext context = browser.newContext(
                    new Browser.NewContextOptions().setViewportSize(options.viewportWidth(), options.viewportHeight())
            );
            Page page = options.useStealth() ? Stealth4j.newStealthPage(context) : context.newPage();
            capturePage(page, options);
            context.close();
        }
    }

    private void captureWithExtension(Playwright playwright, CaptureOptions options) throws Exception {
        Path extensionDir = UbolInstaller.ensure();
        Path userDataDir = Files.createTempDirectory("pw-ubol-");
        BrowserContext context = playwright.chromium().launchPersistentContext(
                userDataDir,
                new BrowserType.LaunchPersistentContextOptions()
                        .setChannel("chromium")
                        .setHeadless(true)
                        .setViewportSize(options.viewportWidth(), options.viewportHeight())
                        .setArgs(ChromiumArguments.commandLine(UbolInstaller.extensionArgs(extensionDir)))
        );
        try {
            Page page = context.newPage();
            capturePage(page, options);
        } finally {
            context.close();
            deleteTree(userDataDir);
        }
    }

    private void capturePage(Page page, CaptureOptions options) {
        page.navigate(
                options.url(),
                new Page.NavigateOptions().setWaitUntil(com.microsoft.playwright.options.WaitUntilState.LOAD)
                        .setTimeout(options.timeoutSeconds() * 1000.0)
        );
        if (options.settleSeconds() > 0) {
            page.waitForTimeout(options.settleSeconds() * 1000.0);
        }
        if (options.isFullPage()) {
            page.screenshot(new Page.ScreenshotOptions().setPath(options.outputPath()).setFullPage(true));
        } else if (options.isSelector()) {
            page.locator(options.selector()).screenshot(new Locator.ScreenshotOptions().setPath(options.outputPath()));
        } else {
            page.screenshot(new Page.ScreenshotOptions().setPath(options.outputPath()));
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
