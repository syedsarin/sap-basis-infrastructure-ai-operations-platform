package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Live Windows RAM utilization and persisted SQLite history payload.
 */
public record MemoryMetricsResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("range") String range,
        @JsonProperty("total_gb") double totalGb,
        @JsonProperty("used_gb") double usedGb,
        @JsonProperty("available_gb") double availableGb,
        @JsonProperty("percent") double percent,
        @JsonProperty("history") List<MetricHistoryPoint> history
) {
}
