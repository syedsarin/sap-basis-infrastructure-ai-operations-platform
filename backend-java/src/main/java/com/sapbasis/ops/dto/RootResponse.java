package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Basic root endpoint payload pointing to health and actuator URLs.
 */
public record RootResponse(
        @JsonProperty("message") String message,
        @JsonProperty("backend_technology") String backendTechnology,
        @JsonProperty("health_url") String healthUrl,
        @JsonProperty("actuator_health_url") String actuatorHealthUrl
) {
}
