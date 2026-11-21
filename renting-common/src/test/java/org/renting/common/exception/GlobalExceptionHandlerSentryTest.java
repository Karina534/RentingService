package org.renting.common.exception;

import io.sentry.Sentry;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

class GlobalExceptionHandlerSentryTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void sendsUnhandledServerErrorToSentry() {
        Exception exception = new IllegalStateException("unexpected failure");

        try (MockedStatic<Sentry> sentry = mockStatic(Sentry.class)) {
            ResponseEntity<?> response = handler.handleGeneric(exception);

            assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
            sentry.verify(() -> Sentry.captureException(exception));
        }
    }

    @Test
    void doesNotSendExpectedApiErrorsToSentry() {
        ApiException exception = new ApiException("INVALID", "Expected client error", HttpStatus.BAD_REQUEST);

        try (MockedStatic<Sentry> sentry = mockStatic(Sentry.class)) {
            ResponseEntity<?> response = handler.handleApi(exception);

            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            sentry.verifyNoInteractions();
        }
    }

    @Test
    void doesNotSendAlreadyReportedDownstreamErrorsTwice() {
        ReportedDownstreamException exception = new ReportedDownstreamException(
                "user-service", 403, new IllegalStateException("downstream response"));

        try (MockedStatic<Sentry> sentry = mockStatic(Sentry.class)) {
            ResponseEntity<?> response = handler.handleGeneric(exception);

            assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
            sentry.verifyNoInteractions();
        }
    }

    @Test
    void doesNotSendDisconnectedClientErrorsToSentryOrTryToWriteAnErrorBody() {
        Exception exception = new AsyncRequestNotUsableException(
                "ServletOutputStream failed to write: java.io.IOException: Broken pipe");

        try (MockedStatic<Sentry> sentry = mockStatic(Sentry.class)) {
            ResponseEntity<?> response = handler.handleGeneric(exception);

            assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
            assertNull(response.getBody());
            sentry.verifyNoInteractions();
        }
    }
}
