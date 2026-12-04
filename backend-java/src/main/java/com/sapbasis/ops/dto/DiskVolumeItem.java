package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Logical Windows disk partition utilization item.
 */
public record DiskVolumeItem(
        @JsonProperty("mount") String mount,
        @JsonProperty("device") String device,
        @JsonProperty("fstype") String fstype,
        @JsonProperty("total_gb") double totalGb,
        @JsonProperty("used_gb") double usedGb,
        @JsonProperty("free_gb") double freeGb,
        @JsonProperty("percent") double percent
) {
}
