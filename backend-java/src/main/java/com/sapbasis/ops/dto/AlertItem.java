package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Unified operational alert item returned by {@code GET /api/alerts}.
 */
public record AlertItem(
        @JsonProperty("id") String id,
        @JsonProperty("sourceType") String sourceType,
        @JsonProperty("severity") String severity,
        @JsonProperty("title") String title,
        @JsonProperty("message") String message,
        @JsonProperty("timestamp") String timestamp,
        @JsonProperty("errorCode") String errorCode
) {
}
