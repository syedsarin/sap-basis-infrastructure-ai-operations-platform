package com.sapbasis.ops.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import oshi.SystemInfo;

/**
 * Registers the OSHI {@link SystemInfo} entry point for real Windows infrastructure telemetry.
 */
@Configuration
public class OshiConfig {

    @Bean
    public SystemInfo oshiSystemInfo() {
        return new SystemInfo();
    }
}
