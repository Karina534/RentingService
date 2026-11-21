package org.renting.notification.client;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import org.renting.notification.service.NonRetryableNotificationException;
import org.renting.common.util.DownstreamSentryReporter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class UserNotificationAddressClient {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final JsonMapper jsonMapper;
    private final String userServiceBaseUrl;
    private final String internalServiceToken;

    public UserNotificationAddressClient(
            JsonMapper jsonMapper,
            @Value("${services.user-base-url}") String userServiceBaseUrl,
            @Value("${app.internal-service-token}") String internalServiceToken) {
        this.jsonMapper = jsonMapper;
        this.userServiceBaseUrl = userServiceBaseUrl;
        this.internalServiceToken = internalServiceToken;
    }

    public String getEmail(Long userId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(userServiceBaseUrl + "/api/v1/internal/users/" + userId + "/notification-address"))
                    .timeout(Duration.ofSeconds(5))
                    .header("X-Internal-Service-Token", internalServiceToken)
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                DownstreamSentryReporter.reportIfRelevant("user-service", response.statusCode(),
                        new IllegalStateException("user-service returned HTTP " + response.statusCode()));
                if (response.statusCode() == 404) {
                    throw new NonRetryableNotificationException(
                            "User-service rejected notification address lookup with HTTP " + response.statusCode());
                }
                throw new IllegalStateException("User-service returned HTTP " + response.statusCode());
            }
            NotificationAddress address = jsonMapper.readValue(response.body(), NotificationAddress.class);
            if (address.email() == null || address.email().isBlank()) {
                throw new NonRetryableNotificationException("User-service returned an empty email address");
            }
            return address.email();
        } catch (JacksonException exception) {
            throw new NonRetryableNotificationException("Could not parse notification address from user-service");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read notification address from user-service", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading notification address", exception);
        }
    }

    private record NotificationAddress(Long userId, String email) { }
}
