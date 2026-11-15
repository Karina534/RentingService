package org.renting.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import org.renting.notification.service.NonRetryableNotificationException;

@Configuration
public class KafkaNotificationConfiguration {
    @Bean
    NewTopic emailNotificationsTopic(@Value("${notifications.kafka.topic:email-notifications}") String topic) {
        return TopicBuilder.name(topic).partitions(1).replicas(1).build();
    }

    @Bean
    CommonErrorHandler notificationErrorHandler() {
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(new FixedBackOff(5_000L, Long.MAX_VALUE));
        errorHandler.addNotRetryableExceptions(NonRetryableNotificationException.class);
        return errorHandler;
    }
}
