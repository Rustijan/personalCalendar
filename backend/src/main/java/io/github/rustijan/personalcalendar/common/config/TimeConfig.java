package io.github.rustijan.personalcalendar.common.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Code asks this Clock for the current time instead of calling Instant.now().
 * Tests can then replace it with a fixed clock, which matters later for
 * "today", ages and freshness scores.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
