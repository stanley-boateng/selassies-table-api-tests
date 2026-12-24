package com.selassies.table.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the clock that every time-dependent rule reads, set to the restaurant's zone. */
@Configuration
public class ClockConfig {

    /** The restaurant's own time, so "now" means now in the restaurant, wherever it runs. */
    @Bean
    public Clock restaurantClock(@Value("${restaurant.time-zone}") ZoneId timeZone) {
        return Clock.system(timeZone);
    }
}
