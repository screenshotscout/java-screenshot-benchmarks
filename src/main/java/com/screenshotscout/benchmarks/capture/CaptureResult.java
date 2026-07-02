package com.screenshotscout.benchmarks.capture;

import com.screenshotscout.benchmarks.support.Sanitize;

public record CaptureResult(
        String tool,
        String url,
        String outputPath,
        boolean success,
        String error
) {
    public static CaptureResult success(String tool, CaptureOptions options) {
        return new CaptureResult(tool, options.url(), options.outputPath().toString(), true, "");
    }

    public static CaptureResult failure(String tool, CaptureOptions options, Throwable throwable) {
        String error = Sanitize.text(throwable.getClass().getSimpleName() + ": " + throwable.getMessage());
        return new CaptureResult(tool, options.url(), options.outputPath().toString(), false, error);
    }
}
