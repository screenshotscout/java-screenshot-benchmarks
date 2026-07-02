package com.screenshotscout.benchmarks.capture;

public interface CaptureAdapter {
    String name();

    CaptureResult capture(CaptureOptions options);
}
