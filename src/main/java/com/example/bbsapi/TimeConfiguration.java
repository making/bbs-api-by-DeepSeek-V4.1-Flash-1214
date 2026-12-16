package com.example.bbsapi;

import java.time.InstantSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the time source used by the application.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

	/**
	 * Returns the system time source.
	 * @return system {@link InstantSource}
	 */
	@Bean
	public InstantSource instantSource() {
		return InstantSource.system();
	}

}
