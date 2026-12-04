package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Single SM37 background job entry.
 */
public record BackgroundJobItem(
        @JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("user") String user,
        @JsonProperty("startCondition") String startCondition,
        @JsonProperty("scheduledStart") String scheduledStart,
        @JsonProperty("startTime") String startTime,
        @JsonProperty("endTime") String endTime,
        @JsonProperty("duration") String duration,
        @JsonProperty("status") String status,
        @JsonProperty("wp") String wp,
        @JsonProperty("errorSnippet") String errorSnippet
) {
}
