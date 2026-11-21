package org.renting.common.util;

import io.sentry.Sentry;

import java.util.Set;

/** Reports only selected HTTP client errors from calls between services. */
public final class DownstreamSentryReporter {
    private static final Set<Integer> REPORTED_STATUS_CODES = Set.of(400, 401, 403, 404, 429);

    private DownstreamSentryReporter() {
    }

    public static boolean reportIfRelevant(String dependency, int statusCode, Throwable source) {
        if (!REPORTED_STATUS_CODES.contains(statusCode)) {
            return false;
        }

        Sentry.withScope(scope -> {
            scope.setTag("error.source", "downstream-service");
            scope.setTag("dependency", dependency);
            scope.setTag("dependency.http_status", Integer.toString(statusCode));

            // Keep response bodies and headers out of Sentry; they may contain sensitive data.
            RuntimeException event = new RuntimeException(
                    "Downstream service " + dependency + " returned HTTP " + statusCode);
            event.setStackTrace(source.getStackTrace());
            Sentry.captureException(event);
        });
        return true;
    }
}
