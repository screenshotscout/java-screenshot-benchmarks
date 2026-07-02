# Running The Project

Run all commands below from the `java-screenshot-benchmarks/` project root unless stated otherwise.

## Install

Install JDK 17 or newer and Maven. Dependencies are pinned for reproducible examples and benchmark runs.

Then install Playwright Chromium:

```bash
mvn compile exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=install chromium"
```

Playwright uses the Chromium browser installed by the Playwright Java CLI. Selenium benchmark runs force Selenium Manager to download Chrome for Testing major version 149 under `.cache/selenium/`. Jvppeteer uses its managed Chrome for Testing version under `.cache/jvppeteer/`.

## Screenshot Scout Credentials

Set an API key before running Screenshot Scout examples or benchmarks:

On Windows PowerShell:

```powershell
$env:SCREENSHOT_SCOUT_ACCESS_KEY = "your_access_key"
```

On macOS/Linux:

```bash
export SCREENSHOT_SCOUT_ACCESS_KEY=your_access_key
```

## Run Examples

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.examples.playwright.Screenshot"
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.examples.selenium.FullPageScreenshot"
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.examples.jvppeteer.ElementScreenshot"
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.examples.screenshotscout.Screenshot"
```

## Run All Benchmarks

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.BenchmarkRun"
```

This creates one timestamped run folder and writes both performance results and reliability grading files into it:

```text
runs/<timestamp>/
  screenshots/
    reliability/
  results/
    performance_raw.csv
    performance_summary.csv
    run_metadata.json
    reliability_raw.csv
```

Limit both benchmark types to one or more tools:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.BenchmarkRun" "-Dexec.args=--tool playwright"
```

Choose the performance screenshot kind:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.BenchmarkRun" "-Dexec.args=--performance-kind full_page"
```

Limit reliability categories:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.BenchmarkRun" "-Dexec.args=--category ads --category cookie_banners"
```

After reviewing the reliability screenshots, fill the `result` column in `reliability_raw.csv` with `pass`, `fail`, or `na`, then create the reliability summary:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.reliability.Summarize" "-Dexec.args=runs/<timestamp>/results/reliability_raw.csv"
```

## Run With Docker

Build the benchmark image from the `java-screenshot-benchmarks/` project root:

```bash
docker build -t java-screenshot-benchmarks .
```

Start an interactive container with only the `runs/` folder mounted out to the host:

```bash
docker run --rm -it \
  --shm-size=2g \
  -e SCREENSHOT_SCOUT_ACCESS_KEY="$SCREENSHOT_SCOUT_ACCESS_KEY" \
  -v "$PWD/runs:/app/runs" \
  java-screenshot-benchmarks
```

Then run the benchmark manually inside the container:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.BenchmarkRun"
```

The container does not set CPU or memory limits, so benchmark results depend on the host machine. The mounted `runs/` directory is the intended persistent output.

Local Chromium-based tools use Docker-compatible launch flags, including `--no-sandbox` and `--disable-gpu`.

## Run Performance Benchmark Only

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.performance.PerformanceRun"
```

By default, this benchmarks normal viewport screenshots. The runner also supports optional screenshot kinds:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.performance.PerformanceRun" "-Dexec.args=--kind viewport"
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.performance.PerformanceRun" "-Dexec.args=--kind full_page"
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.performance.PerformanceRun" "-Dexec.args=--kind selector"
```

When using `--kind selector`, the selector comes from `manifests/performance.toml`.

Limit to one tool:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.performance.PerformanceRun" "-Dexec.args=--tool jvppeteer"
```

## Run Reliability Benchmark Only

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.reliability.ReliabilityRun"
```

This writes screenshots under `runs/<timestamp>/screenshots/reliability/` and a grading scaffold at `runs/<timestamp>/results/reliability_raw.csv`.

Limit to one category and tool:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.reliability.ReliabilityRun" "-Dexec.args=--category ads --tool playwright"
```

Available categories:

- `ads`
- `cookie_banners`
- `full_page`
- `bot_protection`

Available tools:

- `playwright`
- `selenium`
- `jvppeteer`
- `screenshot_scout`

After reviewing the screenshots, fill the `result` column in `reliability_raw.csv` with `pass`, `fail`, or `na`. Leave `notes` optional. Blank `result` cells mean the row has not been reviewed yet.

Create the summary after every row is graded:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.reliability.Summarize" "-Dexec.args=runs/<timestamp>/results/reliability_raw.csv"
```

The summarizer writes `reliability_summary.csv` next to the raw file and refuses to run while any `result` cells are still blank.

## Capture Bot-Protection Comparison Screenshots

To manually compare a normal full-page screenshot with a full-page screenshot using the benchmark's bot-protection mode, run:

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.tools.CaptureBotProtectionComparison" "-Dexec.args=--tool playwright --url https://bot.sannysoft.com/ --output-dir manual-screenshots"
```

This writes:

```text
manual-screenshots/java-screenshot-playwright-full-page-bot-sannysoft-com.png
manual-screenshots/java-screenshot-playwright-full-page-bot-protection-bot-sannysoft-com.png
```

Run the same command in Docker by mounting the output folder:

```bash
docker run --rm -it \
  --shm-size=2g \
  -v "$PWD/manual-screenshots:/app/manual-screenshots" \
  java-screenshot-benchmarks
```

Then run this inside the container:

```bash
mvn -q exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.tools.CaptureBotProtectionComparison" "-Dexec.args=--tool playwright --url https://bot.sannysoft.com/ --output-dir manual-screenshots"
```

This command is for manual inspection and comparison screenshots. It does not write benchmark result files.

## uBlock Origin Lite Smoke

```bash
mvn compile exec:java "-Dexec.mainClass=com.screenshotscout.benchmarks.ubol.Smoke"
```
