package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Simulated SAP application or central services instance summary.
 */
public record SapInstanceInfo(
        @JsonProperty("instance_id") String instanceId,
        @JsonProperty("role") String role,
        @JsonProperty("host") String host,
        @JsonProperty("status") String status
) {
}
