package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Live Windows infrastructure overview payload ({@code REAL_WINDOWS_DATA}).
 */
public record InfrastructureOverviewResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("hostname") String hostname,
        @JsonProperty("os_name") String osName,
        @JsonProperty("architecture") String architecture,
        @JsonProperty("cpu_percent") double cpuPercent,
        @JsonProperty("cpu_cores_physical") int cpuCoresPhysical,
        @JsonProperty("cpu_cores_logical") int cpuCoresLogical,
        @JsonProperty("memory_total_gb") double memoryTotalGb,
        @JsonProperty("memory_used_gb") double memoryUsedGb,
        @JsonProperty("memory_available_gb") double memoryAvailableGb,
        @JsonProperty("memory_percent") double memoryPercent,
        @JsonProperty("disk_primary") DiskVolumeItem diskPrimary,
        @JsonProperty("uptime_seconds") long uptimeSeconds,
        @JsonProperty("uptime_formatted") String uptimeFormatted,
        @JsonProperty("boot_time") String bootTime,
        @JsonProperty("process_count") int processCount,
        @JsonProperty("active_infra_alerts") int activeInfraAlerts,
        @JsonProperty("timestamp") String timestamp
) {
}
