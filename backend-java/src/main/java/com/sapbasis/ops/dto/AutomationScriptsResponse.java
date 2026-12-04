package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Wrapper response for {@code GET /api/automation/scripts}.
 */
public record AutomationScriptsResponse(
        @JsonProperty("scripts") List<AutomationScriptItem> scripts
) {
}
