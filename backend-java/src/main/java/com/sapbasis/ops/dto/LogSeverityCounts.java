package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Aggregated counts per severity level in a parsed log.
 */
public record LogSeverityCounts(
        @JsonProperty("INFO") int info,
        @JsonProperty("WARNING") int warning,
        @JsonProperty("ERROR") int error,
        @JsonProperty("CRITICAL") int critical
) {
}
