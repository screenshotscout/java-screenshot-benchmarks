package com.screenshotscout.benchmarks.capture.adapters;

import com.screenshotscout.benchmarks.capture.CaptureAdapter;
import com.screenshotscout.benchmarks.capture.CaptureOptions;
import com.screenshotscout.benchmarks.capture.CaptureResult;
import com.screenshotscout.benchmarks.capture.ReliabilityCategory;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ScreenshotScoutAdapter implements CaptureAdapter {
    private static final String API_URL = "https://api.screenshotscout.com/v1/capture";

    @Override
    public String name() {
        return "screenshot_scout";
    }

    @Override
    public CaptureResult capture(CaptureOptions options) {
        try {
            Files.createDirectories(options.outputPath().getParent());
            String accessKey = System.getenv("SCREENSHOT_SCOUT_ACCESS_KEY");
            if (accessKey == null || accessKey.isBlank()) {
                throw new IllegalStateException("SCREENSHOT_SCOUT_ACCESS_KEY is not set.");
            }
            Map<String, String> params = new LinkedHashMap<>();
            params.put("access_key", accessKey);
            params.put("url", options.url());
            if (options.isFullPage()) {
                params.put("full_page", "true");
            }
            if (options.isSelector()) {
                params.put("selector", options.selector());
            }
            if (options.reliabilityCategory() != null && options.settleSeconds() > 0) {
                params.put("delay", Integer.toString(options.settleSeconds()));
            }
            if (options.reliabilityCategory() == ReliabilityCategory.ADS) {
                params.put("block_ads", "true");
            } else if (options.reliabilityCategory() == ReliabilityCategory.COOKIE_BANNERS) {
                params.put("block_cookie_banners", "true");
            }

            HttpRequest request = HttpRequest.newBuilder(URI.create(API_URL + "?" + encode(params)))
                    .timeout(java.time.Duration.ofSeconds(options.timeoutSeconds()))
                    .GET()
                    .build();
            HttpResponse<byte[]> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Screenshot Scout returned HTTP " + response.statusCode() + " for " + request.uri());
            }
            Files.write(options.outputPath(), response.body());
            return CaptureResult.success(name(), options);
        } catch (Throwable throwable) {
            return CaptureResult.failure(name(), options, throwable);
        }
    }

    private static String encode(Map<String, String> params) {
        return params.entrySet().stream()
                .map(entry -> url(entry.getKey()) + "=" + url(entry.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static String url(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
