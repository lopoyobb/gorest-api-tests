package com.kchatchawan.gorest.report;

import java.time.LocalDateTime;
import java.util.List;

import com.kchatchawan.gorest.report.TestReportExtension.Result;
import com.kchatchawan.gorest.report.TestReportExtension.Status;

/**
 * Turns the collected test results into one self-contained HTML page (no external files),
 * so the report can be opened by double-clicking it or attached to an email.
 */
final class ReportHtml {

    private ReportHtml() {
    }

    static String render(List<Result> results, LocalDateTime startedAt, String baseUri) {
        long passed = results.stream().filter(r -> r.status() == Status.PASSED).count();
        long failed = results.stream().filter(r -> r.status() == Status.FAILED).count();
        long skipped = results.stream().filter(r -> r.status() == Status.SKIPPED).count();
        long totalMillis = results.stream().mapToLong(Result::millis).sum();
        int passRate = results.isEmpty() ? 0 : (int) Math.round(passed * 100.0 / results.size());
        boolean allPassed = failed == 0 && !results.isEmpty();

        StringBuilder rows = new StringBuilder();
        int number = 1;
        for (Result r : results) {
            rows.append(row(number++, r));
        }

        return TEMPLATE
                .replace("{{verdict}}", results.isEmpty() ? "No tests ran" : allPassed ? "All tests passed" : failed + " test(s) failed")
                .replace("{{verdictClass}}", allPassed ? "ok" : "bad")
                .replace("{{started}}", TestReportExtension.Report.timestamp(startedAt))
                .replace("{{baseUri}}", escape(baseUri))
                .replace("{{total}}", String.valueOf(results.size()))
                .replace("{{passed}}", String.valueOf(passed))
                .replace("{{failed}}", String.valueOf(failed))
                .replace("{{skipped}}", String.valueOf(skipped))
                .replace("{{seconds}}", String.format("%.1f s", totalMillis / 1000.0))
                .replace("{{passRate}}", String.valueOf(passRate))
                .replace("{{rows}}", rows.toString());
    }

