package com.screenshotscout.benchmarks.support;

import com.ruiyun.jvppeteer.cdp.core.Puppeteer;
import com.ruiyun.jvppeteer.cdp.entities.FetcherOptions;
import com.ruiyun.jvppeteer.cdp.entities.RevisionInfo;
import com.ruiyun.jvppeteer.common.BrowserRevision;
import com.ruiyun.jvppeteer.common.Product;
import com.screenshotscout.benchmarks.Config;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class JvppeteerBrowser {
    private JvppeteerBrowser() {
    }

    public static String ensure() throws Exception {
        FetcherOptions options = new FetcherOptions();
        options.setCacheDir(Config.CACHE_DIR.resolve("jvppeteer").toString());
        options.setProduct(Product.Chrome);
        options.setVersion(BrowserRevision.getVersion(Product.Chrome));

        RevisionInfo revision = Puppeteer.downloadBrowser(options);
        Path executable = Path.of(revision.getExecutablePath());
        if (!Files.exists(executable)) {
            extractDownloadedArchive(revision, executable);
        }
        if (!Files.exists(executable)) {
            throw new IllegalStateException("Jvppeteer browser executable was not installed: " + executable);
        }
        ensureExecutableTree(executable.getParent());
        if (!Files.isExecutable(executable) && !executable.toFile().setExecutable(true, false)) {
            throw new IllegalStateException("Jvppeteer browser is not executable: " + executable);
        }
        return executable.toString();
    }

    private static void extractDownloadedArchive(RevisionInfo revision, Path executable) throws IOException {
        Path executableDir = executable.getParent();
        if (executableDir == null) {
            return;
        }

        Path folder = Path.of(revision.getFolderPath());
        Path archive = folder.resolve(executableDir.getFileName() + ".zip");
        if (!Files.exists(archive)) {
            return;
        }

        unzip(archive, folder);
        Files.deleteIfExists(archive);
    }

    private static void unzip(Path archive, Path destination) throws IOException {
        Files.createDirectories(destination);
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path target = destination.resolve(entry.getName()).normalize();
                if (!target.startsWith(destination)) {
                    throw new IOException("Archive entry escapes target directory: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
                }
                zip.closeEntry();
            }
        }
    }

    private static void ensureExecutableTree(Path browserDir) throws IOException {
        if (browserDir == null || System.getProperty("os.name").toLowerCase().contains("win")) {
            return;
        }

        try (Stream<Path> paths = Files.walk(browserDir)) {
            paths.filter(Files::isRegularFile)
                    .forEach(path -> path.toFile().setExecutable(true, false));
        }
    }
}
