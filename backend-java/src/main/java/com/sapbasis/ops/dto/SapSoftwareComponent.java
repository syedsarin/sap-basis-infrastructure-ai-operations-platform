package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Simulated SPAM/SAINT software component entry.
 */
public record SapSoftwareComponent(
        @JsonProperty("component") String component,
        @JsonProperty("release") String release,
        @JsonProperty("spLevel") String spLevel,
        @JsonProperty("supportPackage") String supportPackage,
        @JsonProperty("description") String description
) {
}
