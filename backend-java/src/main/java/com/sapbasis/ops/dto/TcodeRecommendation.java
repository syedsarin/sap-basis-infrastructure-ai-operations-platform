package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Recommended SAP transaction code with operational relevance.
 */
public record TcodeRecommendation(
        @JsonProperty("code") String code,
        @JsonProperty("description") String description,
        @JsonProperty("relevance") String relevance
) {
}
