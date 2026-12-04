package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * SM59 RFC connection list response ({@code SIMULATED_DATA}).
 */
public record RfcConnectionListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("scenario_id") String scenarioId,
        @JsonProperty("total_count") int totalCount,
        @JsonProperty("connections") List<RfcConnectionItem> connections
) {
}
