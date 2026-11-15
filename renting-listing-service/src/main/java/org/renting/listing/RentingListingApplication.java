package org.renting.listing;

import org.renting.common.config.CommonSecurityConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(CommonSecurityConfiguration.class)
public class RentingListingApplication {
    public static void main(String[] args) { SpringApplication.run(RentingListingApplication.class, args); }
}
