package com.holos.loadtest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * F3 in {@code docs/production-launch-roadmap.md}: B4 proved the schema and connection pool hold
 * up under a realistic <b>burst</b> (500 concurrent signups, 20,000 seeded transcript rows under
 * concurrent read load) — but that was one short run against a freshly-started local Postgres, not
 * a <b>soak</b> test. A burst test answers "does it survive a spike"; a soak test answers a
 * different, real question a burst structurally cannot: "does something leak or degrade if this
 * keeps running for hours" — a connection that's checked out and never returned, a cache that
 * grows without bound, a heap baseline that climbs after every GC instead of returning to it.
 *
 * <p>Deliberately a standalone client hitting an already-running server's real HTTP endpoints, not
 * a JUnit test — a genuine multi-hour run does not belong in the normal {@code mvn test} loop this
 * repo's fast offline discipline depends on. Run it with:
 * <pre>{@code
 * mvn -o exec:java -Dexec.mainClass=com.holos.loadtest.SoakTestRunner -Dexec.classpathScope=test \
 *   -Dexec.args="" \
 *   -DSOAK_BASE_URL=http://localhost:8080 -DSOAK_DURATION=PT4H
 * }</pre>
 * (System properties work as well as the environment variables named below — {@link
 * SoakTestConfig#env} checks both, environment variable first.)
 *
 * <p><b>Load shape</b>: real {@code POST /api/v1/signup} calls create a small, growing pool of
 * genuine tenants (capped at {@code SOAK_MAX_TENANTS}, default 20 — a soak test should not create
 * an unbounded number of real rows over a multi-hour run), each one used afterward as a real,
 * distinct, authenticated caller of {@code GET /api/v1/tenants/{tenantId}/calls} — the same
 * tenant-scoped read path B4 already proved under burst load, now sustained instead. The write
 * side is deliberately much rarer than the read side ({@code SOAK_TENANT_CREATION_INTERVAL},
 * default every 2 minutes) — realistic traffic is read-heavy, and a soak test that kept signing up
 * new tenants at the same rate as reads would flood the database with rows that exist only to be
 * abandoned, not exercise sustained load the way real usage would.
 *
 * <p><b>What it watches</b>: every {@code SOAK_SAMPLE_INTERVAL} (default 1 minute), it samples
 * {@code /actuator/metrics/hikaricp.connections.active}, {@code .../hikaricp.connections.pending},
 * and {@code .../jvm.memory.used?tag=area:heap} and appends one row to a CSV
 * ({@code SOAK_OUTPUT_FILE}, default {@code soak-test-results.csv}) alongside the request/error
 * counts observed since the last sample — a human (or a spreadsheet) can plot heap and active
 * connections over the run's full duration afterward and see a genuine leak as a trend line that
 * never returns to baseline, something a single before/after number cannot show. Sampling needs a
 * real {@code ROLE_ADMIN}/{@code ROLE_OPERATOR} account for {@code /actuator/metrics/**} (see
 * {@code SecurityConfig}) — {@code SOAK_ADMIN_USERNAME}/{@code SOAK_ADMIN_PASSWORD}, one of the
 * accounts under {@code agent.security.users} for the target environment. Left blank, the run
 * still generates real load; it just prints one warning and skips the CSV's metrics columns rather
 * than failing outright, so the harness stays useful for pure load generation even without an
 * admin credential handy.
 *
 * <p><b>What it reports, and what it deliberately does not claim</b>: a final summary prints
 * request/error totals and the CSV's own path for real review, plus one heuristic signal — whether
 * the median heap-used or active-connection count in the run's last fifth is more than {@code
 * SOAK_LEAK_THRESHOLD_PERCENT} (default 50%) above its first fifth (after an initial warm-up
 * window is discarded). This is a coarse trigger to look at the CSV, not a certified leak
 * diagnosis — a real investigation still means opening the CSV and looking at the actual curve,
 * exactly as B3/B4's own real numbers in the roadmap doc were arrived at by looking at real
 * output, not a single computed verdict.
 */
public final class SoakTestRunner {

    private SoakTestRunner() {
    }

    public static void main(String[] args) throws Exception {
        SoakTestConfig config = SoakTestConfig.fromEnvironment();
        config.printBanner();

        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        ObjectMapper mapper = new ObjectMapper();
        SoakTestState state = new SoakTestState();
        CsvWriter csv = new CsvWriter(config.outputFile());

        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(3);

        scheduler.scheduleWithFixedDelay(
                () -> safely(() -> maybeCreateTenant(config, http, mapper, state)),
                0, config.tenantCreationInterval().toMillis(), TimeUnit.MILLISECONDS
        );

        long readIntervalMs = Math.max(50L, 1000L / Math.max(1, config.requestsPerSecond()));
        scheduler.scheduleWithFixedDelay(
                () -> safely(() -> performRead(config, http, state)),
                config.tenantCreationInterval().toMillis(), readIntervalMs, TimeUnit.MILLISECONDS
        );

        scheduler.scheduleWithFixedDelay(
                () -> safely(() -> sampleMetrics(config, http, mapper, state, csv)),
                0, config.sampleInterval().toMillis(), TimeUnit.MILLISECONDS
        );

        Runtime.getRuntime().addShutdownHook(new Thread(() -> finish(scheduler, csv, state, config)));

        Instant deadline = Instant.now().plus(config.duration());
        while (Instant.now().isBefore(deadline)) {
            Thread.sleep(Math.max(0, Math.min(5000, Duration.between(Instant.now(), deadline).toMillis())));
        }
        finish(scheduler, csv, state, config);
        System.exit(0);
    }

    private static void finish(ScheduledExecutorService scheduler, CsvWriter csv, SoakTestState state, SoakTestConfig config) {
        if (scheduler.isShutdown()) {
            return;
        }
        scheduler.shutdown();
        try {
            scheduler.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        csv.close();
        state.printFinalSummary(config);
    }

    private static void maybeCreateTenant(SoakTestConfig config, HttpClient http, ObjectMapper mapper, SoakTestState state) throws Exception {
        if (state.tenantCount() >= config.maxTenants()) {
            return;
        }
        String tenantId = ("soak-" + config.tenantPrefix() + "-" + Instant.now().getEpochSecond() + "-" + state.tenantCount())
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9-]", "-");
        String body = mapper.createObjectNode()
                .put("tenantId", tenantId)
                .put("displayName", "Soak Test " + tenantId)
                .put("industry", config.industry())
                .put("ownerEmail", "soak-test+" + tenantId + "@holos.co.in")
                .toString();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v1/signup"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        Instant start = Instant.now();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        Duration latency = Duration.between(start, Instant.now());
        if (response.statusCode() == 201) {
            String apiKey = mapper.readTree(response.body()).path("apiKey").asText(null);
            if (apiKey != null) {
                state.addTenant(tenantId, apiKey);
                state.recordRequest("signup", true, latency);
                return;
            }
        }
        state.recordRequest("signup", false, latency);
        System.out.printf(Locale.ROOT, "[soak] signup failed for %s: HTTP %d%n", tenantId, response.statusCode());
    }

    private static void performRead(SoakTestConfig config, HttpClient http, SoakTestState state) throws Exception {
        SoakTestState.Tenant tenant = state.pickTenantRoundRobin();
        if (tenant == null) {
            return; // no tenant created yet -- the write scheduler will produce one shortly
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v1/tenants/" + tenant.tenantId() + "/calls?size=10"))
                .timeout(Duration.ofSeconds(15))
                .header(config.serviceApiKeyHeader(), tenant.apiKey())
                .GET()
                .build();

        Instant start = Instant.now();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        Duration latency = Duration.between(start, Instant.now());
        boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
        state.recordRequest("read", ok, latency);
        if (!ok) {
            System.out.printf(Locale.ROOT, "[soak] read failed for %s: HTTP %d%n", tenant.tenantId(), response.statusCode());
        }
    }

    private static void sampleMetrics(SoakTestConfig config, HttpClient http, ObjectMapper mapper, SoakTestState state, CsvWriter csv) throws Exception {
        Double activeConnections = null;
        Double pendingConnections = null;
        Double heapUsedBytes = null;
        if (config.hasAdminCredentials()) {
            activeConnections = fetchMetric(http, mapper, config, "hikaricp.connections.active", null);
            pendingConnections = fetchMetric(http, mapper, config, "hikaricp.connections.pending", null);
            heapUsedBytes = fetchMetric(http, mapper, config, "jvm.memory.used", "area:heap");
        } else if (state.sampleCount() == 0) {
            System.out.println("[soak] no SOAK_ADMIN_USERNAME/PASSWORD configured -- generating load without metrics sampling.");
        }

        SoakTestState.Snapshot snapshot = state.takeSample(activeConnections, pendingConnections, heapUsedBytes);
        csv.writeRow(snapshot);
        System.out.printf(
                Locale.ROOT,
                "[soak] t+%ds requests=%d errors=%d activeConn=%s pendingConn=%s heapMB=%s tenants=%d%n",
                snapshot.elapsedSeconds(), snapshot.totalRequests(), snapshot.totalErrors(),
                format(snapshot.activeConnections()), format(snapshot.pendingConnections()),
                snapshot.heapUsedBytes() == null ? "n/a" : String.format(Locale.ROOT, "%.1f", snapshot.heapUsedBytes() / (1024 * 1024)),
                state.tenantCount()
        );
    }

    private static String format(Double value) {
        return value == null ? "n/a" : String.format(Locale.ROOT, "%.0f", value);
    }

    private static Double fetchMetric(HttpClient http, ObjectMapper mapper, SoakTestConfig config, String name, String tag) {
        try {
            String url = config.baseUrl() + "/actuator/metrics/" + name + (tag == null ? "" : "?tag=" + tag);
            String credentials = Base64.getEncoder().encodeToString(
                    (config.adminUsername() + ":" + config.adminPassword()).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Basic " + credentials)
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            JsonNode measurements = mapper.readTree(response.body()).path("measurements");
            return measurements.isArray() && !measurements.isEmpty() ? measurements.get(0).path("value").asDouble() : null;
        } catch (IOException | InterruptedException e) {
            return null;
        }
    }

    private static void safely(ThrowingRunnable runnable) {
        try {
            runnable.run();
        } catch (Exception e) {
            System.out.println("[soak] tick failed: " + e);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    /** Environment/system-property configuration -- see {@link SoakTestRunner}'s own javadoc for
     * what each one tunes and why the defaults are what they are. */
    static final class SoakTestConfig {
        private final String baseUrl;
        private final Duration duration;
        private final int requestsPerSecond;
        private final Duration tenantCreationInterval;
        private final int maxTenants;
        private final String tenantPrefix;
        private final String industry;
        private final Duration sampleInterval;
        private final String outputFile;
        private final String serviceApiKeyHeader;
        private final String adminUsername;
        private final String adminPassword;
        private final double leakThresholdPercent;

        private SoakTestConfig(
                String baseUrl, Duration duration, int requestsPerSecond, Duration tenantCreationInterval,
                int maxTenants, String tenantPrefix, String industry, Duration sampleInterval, String outputFile,
                String serviceApiKeyHeader, String adminUsername, String adminPassword, double leakThresholdPercent
        ) {
            this.baseUrl = baseUrl;
            this.duration = duration;
            this.requestsPerSecond = requestsPerSecond;
            this.tenantCreationInterval = tenantCreationInterval;
            this.maxTenants = maxTenants;
            this.tenantPrefix = tenantPrefix;
            this.industry = industry;
            this.sampleInterval = sampleInterval;
            this.outputFile = outputFile;
            this.serviceApiKeyHeader = serviceApiKeyHeader;
            this.adminUsername = adminUsername;
            this.adminPassword = adminPassword;
            this.leakThresholdPercent = leakThresholdPercent;
        }

        static SoakTestConfig fromEnvironment() {
            return new SoakTestConfig(
                    env("SOAK_BASE_URL", "http://localhost:8080"),
                    Duration.parse(env("SOAK_DURATION", "PT30M")),
                    Integer.parseInt(env("SOAK_REQUESTS_PER_SECOND", "2")),
                    Duration.parse(env("SOAK_TENANT_CREATION_INTERVAL", "PT2M")),
                    Integer.parseInt(env("SOAK_MAX_TENANTS", "20")),
                    env("SOAK_TENANT_PREFIX", "run"),
                    env("SOAK_INDUSTRY", "RETAIL"),
                    Duration.parse(env("SOAK_SAMPLE_INTERVAL", "PT1M")),
                    env("SOAK_OUTPUT_FILE", "soak-test-results.csv"),
                    env("SOAK_SERVICE_API_KEY_HEADER", "X-Service-Api-Key"),
                    env("SOAK_ADMIN_USERNAME", ""),
                    env("SOAK_ADMIN_PASSWORD", ""),
                    Double.parseDouble(env("SOAK_LEAK_THRESHOLD_PERCENT", "50"))
            );
        }

        /** Environment variable first (how this is meant to be run against a real staging host),
         * falling back to a same-named system property (convenient for {@code mvn exec:java
         * -Dexec.args=} / IDE run configs on a laptop). */
        private static String env(String name, String fallback) {
            String value = System.getenv(name);
            if (value == null || value.isBlank()) {
                value = System.getProperty(name);
            }
            return value == null || value.isBlank() ? fallback : value;
        }

        void printBanner() {
            System.out.println("=== Holos soak test (F3) ===");
            System.out.println("baseUrl=" + baseUrl + " duration=" + duration + " requestsPerSecond=" + requestsPerSecond);
            System.out.println("tenantCreationInterval=" + tenantCreationInterval + " maxTenants=" + maxTenants);
            System.out.println("sampleInterval=" + sampleInterval + " outputFile=" + outputFile);
            System.out.println("metrics sampling: " + (hasAdminCredentials() ? "enabled (" + adminUsername + ")" : "disabled -- set SOAK_ADMIN_USERNAME/SOAK_ADMIN_PASSWORD to enable"));
        }

        boolean hasAdminCredentials() {
            return !adminUsername.isBlank() && !adminPassword.isBlank();
        }

        String baseUrl() {
            return baseUrl;
        }

        Duration duration() {
            return duration;
        }

        int requestsPerSecond() {
            return requestsPerSecond;
        }

        Duration tenantCreationInterval() {
            return tenantCreationInterval;
        }

        int maxTenants() {
            return maxTenants;
        }

        String tenantPrefix() {
            return tenantPrefix;
        }

        String industry() {
            return industry;
        }

        Duration sampleInterval() {
            return sampleInterval;
        }

        String outputFile() {
            return outputFile;
        }

        String serviceApiKeyHeader() {
            return serviceApiKeyHeader;
        }

        String adminUsername() {
            return adminUsername;
        }

        String adminPassword() {
            return adminPassword;
        }

        double leakThresholdPercent() {
            return leakThresholdPercent;
        }
    }

    /** All mutable run state -- counters, the growing tenant pool, and the samples used for the
     * final heuristic. A plain synchronized/concurrent-collections class rather than an actor or
     * a framework: three scheduled ticks touch this concurrently and nothing here needs to be
     * more elaborate than that. */
    static final class SoakTestState {

        record Tenant(String tenantId, String apiKey) {
        }

        record Snapshot(
                long elapsedSeconds, long totalRequests, long totalErrors,
                Double activeConnections, Double pendingConnections, Double heapUsedBytes
        ) {
        }

        private final Instant startedAt = Instant.now();
        private final List<Tenant> tenants = new CopyOnWriteArrayList<>();
        private final AtomicLong tenantRoundRobin = new AtomicLong();
        private final AtomicLong totalRequests = new AtomicLong();
        private final AtomicLong totalErrors = new AtomicLong();
        private final List<Snapshot> samples = new CopyOnWriteArrayList<>();

        void addTenant(String tenantId, String apiKey) {
            tenants.add(new Tenant(tenantId, apiKey));
        }

        int tenantCount() {
            return tenants.size();
        }

        Tenant pickTenantRoundRobin() {
            if (tenants.isEmpty()) {
                return null;
            }
            long index = tenantRoundRobin.getAndIncrement();
            return tenants.get((int) (index % tenants.size()));
        }

        void recordRequest(String type, boolean success, Duration latency) {
            totalRequests.incrementAndGet();
            if (!success) {
                totalErrors.incrementAndGet();
            }
        }

        int sampleCount() {
            return samples.size();
        }

        Snapshot takeSample(Double activeConnections, Double pendingConnections, Double heapUsedBytes) {
            Snapshot snapshot = new Snapshot(
                    Duration.between(startedAt, Instant.now()).toSeconds(),
                    totalRequests.get(), totalErrors.get(),
                    activeConnections, pendingConnections, heapUsedBytes
            );
            samples.add(snapshot);
            return snapshot;
        }

        void printFinalSummary(SoakTestConfig config) {
            long requests = totalRequests.get();
            long errors = totalErrors.get();
            double errorRate = requests == 0 ? 0 : (100.0 * errors / requests);
            System.out.println();
            System.out.println("=== Soak test summary ===");
            System.out.printf(Locale.ROOT, "Duration: %ds%n", Duration.between(startedAt, Instant.now()).toSeconds());
            System.out.printf(Locale.ROOT, "Requests: %d (errors: %d, %.2f%%)%n", requests, errors, errorRate);
            System.out.println("Tenants created: " + tenants.size());
            System.out.println("Samples recorded: " + samples.size());
            System.out.println("Full time series written to: " + config.outputFile());

            reportTrend("active connections", Snapshot::activeConnections, config.leakThresholdPercent());
            reportTrend("heap used", Snapshot::heapUsedBytes, config.leakThresholdPercent());
            System.out.println("(This is a coarse heuristic, not a diagnosis -- open the CSV and look at the actual curve either way.)");
        }

        private void reportTrend(String label, java.util.function.Function<Snapshot, Double> extractor, double thresholdPercent) {
            List<Double> values = new ArrayList<>();
            for (Snapshot s : samples) {
                Double v = extractor.apply(s);
                if (v != null) {
                    values.add(v);
                }
            }
            if (values.size() < 10) {
                System.out.println(label + ": not enough samples for a trend read (need at least 10, have " + values.size() + ").");
                return;
            }
            int windowSize = Math.max(1, values.size() / 5);
            // Discard the very first window as warm-up (JIT, connection pool filling, first GC).
            List<Double> firstWindow = values.subList(windowSize, windowSize * 2);
            List<Double> lastWindow = values.subList(values.size() - windowSize, values.size());
            double firstMedian = median(firstWindow);
            double lastMedian = median(lastWindow);
            double changePercent = firstMedian == 0 ? 0 : (100.0 * (lastMedian - firstMedian) / firstMedian);
            String verdict = changePercent > thresholdPercent
                    ? "POSSIBLE LEAK SIGNAL -- review the CSV"
                    : "no leak signal";
            System.out.printf(
                    Locale.ROOT, "%s: first-window median=%.1f, last-window median=%.1f (%+.1f%%) -- %s%n",
                    label, firstMedian, lastMedian, changePercent, verdict
            );
        }

        private double median(List<Double> values) {
            List<Double> sorted = new ArrayList<>(values);
            sorted.sort(Double::compareTo);
            int mid = sorted.size() / 2;
            return sorted.size() % 2 == 0 ? (sorted.get(mid - 1) + sorted.get(mid)) / 2.0 : sorted.get(mid);
        }
    }

    /** Appends one CSV row per metrics sample. Opened once, flushed after every row so a run
     * killed mid-way (Ctrl+C, a crashed host) still leaves a usable partial file instead of losing
     * everything to an unflushed buffer. */
    static final class CsvWriter {
        private final PrintWriter writer;

        CsvWriter(String path) {
            try {
                boolean isNew = !Files.exists(Path.of(path));
                writer = new PrintWriter(Files.newBufferedWriter(
                        Path.of(path), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND
                ));
                if (isNew) {
                    writer.println("elapsed_seconds,total_requests,total_errors,active_connections,pending_connections,heap_used_bytes");
                    writer.flush();
                }
            } catch (IOException e) {
                throw new RuntimeException("Could not open soak test output file: " + path, e);
            }
        }

        void writeRow(SoakTestState.Snapshot snapshot) {
            writer.printf(
                    Locale.ROOT, "%d,%d,%d,%s,%s,%s%n",
                    snapshot.elapsedSeconds(), snapshot.totalRequests(), snapshot.totalErrors(),
                    csvValue(snapshot.activeConnections()), csvValue(snapshot.pendingConnections()), csvValue(snapshot.heapUsedBytes())
            );
            writer.flush();
        }

        private String csvValue(Double value) {
            return value == null ? "" : String.valueOf(value);
        }

        void close() {
            writer.close();
        }
    }
}
