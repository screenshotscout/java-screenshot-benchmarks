package com.screenshotscout.benchmarks.capture;

import java.util.ArrayList;
import java.util.List;

public final class ChromiumArguments {
    private ChromiumArguments() {
    }

    public static List<String> commandLine(List<String> extraArgs) {
        List<String> args = new ArrayList<>();
        args.add("--no-sandbox");
        args.add("--disable-gpu");
        args.add("--disable-sync");
        args.add("--no-first-run");
        args.add("--disable-logging");
        args.add("--log-level=3");
        args.addAll(extraArgs);
        return args;
    }
}
