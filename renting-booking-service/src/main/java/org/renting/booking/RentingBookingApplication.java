package org.renting.booking;

import org.renting.common.config.CommonSecurityConfiguration;
import org.renting.common.notification.NotificationOutboxConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({CommonSecurityConfiguration.class, NotificationOutboxConfiguration.class})
public class RentingBookingApplication {
    public static void main(String[] args) { SpringApplication.run(RentingBookingApplication.class, args); }
}
