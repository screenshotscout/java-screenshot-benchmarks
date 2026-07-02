package com.screenshotscout.examples.selenium;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

public class FullPageScreenshot {
    public static void main(String[] args) throws Exception {
        String url = "https://screenshotscout.com/";
        int viewportWidth = 1920;
        int viewportHeight = 1080;

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--window-size=" + viewportWidth + "," + viewportHeight);

        ChromeDriver driver = new ChromeDriver(options);
        try {
            driver.get(url);
            resizeToFullPage(driver, viewportWidth, viewportHeight);
            Thread.sleep(2000);
            resizeToFullPage(driver, viewportWidth, viewportHeight);
            Thread.sleep(2000);
            File screenshot = driver.getScreenshotAs(OutputType.FILE);
            Files.copy(screenshot.toPath(), Path.of("full_page_screenshot.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            driver.quit();
        }
    }

    private static void resizeToFullPage(ChromeDriver driver, int viewportWidth, int viewportHeight) {
        Map<String, Object> metrics = driver.executeCdpCommand("Page.getLayoutMetrics", Map.of());
        Map<?, ?> contentSize = (Map<?, ?>) metrics.get("contentSize");
        int contentWidth = (int) Math.ceil(((Number) contentSize.get("width")).doubleValue());
        int contentHeight = (int) Math.ceil(((Number) contentSize.get("height")).doubleValue());
        int frameWidth = ((Number) driver.executeScript("return window.outerWidth - window.innerWidth;")).intValue();
        int frameHeight = ((Number) driver.executeScript("return window.outerHeight - window.innerHeight;")).intValue();
        driver.manage().window().setSize(new Dimension(
                Math.max(contentWidth, viewportWidth) + frameWidth,
                Math.max(contentHeight, viewportHeight) + frameHeight
        ));
    }
}
