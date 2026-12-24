package com.epam.elms.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {
    @Bean
    Clock clock(ElmsProperties properties) {
        return Clock.system(ZoneId.of(properties.zone()));
    }
}
