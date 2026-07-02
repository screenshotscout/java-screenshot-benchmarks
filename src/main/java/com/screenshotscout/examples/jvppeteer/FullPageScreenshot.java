package com.screenshotscout.examples.jvppeteer;

import com.ruiyun.jvppeteer.api.core.Browser;
import com.ruiyun.jvppeteer.api.core.Page;
import com.ruiyun.jvppeteer.cdp.core.Puppeteer;
import com.ruiyun.jvppeteer.cdp.entities.LaunchOptions;
import com.ruiyun.jvppeteer.cdp.entities.ScreenshotOptions;
import com.ruiyun.jvppeteer.cdp.entities.Viewport;

public class FullPageScreenshot {
    public static void main(String[] args) throws Exception {
        String url = "https://screenshotscout.com/";

        Puppeteer.downloadBrowser();
        Browser browser = Puppeteer.launch(LaunchOptions.builder()
                .defaultViewport(new Viewport(1920, 1080))
                .build());
        try {
            Page page = browser.newPage();
            page.goTo(url);
            ScreenshotOptions options = new ScreenshotOptions("full_page_screenshot.png");
            options.setFullPage(true);
            page.screenshot(options);
        } finally {
            browser.close();
        }
    }
}
