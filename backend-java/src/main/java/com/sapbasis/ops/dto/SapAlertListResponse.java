package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * List of simulated SAP operational alerts ({@code SIMULATED_DATA}).
 */
public record SapAlertListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("scenario_id") String scenarioId,
        @JsonProperty("alerts") List<SapAlertItem> alerts
) {
}
