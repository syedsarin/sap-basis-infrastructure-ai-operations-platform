package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response payload returned by {@code GET /api/health}.
 */
public record HealthResponse(
        @JsonProperty("status") String status,
        @JsonProperty("app_name") String appName,
        @JsonProperty("version") String version,
        @JsonProperty("environment") String environment,
        @JsonProperty("backend_technology") String backendTechnology,
        @JsonProperty("java_version") String javaVersion,
        @JsonProperty("os") String os,
        @JsonProperty("database") String database,
        @JsonProperty("timestamp") String timestamp
) {
}
