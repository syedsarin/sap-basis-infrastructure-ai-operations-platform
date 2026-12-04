package com.sapbasis.ops;

import com.sapbasis.ops.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Spring Boot entry point for the SAP Basis Infrastructure &amp; AI Operations Platform backend.
 */
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class SapBasisOpsApplication {

    public static void main(String[] args) {
        SpringApplication.run(SapBasisOpsApplication.class, args);
    }
}
