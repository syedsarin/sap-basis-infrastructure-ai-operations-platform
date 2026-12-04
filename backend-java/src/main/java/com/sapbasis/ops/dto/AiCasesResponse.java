package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * List of rule-based AI sample cases.
 */
public record AiCasesResponse(
        @JsonProperty("cases") List<AiCaseSummary> cases
) {
}
