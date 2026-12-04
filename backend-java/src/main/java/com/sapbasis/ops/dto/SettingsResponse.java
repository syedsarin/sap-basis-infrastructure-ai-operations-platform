package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Non-secret application settings response (API keys never exposed).
 */
public record SettingsResponse(
        @JsonProperty("host_label") String hostLabel,
        @JsonProperty("polling_interval_seconds") int pollingIntervalSeconds,
        @JsonProperty("cpu_warn_threshold") int cpuWarnThreshold,
        @JsonProperty("ram_warn_threshold") int ramWarnThreshold,
        @JsonProperty("disk_warn_threshold") int diskWarnThreshold,
        @JsonProperty("default_sap_scenario") String defaultSapScenario,
        @JsonProperty("openai_configured") boolean openaiConfigured
) {
}
