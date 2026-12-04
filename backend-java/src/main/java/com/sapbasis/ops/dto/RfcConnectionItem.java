package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Single SM59 RFC destination entry.
 */
public record RfcConnectionItem(
        @JsonProperty("name") String name,
        @JsonProperty("type") String type,
        @JsonProperty("destination") String destination,
        @JsonProperty("targetHost") String targetHost,
        @JsonProperty("sysNr") String sysNr,
        @JsonProperty("client") String client,
        @JsonProperty("status") String status,
        @JsonProperty("latency") String latency,
        @JsonProperty("lastChecked") String lastChecked,
        @JsonProperty("lastTestResult") String lastTestResult,
        @JsonProperty("details") String details
) {
}
