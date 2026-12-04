package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Simulated SAP operational alert item.
 */
public record SapAlertItem(
        @JsonProperty("id") String id,
        @JsonProperty("source") String source,
        @JsonProperty("sourceType") String sourceType,
        @JsonProperty("category") String category,
        @JsonProperty("severity") String severity,
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("message") String message,
        @JsonProperty("timestamp") String timestamp,
        @JsonProperty("is_resolved") boolean isResolved,
        @JsonProperty("errorCode") String errorCode
) {
}
