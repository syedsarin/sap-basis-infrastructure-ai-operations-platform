package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Sample SAP Basis knowledge-base signature item.
 */
public record AiCaseSummary(
        @JsonProperty("key") String key,
        @JsonProperty("title") String title
) {
}