    private static String row(int number, Result r) {
        String status = switch (r.status()) {
            case PASSED -> "<span class=\"badge ok\">✓ Passed</span>";
            case FAILED -> "<span class=\"badge bad\">✕ Failed</span>";
            case SKIPPED -> "<span class=\"badge skip\">– Skipped</span>";
        };
        StringBuilder html = new StringBuilder()
                .append("<tr class=\"").append(r.status().name().toLowerCase()).append("\">")
                .append("<td class=\"num\">").append(number).append("</td>")
                .append("<td><div class=\"name\">").append(escape(r.name())).append("</div>")
                .append("<div class=\"cls\">").append(escape(r.testClass())).append("</div>");

        if (r.message() != null) {
            html.append("<details").append(r.status() == Status.FAILED ? " open" : "").append(">")
                    .append("<summary>Why it failed</summary>")
                    .append("<pre class=\"msg\">").append(escape(r.message())).append("</pre>");
            if (!r.calls().isEmpty()) {
                html.append("<div class=\"label\">HTTP calls made by this test</div>");
                for (String call : r.calls()) {
                    html.append("<pre class=\"call\">").append(escape(call)).append("</pre>");
                }
            }
            html.append("</details>");
        }

        return html.append("</td>")
                .append("<td>").append(status).append("</td>")
                .append("<td class=\"time\">").append(r.millis()).append(" ms</td>")
                .append("</tr>\n")
                .toString();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static final String TEMPLATE = """
            <!doctype html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>GoRest Test Report</title>
            <style>
              :root { --bg:#f6f7f9; --card:#fff; --text:#1d2330; --muted:#6b7280; --line:#e5e7eb;
                      --ok:#15803d; --ok-bg:#dcfce7; --bad:#b91c1c; --bad-bg:#fee2e2; --skip:#92400e; --skip-bg:#fef3c7;
                      --code:#f3f4f6; }
              @media (prefers-color-scheme: dark) {
                :root { --bg:#111318; --card:#1a1d24; --text:#e5e7eb; --muted:#9ca3af; --line:#2a2e37;
                        --ok:#4ade80; --ok-bg:#12301d; --bad:#f87171; --bad-bg:#3a1515; --skip:#fbbf24; --skip-bg:#36290d;
                        --code:#22262f; }
              }
              * { box-sizing:border-box; }
              body { margin:0; padding:24px 16px; background:var(--bg); color:var(--text);
                     font:15px/1.5 system-ui,-apple-system,"Segoe UI",sans-serif; }
              main { max-width:960px; margin:0 auto; }
              h1 { margin:0 0 4px; font-size:22px; }
              .meta { color:var(--muted); font-size:13px; margin-bottom:20px; word-break:break-all; }
              .verdict { padding:14px 18px; border-radius:10px; font-weight:600; font-size:17px; margin-bottom:16px; }
              .verdict.ok { background:var(--ok-bg); color:var(--ok); }
              .verdict.bad { background:var(--bad-bg); color:var(--bad); }
              .stats { display:grid; grid-template-columns:repeat(auto-fit,minmax(120px,1fr)); gap:10px; margin-bottom:12px; }
              .stat { background:var(--card); border:1px solid var(--line); border-radius:10px; padding:12px 14px; }
              .stat b { display:block; font-size:24px; }
              .stat span { color:var(--muted); font-size:13px; }
              .stat.ok b { color:var(--ok); } .stat.bad b { color:var(--bad); } .stat.skip b { color:var(--skip); }
              .bar { height:8px; border-radius:4px; background:var(--bad-bg); overflow:hidden; margin-bottom:20px; }
              .bar div { height:100%; background:var(--ok); }
              .table-wrap { overflow-x:auto; background:var(--card); border:1px solid var(--line); border-radius:10px; }
              table { width:100%; border-collapse:collapse; }
              th, td { text-align:left; padding:10px 12px; border-bottom:1px solid var(--line); vertical-align:top; }
              th { font-size:12px; text-transform:uppercase; letter-spacing:.04em; color:var(--muted); }
              tr:last-child td { border-bottom:none; }
              tr.failed { background:color-mix(in srgb, var(--bad-bg) 45%, transparent); }
              .num, .time { color:var(--muted); white-space:nowrap; }
              .name { font-weight:500; }
              .cls { color:var(--muted); font-size:12px; }
              .badge { display:inline-block; padding:2px 10px; border-radius:999px; font-size:13px; font-weight:600; white-space:nowrap; }
              .badge.ok { background:var(--ok-bg); color:var(--ok); }
              .badge.bad { background:var(--bad-bg); color:var(--bad); }
              .badge.skip { background:var(--skip-bg); color:var(--skip); }
              details { margin-top:8px; }
              summary { cursor:pointer; color:var(--bad); font-size:13px; font-weight:600; }
              .label { margin:10px 0 4px; font-size:12px; color:var(--muted); }
              pre { background:var(--code); border-radius:6px; padding:10px; margin:6px 0 0; font-size:12.5px;
                    white-space:pre-wrap; word-break:break-word; }
              .msg { border-left:3px solid var(--bad); }
              footer { color:var(--muted); font-size:12px; margin-top:16px; }
            </style>
            </head>
            <body>
            <main>
              <h1>GoRest API Test Report</h1>
              <div class="meta">Run started {{started}} · API {{baseUri}}</div>
              <div class="verdict {{verdictClass}}">{{verdict}}</div>
              <div class="stats">
                <div class="stat"><b>{{total}}</b><span>Total tests</span></div>
                <div class="stat ok"><b>{{passed}}</b><span>Passed</span></div>
                <div class="stat bad"><b>{{failed}}</b><span>Failed</span></div>
                <div class="stat skip"><b>{{skipped}}</b><span>Skipped</span></div>
                <div class="stat"><b>{{seconds}}</b><span>Total time</span></div>
              </div>
              <div class="bar" title="{{passRate}}% passed"><div style="width:{{passRate}}%"></div></div>
              <div class="table-wrap">
              <table>
                <thead><tr><th>#</th><th>Test</th><th>Result</th><th>Time</th></tr></thead>
                <tbody>
            {{rows}}    </tbody>
              </table>
              </div>
              <footer>Generated by TestReportExtension after mvn test. Request headers (including the token) are never recorded.</footer>
            </main>
            </body>
            </html>
            """;
}
