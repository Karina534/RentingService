package org.renting.listing.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/listings/_debug/sentry-error")
@ConditionalOnProperty(prefix = "app", name = "sentry-test-endpoint-enabled", havingValue = "true")
public class SentryTestController {

    @GetMapping
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public void generateServerError() {
        throw new IllegalStateException("Intentional Sentry integration test error");
    }
}
