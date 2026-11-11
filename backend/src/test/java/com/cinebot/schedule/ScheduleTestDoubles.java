package com.cinebot.schedule;

import com.cinebot.pricing.application.PricingService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Primary stand-ins for the ports this task does not own. */
@TestConfiguration
public class ScheduleTestDoubles {

    @Bean
    @Primary
    FakeCatalog catalogQueryService() {
        return new FakeCatalog();
    }

    @Bean
    @Primary
    FakeRooms roomLayoutService() {
        return new FakeRooms();
    }

    @Bean
    @Primary
    PricingService pricingService() {
        return new FakePricing();
    }

    @Bean
    @Primary
    FakeSeatInventory seatInventory() {
        return new FakeSeatInventory();
    }
}
