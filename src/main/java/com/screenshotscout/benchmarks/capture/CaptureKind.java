package com.screenshotscout.benchmarks.capture;

public enum CaptureKind {
    VIEWPORT("viewport"),
    FULL_PAGE("full_page"),
    SELECTOR("selector");

    private final String value;

    CaptureKind(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static CaptureKind from(String value) {
        for (CaptureKind kind : values()) {
            if (kind.value.equals(value)) {
                return kind;
            }
        }
        throw new IllegalArgumentException("Unknown capture kind: " + value);
    }
}
