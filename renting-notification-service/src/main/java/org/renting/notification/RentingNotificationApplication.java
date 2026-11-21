package org.renting.notification;

import org.renting.common.config.CommonSecurityConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@Import(CommonSecurityConfiguration.class)
@EnableKafka
public class RentingNotificationApplication {
    public static void main(String[] args) {
        SpringApplication.run(RentingNotificationApplication.class, args);
    }
}
