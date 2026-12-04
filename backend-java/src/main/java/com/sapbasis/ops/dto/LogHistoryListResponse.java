package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Wrapper response for {@code GET /api/logs/history}.
 */
public record LogHistoryListResponse(
        @JsonProperty("history") List<LogHistoryItem> history
) {
}
