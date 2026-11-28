package com.kchatchawan.gorest.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import com.kchatchawan.gorest.constants.Endpoints;

import io.restassured.RestAssured;

/**
 * JUnit extension that writes an easy-to-read HTML report after every run to
 * {@code result/result_<date>_<time>.html}, so older reports are kept: one row per test with its result and duration, and for failed tests
 * the error message plus every HTTP call the test made.
 * Enable it on a test class with {@code @ExtendWith(TestReportExtension.class)}.
 */
public class TestReportExtension
        implements BeforeAllCallback, BeforeTestExecutionCallback, AfterTestExecutionCallback, TestWatcher {

    // Outside target/ so that mvn clean does not delete old reports.
    static final Path REPORT_DIR = Path.of("result");

    private static final HttpCallRecorder RECORDER = new HttpCallRecorder();
    // Keyed by test id. Kept here because JUnit closes the method's own store before TestWatcher runs.
    private static final Map<String, Long> START_TIMES = new ConcurrentHashMap<>();
    private static final Map<String, Long> DURATIONS = new ConcurrentHashMap<>();

    @Override
    public void beforeAll(ExtensionContext context) {
        // Registered once per JVM; the root store writes the file when the whole run ends.
        if (!RestAssured.filters().contains(RECORDER)) {
            RestAssured.filters(RECORDER);
        }
        report(context);
    }

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        RECORDER.clear();
        START_TIMES.put(context.getUniqueId(), System.nanoTime());
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        Long start = START_TIMES.remove(context.getUniqueId());
        if (start != null) {
            DURATIONS.put(context.getUniqueId(), (System.nanoTime() - start) / 1_000_000);
        }
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        add(context, Status.PASSED, null);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        add(context, Status.FAILED, cause);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        add(context, Status.SKIPPED, cause);
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        report(context).add(new Result(context.getRequiredTestClass().getSimpleName(), describe(context),
                Status.SKIPPED, 0, reason.orElse("Disabled"), List.of()));
    }

    private void add(ExtensionContext context, Status status, Throwable cause) {
        Long duration = DURATIONS.remove(context.getUniqueId());
        String message = cause == null ? null : cause.getClass().getSimpleName() + ": " + cause.getMessage();
        List<String> calls = status == Status.PASSED ? List.of() : RECORDER.calls();
        report(context).add(new Result(context.getRequiredTestClass().getSimpleName(), describe(context),
                status, duration == null ? 0 : duration, message, calls));
    }

    // Uses @DisplayName if present, otherwise turns "shouldRejectDuplicateEmail" into "Should reject duplicate email".
    private static String describe(ExtensionContext context) {
        String name = context.getDisplayName();
        if (!name.endsWith(")")) {
            return name;
        }
        String method = context.getRequiredTestMethod().getName();
        String words = method.replaceAll("([a-z])([A-Z0-9])", "$1 $2").replaceAll("([0-9])([A-Za-z])", "$1 $2").toLowerCase();
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static Report report(ExtensionContext context) {
        return context.getRoot().getStore(ExtensionContext.Namespace.GLOBAL)
                .getOrComputeIfAbsent(Report.class, key -> new Report(), Report.class);
    }

    enum Status { PASSED, FAILED, SKIPPED }

    record Result(String testClass, String name, Status status, long millis, String message, List<String> calls) {
    }

    /** Collects results during the run and writes the HTML file when JUnit closes the root store. */
    static final class Report implements ExtensionContext.Store.CloseableResource {

        private final List<Result> results = new ArrayList<>();
        private final LocalDateTime startedAt = LocalDateTime.now();

        synchronized void add(Result result) {
            results.add(result);
        }

        @Override
        public synchronized void close() {
            Path file = REPORT_DIR.resolve(
                    "result_" + startedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".html");
            try {
                Files.createDirectories(REPORT_DIR);
                Files.writeString(file, ReportHtml.render(results, startedAt, Endpoints.BASE_URI),
                        StandardCharsets.UTF_8);
                System.out.println("Test report: " + file.toAbsolutePath());
            } catch (IOException e) {
                throw new UncheckedIOException("Could not write " + file, e);
            }
        }

        static String timestamp(LocalDateTime time) {
            return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
    }
}
