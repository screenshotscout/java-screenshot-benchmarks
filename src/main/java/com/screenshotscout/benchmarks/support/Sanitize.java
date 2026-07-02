package com.screenshotscout.benchmarks.support;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Sanitize {
    private static final String SCREENSHOT_SCOUT_API_HOST = "api.screenshotscout.com";
    private static final Set<String> SENSITIVE_QUERY_KEYS = Set.of(
            "access_key", "signature", "cookies", "proxy", "headers"
    );
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s\"'<>]+");

    private Sanitize() {
    }

    public static String text(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        Matcher matcher = URL_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(requestUrl(matcher.group())));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    public static String requestUrl(String rawUrl) {
        try {
            URI uri = new URI(rawUrl);
            if (!SCREENSHOT_SCOUT_API_HOST.equals(uri.getHost())) {
                return rawUrl;
            }
            String query = uri.getRawQuery();
            if (query == null || query.isBlank()) {
                return rawUrl;
            }
            StringBuilder redacted = new StringBuilder();
            for (String pair : query.split("&", -1)) {
                String[] parts = pair.split("=", 2);
                String key = decode(parts[0]);
                String value = parts.length == 2 ? decode(parts[1]) : "";
                if (SENSITIVE_QUERY_KEYS.contains(key.toLowerCase())) {
                    value = "<redacted>";
                }
                if (!redacted.isEmpty()) {
                    redacted.append('&');
                }
                redacted.append(encode(key)).append('=').append(encode(value));
            }
            StringBuilder rebuilt = new StringBuilder();
            rebuilt.append(uri.getScheme()).append("://").append(uri.getAuthority()).append(uri.getPath());
            rebuilt.append('?').append(redacted);
            if (uri.getFragment() != null) {
                rebuilt.append('#').append(uri.getFragment());
            }
            return rebuilt.toString();
        } catch (URISyntaxException | IllegalArgumentException ex) {
            return rawUrl;
        }
    }

    private static String decode(String value) {
        return java.net.URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
