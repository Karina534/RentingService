package org.renting.communication;

import org.renting.common.config.CommonSecurityConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(CommonSecurityConfiguration.class)
public class RentingCommunicationApplication {
    public static void main(String[] args) { SpringApplication.run(RentingCommunicationApplication.class, args); }
}
