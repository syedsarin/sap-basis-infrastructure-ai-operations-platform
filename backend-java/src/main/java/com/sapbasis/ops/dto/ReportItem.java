package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/**
 * Consolidated report summary and persisted record rows.
 */
public record ReportItem(
        @JsonProperty("id") String id,
        @JsonProperty("title") String title,
        @JsonProperty("category") String category,
        @JsonProperty("source") String source,
        @JsonProperty("provenance") String provenance,
        @JsonProperty("date") String date,
        @JsonProperty("record_count") int recordCount,
        @JsonProperty("summary") String summary,
        @JsonProperty("records") List<Map<String, Object>> records,
        @JsonProperty("status") String status
) {
}
