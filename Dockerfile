FROM maven:3.9.11-eclipse-temurin-17

ENV MAVEN_OPTS="-Djava.awt.headless=true"
ENV PLAYWRIGHT_BROWSERS_PATH=/ms-playwright

WORKDIR /app

COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

COPY . .

RUN mvn -q -DskipTests compile \
    && mvn -q exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install-deps chromium" \
    && mvn -q exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"

ENV PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1

RUN useradd --create-home --uid 10001 benchmark \
    && mkdir -p /home/benchmark/.m2 \
    && cp -a /root/.m2/. /home/benchmark/.m2/ \
    && chown -R benchmark:benchmark /app /ms-playwright /home/benchmark

ENV HOME=/home/benchmark
ENV MAVEN_CONFIG=/home/benchmark/.m2
USER benchmark

RUN mvn -q compile exec:java -Dexec.mainClass=com.screenshotscout.benchmarks.setup.Prewarm

CMD ["bash"]
