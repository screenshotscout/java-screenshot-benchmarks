package com.screenshotscout.examples.playwright;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import java.nio.file.Paths;

public class FullPageScreenshot {
    public static void main(String[] args) {
        String url = "https://screenshotscout.com/";

        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch()) {
            Page page = browser.newPage(new Browser.NewPageOptions().setViewportSize(1920, 1080));
            page.navigate(url);
            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(Paths.get("full_page_screenshot.png"))
                    .setFullPage(true));
        }
    }
}
