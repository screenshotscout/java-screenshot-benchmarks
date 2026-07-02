# Methodology

This companion project supports the Screenshot Scout article [How to Take Website Screenshots in Java (Benchmarked)](https://screenshotscout.com/blog/java-screenshot) and separates article examples from benchmark code.

## Article Examples

The `com.screenshotscout.examples.*` classes are intentionally standalone. They are the code readers can copy from the article.

The default URL is `https://screenshotscout.com/`. Element screenshot examples use `#pricing`.

Playwright uses Playwright-managed Chromium. Selenium benchmark runs use Selenium Manager with Chrome for Testing major version 149 and do not use the machine's installed Chrome. Jvppeteer uses its managed Chrome for Testing version. Local Chromium-based tools use Docker-compatible launch flags, including `--no-sandbox` and `--disable-gpu`.

Selenium full-page screenshots use the standard resize-to-content workaround. The runner measures content width and height with Chrome layout metrics, measures the browser frame delta with `window.outerWidth - window.innerWidth` and `window.outerHeight - window.innerHeight`, and sets the outer window to `max(content size, requested viewport) + frame delta`. Non-reliability full-page captures then take one screenshot. Reliability captures that use full-page screenshots perform a second measure-and-resize pass: resize, settle, resize again, settle again, then screenshot.

## Performance

Performance benchmarks measure one screenshot at a time.

- Each trial is a cold start: launch, capture, close.
- The default run count is 20 measured runs plus 2 warm-ups.
- Warm-ups are written to `performance_raw.csv` but excluded from medians.
- Local browser tools are measured by sampling the worker process and child processes with OSHI.
- Metrics are wall time, peak local RAM usage across the tool's process tree, CPU-seconds, average cores busy, and average CPU load percent.
- CPU and RAM metrics are local to the benchmark machine. CPU-seconds are cumulative local CPU time, average cores busy is `cpu_seconds / wall_time_seconds`, and CPU load percent divides that value by the machine's logical CPU core count.
- uBlock Origin Lite and stealth plugins are not enabled for normal performance runs.

Screenshot Scout rendering is offloaded to Screenshot Scout infrastructure. Wall time measures how long the screenshot request takes from start to finish. Local CPU and RAM numbers represent only the local Java client process and should be described that way.

## Reliability

Reliability benchmarks capture screenshots only. They do not grade success or failure.

There are four separate page manifests:

- ads;
- cookie banners;
- full page;
- bot protection.

The runner captures each page once per tool. Reliability captures use each tool's practical readiness strategy rather than forcing a shared `networkidle` condition. Playwright waits for `load`; Selenium waits for the document load triggered by `driver.get`; Jvppeteer waits for `load`; Screenshot Scout uses its API default readiness behavior. All reliability captures then use a fixed 2-second settle delay at each tool's final pre-capture point. Selenium reliability captures that use full-page screenshots settle after each resize pass. This makes the comparison representative of practical use, but readiness semantics are not identical across tools.

Ad-removal reliability uses full-page screenshots because ads often appear below the initial viewport. Full-page reliability does not enable cleanup features. Cookie banner and bot protection reliability use viewport screenshots.

The reliability runner writes `reliability_raw.csv` as a grading scaffold. It includes one row for every attempted category, URL, and tool combination, including failed captures. `result` and `notes` are left blank for manual review. Grade only the behavior targeted by the category: if a screenshot has unrelated visual imperfections but still passes the intended check, mark it as `pass`. If a screenshot is unusable because of an unrelated obstruction, mark it as `na` rather than counting it as a category failure. Valid `result` values are `pass`, `fail`, `na`, or blank. Blank means not reviewed yet; `na` means reviewed but excluded from the metric.

After manual grading, run the reliability summarizer to create `reliability_summary.csv`. The summarizer refuses to write a summary while any rows are still blank, so unfinished grading cannot be published accidentally.

### Cleanup Blocking

Local browser libraries use uBlock Origin Lite for:

- ad removal;
- cookie banner removal.

uBOL is downloaded from the official `uBlockOrigin/uBOL-home` release ZIP on first use and cached under `.cache/`. It is not committed to this repository.

uBOL Lite is Manifest V3 based and is less powerful than full uBlock Origin. Cookie banner cleanup is visual blocking/hiding, not consent-state management.

Screenshot Scout uses documented API options:

- `block_ads=true`;
- `block_cookie_banners=true`.

### Bot Protection

Stealth plugins are used only for bot protection reliability captures.

- Playwright uses `playwright-stealth-4j`.
- Selenium runs default automation for this category. The off-the-shelf `com.valensas:undetected-chrome-driver:0.0.1` candidate was checked, but its published artifact is compiled for Java 21 and is not compatible with this JDK 17 benchmark project.
- Jvppeteer uses its default automation behavior because no mature packaged Java stealth plugin was found.
- Screenshot Scout is tested with its default screenshot API behavior.

No custom site-specific bypass code, CAPTCHA solving, proxy rotation, or hand-written stealth scripts are part of this benchmark.

## Outputs

Each run is timestamped:

```text
runs/<timestamp>/
  screenshots/
    reliability/
  results/
```

The only non-screenshot output files are:

- `performance_raw.csv`;
- `performance_summary.csv`;
- `run_metadata.json`;
- `reliability_raw.csv`;
- `reliability_summary.csv` after manual grading and summarization.

## Known Limitations

- Official numbers should be run on a named Linux VPS, but scripts are designed to run on Windows, macOS, and Linux.
- Reliability results are point-in-time snapshots because websites, browser versions, and filter lists change.
- Datacenter IPs may affect bot protection results.
- The current performance URL is the Screenshot Scout homepage. If the homepage changes, official numbers may change too.
- Very tall pages may hit browser-specific full-page screenshot limits.
- Cross-platform CPU/RAM sampling uses OS process APIs, so official numbers should be produced in one canonical environment.
