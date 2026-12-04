package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request payload for switching the active SAP simulation scenario.
 */
public record ScenarioSwitchRequest(
        @NotBlank(message = "scenario_id is required")
        @Pattern(
                regexp = "healthy|high_wp_load|db_performance|app_server_issue|rfc_failure",
                message = "scenario_id must be one of: healthy, high_wp_load, db_performance, app_server_issue, rfc_failure"
        )
        @JsonProperty("scenario_id")
        String scenarioId
) {
}
