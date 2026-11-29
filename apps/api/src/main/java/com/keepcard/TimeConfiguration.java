package com.keepcard;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the clock used by every module, so tests can replace it. */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

    /**
     * The system clock in UTC.
     *
     * @return the clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
