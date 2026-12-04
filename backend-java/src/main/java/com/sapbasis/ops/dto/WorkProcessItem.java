package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Single SM50 work process entry.
 */
public record WorkProcessItem(
        @JsonProperty("wpNo") int wpNo,
        @JsonProperty("type") String type,
        @JsonProperty("pid") int pid,
        @JsonProperty("status") String status,
        @JsonProperty("reason") String reason,
        @JsonProperty("runtime") String runtime,
        @JsonProperty("cpu") String cpu,
        @JsonProperty("startTime") String startTime,
        @JsonProperty("client") String client,
        @JsonProperty("user") String user,
        @JsonProperty("program") String program,
        @JsonProperty("action") String action
) {
}
