package com.kchatchawan.gorest.report;

import java.util.ArrayList;
import java.util.List;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/**
 * REST Assured filter that remembers every HTTP call made during the current test,
 * so the report can show what was sent and what came back when a test fails.
 * Headers are not recorded, so the token never ends up in the report.
 */
public class HttpCallRecorder implements Filter {

    private static final int MAX_BODY_LENGTH = 2000;

    private final List<String> calls = new ArrayList<>();

    @Override
    public Response filter(FilterableRequestSpecification request,
                           FilterableResponseSpecification response,
                           FilterContext context) {
        Response result = context.next(request, response);

        StringBuilder call = new StringBuilder()
                .append(request.getMethod()).append(' ').append(request.getURI());
        Object requestBody = request.getBody();
        if (requestBody != null) {
            call.append("\nRequest body: ").append(shorten(requestBody.toString()));
        }
        call.append("\n→ ").append(result.getStatusLine());
        String responseBody = result.asString();
        if (!responseBody.isBlank()) {
            call.append("\nResponse body: ").append(shorten(responseBody));
        }

        synchronized (calls) {
            calls.add(call.toString());
        }
        return result;
    }

    /** Forgets the calls of the previous test. */
    public void clear() {
        synchronized (calls) {
            calls.clear();
        }
    }

    /** Returns the calls recorded since the last {@link #clear()}. */
    public List<String> calls() {
        synchronized (calls) {
            return new ArrayList<>(calls);
        }
    }

    private static String shorten(String text) {
        return text.length() <= MAX_BODY_LENGTH ? text : text.substring(0, MAX_BODY_LENGTH) + " …";
    }
}
