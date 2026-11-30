package com.keepcard;

import java.time.Clock;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the clock used by every module, so tests can replace it. */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

    /** PostgreSQL {@code timestamptz} precision; a finer clock would return times that change once stored. */
    private static final Duration DATABASE_PRECISION = Duration.ofNanos(1_000);

    /**
     * The system clock in UTC, ticking in microseconds like the database.
     *
     * @return the clock
     */
    @Bean
    public Clock clock() {
        return Clock.tick(Clock.systemUTC(), DATABASE_PRECISION);
    }
}
