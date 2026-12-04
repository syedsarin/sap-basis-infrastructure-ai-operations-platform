package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Probable root cause entry with confidence rating.
 */
public record RootCauseItem(
        @JsonProperty("cause") String cause,
        @JsonProperty("confidence") String confidence
) {
}
