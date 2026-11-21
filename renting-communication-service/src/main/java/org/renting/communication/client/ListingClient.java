package org.renting.communication.client;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.renting.common.exception.NotFoundException;
import org.renting.common.exception.ReportedDownstreamException;
import org.renting.common.util.DownstreamSentryReporter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@RequiredArgsConstructor
public class ListingClient {
    private final RestClient restClient;
    @Value("${services.listing-base-url:http://localhost:8082}")
    private String listingBaseUrl;

    public ListingSnapshot getSnapshot(Long listingId) {
        try {
            return restClient.get().uri(listingBaseUrl + "/api/v1/internal/listings/{id}/snapshot", listingId)
                    .headers(this::copyAuthorization).retrieve().body(ListingSnapshot.class);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) throw new NotFoundException("Listing not found");
            if (DownstreamSentryReporter.reportIfRelevant("listing-service", e.getStatusCode().value(), e)) {
                throw new ReportedDownstreamException("listing-service", e.getStatusCode().value(), e);
            }
            throw e;
        }
    }

    private void copyAuthorization(HttpHeaders headers) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization != null) headers.set(HttpHeaders.AUTHORIZATION, authorization);
        }
    }
}
