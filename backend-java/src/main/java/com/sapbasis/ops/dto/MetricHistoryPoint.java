package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Time-series data point used by infrastructure charts.
 */
public record MetricHistoryPoint(
        @JsonProperty("label") String label,
        @JsonProperty("value") double value,
        @JsonProperty("timestamp") String timestamp
) {
}
