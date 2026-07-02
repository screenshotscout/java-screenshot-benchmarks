package com.screenshotscout.examples.screenshotscout;

import static java.net.URLEncoder.encode;
import static java.nio.charset.StandardCharsets.UTF_8;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

public class ElementScreenshot {
    public static void main(String[] args) throws Exception {
        String accessKey = System.getenv("SCREENSHOT_SCOUT_ACCESS_KEY");
        String url = "https://screenshotscout.com/";
        String selector = "#pricing";

        String endpoint = "https://api.screenshotscout.com/v1/capture?access_key=%s&url=%s&selector=%s"
                .formatted(encode(accessKey, UTF_8), encode(url, UTF_8), encode(selector, UTF_8));
        byte[] screenshot = HttpClient.newHttpClient()
                .send(HttpRequest.newBuilder(URI.create(endpoint)).build(), HttpResponse.BodyHandlers.ofByteArray())
                .body();
        Files.write(Path.of("element_screenshot.png"), screenshot);
    }
}
