package org.renting.common.notification;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableScheduling
public class NotificationOutboxConfiguration {
    @Bean
    NotificationOutboxService notificationOutboxService(JdbcTemplate jdbcTemplate, JsonMapper jsonMapper) {
        return new NotificationOutboxService(jdbcTemplate, jsonMapper);
    }

    @Bean
    NotificationOutboxRelay notificationOutboxRelay(JdbcTemplate jdbcTemplate,
                                                     KafkaTemplate<String, String> kafkaTemplate) {
        return new NotificationOutboxRelay(jdbcTemplate, kafkaTemplate);
    }
}
