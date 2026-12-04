package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Aggregated SM50 work process type summary row.
 */
public record WorkProcessSummaryItem(
        @JsonProperty("type") String type,
        @JsonProperty("label") String label,
        @JsonProperty("active") int active,
        @JsonProperty("total") int total,
        @JsonProperty("note") String note
) {
}
