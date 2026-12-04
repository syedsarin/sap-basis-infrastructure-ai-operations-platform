package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Live Windows CPU utilization and persisted SQLite history payload.
 */
public record CpuMetricsResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("range") String range,
        @JsonProperty("current_percent") double currentPercent,
        @JsonProperty("per_core_percent") List<Double> perCorePercent,
        @JsonProperty("cores_physical") int coresPhysical,
        @JsonProperty("cores_logical") int coresLogical,
        @JsonProperty("history") List<MetricHistoryPoint> history
) {
}
