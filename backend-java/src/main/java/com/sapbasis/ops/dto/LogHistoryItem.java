package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Summary entry for persisted log analysis history.
 */
public record LogHistoryItem(
        @JsonProperty("id") String id,
        @JsonProperty("filename") String filename,
        @JsonProperty("sourceOrigin") String sourceOrigin,
        @JsonProperty("log_category") String logCategory,
        @JsonProperty("provenance") String provenance,
        @JsonProperty("ai_source") String aiSource,
        @JsonProperty("total_lines") int totalLines,
        @JsonProperty("critical") int critical,
        @JsonProperty("error") int error,
        @JsonProperty("warning") int warning,
        @JsonProperty("info") int info,
        @JsonProperty("summary") String summary,
        @JsonProperty("analyzedAt") String analyzedAt
) {
}
