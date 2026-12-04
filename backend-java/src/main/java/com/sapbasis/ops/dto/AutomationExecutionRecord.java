package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * Execution record for an allowlisted automation script.
 */
public record AutomationExecutionRecord(
        @JsonProperty("id") String id,
        @JsonProperty("script_id") String scriptId,
        @JsonProperty("script_name") String scriptName,
        @JsonProperty("source_type") String sourceType,
        @JsonProperty("provenance") String provenance,
        @JsonProperty("status") String status,
        @JsonProperty("duration_seconds") double durationSeconds,
        @JsonProperty("summary") String summary,
        @JsonProperty("output") String output,
        @JsonProperty("result_data") Map<String, Object> resultData,
        @JsonProperty("error_message") String errorMessage,
        @JsonProperty("executed_at") String executedAt
) {
}
