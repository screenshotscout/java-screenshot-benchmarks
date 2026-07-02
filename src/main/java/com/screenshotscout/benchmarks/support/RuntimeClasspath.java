package com.screenshotscout.benchmarks.support;

import com.screenshotscout.benchmarks.Config;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class RuntimeClasspath {
    private RuntimeClasspath() {
    }

    public static String ensure() throws IOException, InterruptedException {
        Path target = Config.PROJECT_ROOT.resolve("target");
        Files.createDirectories(target);
        Path classpathFile = target.resolve("classpath.txt");
        Process process = new ProcessBuilder(
                mavenBinary(),
                "-q",
                "dependency:build-classpath",
                "-Dmdep.outputFile=" + classpathFile,
                "-DincludeScope=runtime"
        )
                .directory(Config.PROJECT_ROOT.toFile())
                .inheritIO()
                .start();
        int code = process.waitFor();
        if (code != 0) {
            throw new IOException("Could not build Maven runtime classpath.");
        }

        List<String> entries = new ArrayList<>();
        entries.add(target.resolve("classes").toString());
        if (Files.exists(classpathFile)) {
            String dependencyClasspath = Files.readString(classpathFile).trim();
            if (!dependencyClasspath.isBlank()) {
                entries.add(dependencyClasspath);
            }
        }
        return String.join(java.io.File.pathSeparator, entries);
    }

    public static String javaBinary() {
        String executable = isWindows() ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", executable).toString();
    }

    public static String mavenBinary() {
        return isWindows() ? "mvn.cmd" : "mvn";
    }

    private static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }
}
