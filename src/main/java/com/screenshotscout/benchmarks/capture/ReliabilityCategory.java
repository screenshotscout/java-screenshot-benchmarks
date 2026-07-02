package com.screenshotscout.benchmarks.capture;

public enum ReliabilityCategory {
    ADS("ads"),
    COOKIE_BANNERS("cookie_banners"),
    FULL_PAGE("full_page"),
    BOT_PROTECTION("bot_protection");

    private final String value;

    ReliabilityCategory(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static ReliabilityCategory from(String value) {
        for (ReliabilityCategory category : values()) {
            if (category.value.equals(value)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown reliability category: " + value);
    }
}
