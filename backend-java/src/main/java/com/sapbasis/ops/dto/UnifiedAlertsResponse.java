package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Unified alerts list response wrapper.
 */
public record UnifiedAlertsResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("alerts") List<AlertItem> alerts
) {
}
