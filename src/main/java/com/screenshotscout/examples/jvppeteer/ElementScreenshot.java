package com.screenshotscout.examples.jvppeteer;

import com.ruiyun.jvppeteer.api.core.Browser;
import com.ruiyun.jvppeteer.api.core.ElementHandle;
import com.ruiyun.jvppeteer.api.core.Page;
import com.ruiyun.jvppeteer.cdp.core.Puppeteer;
import com.ruiyun.jvppeteer.cdp.entities.LaunchOptions;
import com.ruiyun.jvppeteer.cdp.entities.Viewport;

public class ElementScreenshot {
    public static void main(String[] args) throws Exception {
        String url = "https://screenshotscout.com/";
        String selector = "#pricing";

        Puppeteer.downloadBrowser();
        Browser browser = Puppeteer.launch(LaunchOptions.builder()
                .defaultViewport(new Viewport(1920, 1080))
                .build());
        try {
            Page page = browser.newPage();
            page.goTo(url);
            ElementHandle element = page.waitForSelector(selector);
            element.screenshot("element_screenshot.png");
        } finally {
            browser.close();
        }
    }
}
