package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/**
 * SM37 background job list response ({@code SIMULATED_DATA}).
 */
public record BackgroundJobListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("scenario_id") String scenarioId,
        @JsonProperty("total_count") int totalCount,
        @JsonProperty("status_counts") Map<String, Integer> statusCounts,
        @JsonProperty("jobs") List<BackgroundJobItem> jobs
) {
}
