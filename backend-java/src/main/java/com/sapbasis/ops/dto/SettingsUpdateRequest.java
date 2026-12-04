package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated non-secret settings update request payload.
 */
public record SettingsUpdateRequest(
        @NotBlank(message = "host_label must not be blank")
        @Size(min = 1, max = 128, message = "host_label must be between 1 and 128 characters")
        @JsonProperty("host_label")
        String hostLabel,

        @NotNull(message = "polling_interval_seconds is required")
        @JsonProperty("polling_interval_seconds")
        Integer pollingIntervalSeconds,

        @NotNull(message = "cpu_warn_threshold is required")
        @Min(value = 50, message = "cpu_warn_threshold must be between 50 and 95")
        @Max(value = 95, message = "cpu_warn_threshold must be between 50 and 95")
        @JsonProperty("cpu_warn_threshold")
        Integer cpuWarnThreshold,

        @NotNull(message = "ram_warn_threshold is required")
        @Min(value = 50, message = "ram_warn_threshold must be between 50 and 95")
        @Max(value = 95, message = "ram_warn_threshold must be between 50 and 95")
        @JsonProperty("ram_warn_threshold")
        Integer ramWarnThreshold,

        @NotNull(message = "disk_warn_threshold is required")
        @Min(value = 50, message = "disk_warn_threshold must be between 50 and 95")
        @Max(value = 95, message = "disk_warn_threshold must be between 50 and 95")
        @JsonProperty("disk_warn_threshold")
        Integer diskWarnThreshold,

        @NotBlank(message = "default_sap_scenario is required")
        @Pattern(
                regexp = "healthy|high_wp_load|db_performance|app_server_issue|rfc_failure",
                message = "default_sap_scenario must be a valid SAP scenario"
        )
        @JsonProperty("default_sap_scenario")
        String defaultSapScenario
) {
    @JsonIgnore
    @AssertTrue(message = "polling_interval_seconds must be 5, 10, or 30")
    public boolean isValidPollingInterval() {
        return pollingIntervalSeconds != null
                && (pollingIntervalSeconds == 5 || pollingIntervalSeconds == 10 || pollingIntervalSeconds == 30);
    }
}
