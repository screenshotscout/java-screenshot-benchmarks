package com.screenshotscout.benchmarks.capture.adapters;

import com.screenshotscout.benchmarks.Config;
import com.screenshotscout.benchmarks.capture.CaptureAdapter;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ChromiumArguments;
import com.screenshotscout.benchmarks.support.UbolInstaller;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.manager.SeleniumManager;
import org.openqa.selenium.manager.SeleniumManagerOutput.Result;

public final class SeleniumAdapter implements CaptureAdapter {
    @Override
    public String name() {
        return "selenium";
    }

    @Override
    public CaptureResult capture(CaptureOptions options) {
        WebDriver driver = null;
        try {
            Files.createDirectories(options.outputPath().getParent());
            driver = buildDriver(options);
            driver.manage().timeouts().pageLoadTimeout(java.time.Duration.ofSeconds(options.timeoutSeconds()));
            driver.get(options.url());

            if (options.isFullPage()) {
                saveFullPage((ChromeDriver) driver, options);
            } else if (options.isSelector()) {
                settle(options);
                WebElement element = driver.findElement(By.cssSelector(options.selector()));
                copy(element.getScreenshotAs(OutputType.FILE), options.outputPath());
            } else {
                settle(options);
                copy(((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE), options.outputPath());
            }
            return CaptureResult.success(name(), options);
        } catch (Throwable throwable) {
            return CaptureResult.failure(name(), options, throwable);
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    private WebDriver buildDriver(CaptureOptions options) throws Exception {
        ManagedChrome chrome = managedChromePaths();
        ChromeOptions chromeOptions = new ChromeOptions();
        chromeOptions.setBinary(chrome.browserPath().toString());
        applyCommonOptions(chromeOptions, options);

        if (options.useStealth()) {
            throw new IllegalStateException("No JDK 17-compatible off-the-shelf Selenium Java stealth package is configured.");
        }

        ChromeDriverService service = new ChromeDriverService.Builder()
                .usingDriverExecutable(chrome.driverPath().toFile())
                .build();
        return new ChromeDriver(service, chromeOptions);
    }

    private static void applyCommonOptions(ChromeOptions chromeOptions, CaptureOptions options) throws Exception {
        chromeOptions.addArguments("--headless=new");
        chromeOptions.addArguments("--window-size=" + options.viewportWidth() + "," + options.viewportHeight());
        chromeOptions.addArguments(ChromiumArguments.commandLine(List.of()));
        if (options.useUbol()) {
            chromeOptions.addArguments(UbolInstaller.extensionArgs(UbolInstaller.ensure()));
        }
    }

    private static ManagedChrome managedChromePaths() {
        System.setProperty("SE_CACHE_PATH", Config.CACHE_DIR.resolve("selenium").toString());
        Result result = SeleniumManager.getInstance().getBinaryPaths(List.of(
                "--browser", "chrome",
                "--browser-version", Config.SELENIUM_CHROME_VERSION,
                "--force-browser-download"
        ));
        if (result.getDriverPath() == null || result.getBrowserPath() == null) {
            throw new IllegalStateException("Selenium Manager did not return Chrome and ChromeDriver paths: " + result);
        }
        return new ManagedChrome(Path.of(result.getDriverPath()), Path.of(result.getBrowserPath()));
    }

    private static void saveFullPage(ChromeDriver driver, CaptureOptions options) throws Exception {
        resizeToFullPage(driver, options);
        settle(options);
        if (options.reliabilityCategory() != null) {
            resizeToFullPage(driver, options);
            settle(options);
        }
        copy(driver.getScreenshotAs(OutputType.FILE), options.outputPath());
    }

    private static void settle(CaptureOptions options) throws InterruptedException {
        if (options.settleSeconds() > 0) {
            Thread.sleep(options.settleSeconds() * 1000L);
        }
    }

    private static void resizeToFullPage(ChromeDriver driver, CaptureOptions options) {
        Map<String, Object> metrics = driver.executeCdpCommand("Page.getLayoutMetrics", Map.of());
        Map<?, ?> contentSize = (Map<?, ?>) metrics.get("contentSize");
        int contentWidth = (int) Math.ceil(((Number) contentSize.get("width")).doubleValue());
        int contentHeight = (int) Math.ceil(((Number) contentSize.get("height")).doubleValue());
        int frameWidth = ((Number) driver.executeScript("return window.outerWidth - window.innerWidth;")).intValue();
        int frameHeight = ((Number) driver.executeScript("return window.outerHeight - window.innerHeight;")).intValue();
        driver.manage().window().setSize(new Dimension(
                Math.max(contentWidth, options.viewportWidth()) + frameWidth,
                Math.max(contentHeight, options.viewportHeight()) + frameHeight
        ));
    }

    private static void copy(File source, Path target) throws Exception {
        Files.copy(source.toPath(), target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private record ManagedChrome(Path driverPath, Path browserPath) {
    }
}
