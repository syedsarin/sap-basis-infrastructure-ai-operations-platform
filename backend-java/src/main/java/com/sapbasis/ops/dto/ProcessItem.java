package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Running Windows OS process summary item.
 */
public record ProcessItem(
        @JsonProperty("pid") int pid,
        @JsonProperty("name") String name,
        @JsonProperty("status") String status,
        @JsonProperty("cpu_percent") double cpuPercent,
        @JsonProperty("memory_mb") double memoryMb,
        @JsonProperty("username") String username
) {
}
