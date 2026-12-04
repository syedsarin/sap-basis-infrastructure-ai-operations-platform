package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * SM50 work process table response ({@code SIMULATED_DATA}).
 */
public record WorkProcessListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("scenario_id") String scenarioId,
        @JsonProperty("total_count") int totalCount,
        @JsonProperty("summary") List<WorkProcessSummaryItem> summary,
        @JsonProperty("work_processes") List<WorkProcessItem> workProcesses
) {
}
