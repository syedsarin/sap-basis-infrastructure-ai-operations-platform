package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Windows OS service entry returned by OSHI.
 */
public record WindowsServiceItem(
        @JsonProperty("name") String name,
        @JsonProperty("display_name") String displayName,
        @JsonProperty("status") String status,
        @JsonProperty("start_type") String startType,
        @JsonProperty("pid") Integer pid
) {
}
