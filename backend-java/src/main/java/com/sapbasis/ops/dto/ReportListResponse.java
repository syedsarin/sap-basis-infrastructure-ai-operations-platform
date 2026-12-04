package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Wrapper response for {@code GET /api/reports}.
 */
public record ReportListResponse(
        @JsonProperty("reports") List<ReportItem> reports
) {
}
