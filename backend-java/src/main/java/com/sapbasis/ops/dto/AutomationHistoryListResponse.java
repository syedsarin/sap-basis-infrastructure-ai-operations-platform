package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Wrapper response for {@code GET /api/automation/history}.
 */
public record AutomationHistoryListResponse(
        @JsonProperty("history") List<AutomationExecutionRecord> history
) {
}
