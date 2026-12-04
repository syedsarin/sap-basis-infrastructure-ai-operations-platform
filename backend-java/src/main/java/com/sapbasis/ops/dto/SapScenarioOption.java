package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Scenario selector metadata entry returned in SAP simulator overview.
 */
public record SapScenarioOption(
        @JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("description") String description
) {
}
