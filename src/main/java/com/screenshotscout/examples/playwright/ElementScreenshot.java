package com.screenshotscout.examples.playwright;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import java.nio.file.Paths;

public class ElementScreenshot {
    public static void main(String[] args) {
        String url = "https://screenshotscout.com/";
        String selector = "#pricing";

        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch()) {
            Page page = browser.newPage(new Browser.NewPageOptions().setViewportSize(1920, 1080));
            page.navigate(url);
            page.locator(selector).screenshot(new Locator.ScreenshotOptions()
                    .setPath(Paths.get("element_screenshot.png")));
        }
    }
}
