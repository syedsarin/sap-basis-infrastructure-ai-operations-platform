package com.sapbasis.ops.service;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.dto.HealthResponse;
import com.sapbasis.ops.dto.RootResponse;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Provides backend health, runtime metadata, and read-only SQLite connectivity checks.
 */
@Service
public class HealthService {

    private final AppProperties appProperties;
    private final JdbcTemplate jdbcTemplate;

    public HealthService(AppProperties appProperties, JdbcTemplate jdbcTemplate) {
        this.appProperties = appProperties;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Build the standardized health check response verifying SQLite connectivity with {@code SELECT 1}.
     */
    public HealthResponse getHealth() {
        String dbStatus = checkDatabaseConnectivity();
        return new HealthResponse(
                "ok",
                appProperties.getName(),
                appProperties.getVersion(),
                appProperties.getEnvironment(),
                appProperties.getBackendTechnology(),
                System.getProperty("java.version"),
                System.getProperty("os.name"),
                dbStatus,
                Instant.now().toString()
        );
    }

    /**
     * Build the basic root metadata response.
     */
    public RootResponse getRootInfo() {
        return new RootResponse(
                appProperties.getName(),
                appProperties.getBackendTechnology(),
                "/api/health",
                "/actuator/health"
        );
    }

    private String checkDatabaseConnectivity() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return (result != null && result == 1) ? "connected" : "error";
        } catch (Exception ex) {
            return "error";
        }
    }
}
