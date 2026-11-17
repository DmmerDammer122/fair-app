package com.fairapp.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

	/** All fair times are local India time. Injected (rather than calling now() directly) so tests can control it. */
	public static final ZoneId FAIR_ZONE = ZoneId.of("Asia/Kolkata");

	@Bean
	public Clock clock() {
		return Clock.system(FAIR_ZONE);
	}
}
