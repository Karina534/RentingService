package org.renting.user.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.renting.common.exception.ApiException;
import org.renting.common.util.DownstreamSentryReporter;
import org.renting.user.dto.user.UserMeResponse;
import org.renting.user.dto.user.UserProfileResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserProfileService {
    private final UserService userService;
    private final RestClient restClient;

    @Value("${services.listing-base-url:http://localhost:8082}")
    private String listingBaseUrl;
    @Value("${services.booking-base-url:http://localhost:8083}")
    private String bookingBaseUrl;
    @Value("${services.communication-base-url:http://localhost:8084}")
    private String communicationBaseUrl;

    public UserProfileResponse getCurrentProfile(Long userId) {
        UserMeResponse user = userService.getMe(userId);
        HttpHeaders headers = currentAuthorizationHeaders();

        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .phone(user.getPhone())
                .verified(user.isVerified())
                .createdAt(user.getCreatedAt())
                .ownedListings(getList(listingBaseUrl + "/api/v1/internal/users/" + userId + "/listings", headers, "listing-service"))
                .guestBookingHistory(getList(bookingBaseUrl + "/api/v1/internal/users/" + userId + "/bookings/guest", headers, "booking-service"))
                .ownerBookingHistory(getList(bookingBaseUrl + "/api/v1/internal/users/" + userId + "/bookings/owner", headers, "booking-service"))
                .guestRentHistory(getList(communicationBaseUrl + "/api/v1/internal/users/" + userId + "/rents/guest", headers, "communication-service"))
                .ownerRentHistory(getList(communicationBaseUrl + "/api/v1/internal/users/" + userId + "/rents/owner", headers, "communication-service"))
                .build();
    }

    private List<?> getList(String url, HttpHeaders headers, String serviceName) {
        try {
            List<?> response = restClient.get().uri(url)
                    .headers(outboundHeaders -> outboundHeaders.addAll(headers))
                    .retrieve().body(List.class);
            return response == null ? List.of() : response;
        } catch (RestClientException exception) {
            if (exception instanceof RestClientResponseException responseException) {
                DownstreamSentryReporter.reportIfRelevant(serviceName,
                        responseException.getStatusCode().value(), responseException);
            }
            throw new ApiException("PROFILE_DEPENDENCY_FAILURE",
                    "Could not load profile data from " + serviceName, HttpStatus.BAD_GATEWAY);
        }
    }

    private HttpHeaders currentAuthorizationHeaders() {
        HttpHeaders headers = new HttpHeaders();
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization != null) {
                headers.set(HttpHeaders.AUTHORIZATION, authorization);
            }
        }
        return headers;
    }
}
