package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Metadata and latest persisted run state for an allowlisted automation script.
 */
public record AutomationScriptItem(
        @JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("target") String target,
        @JsonProperty("sourceType") String sourceType,
        @JsonProperty("provenance") String provenance,
        @JsonProperty("lastRun") String lastRun,
        @JsonProperty("status") String status,
        @JsonProperty("description") String description,
        @JsonProperty("output") String output,
        @JsonProperty("supports_preset") boolean supportsPreset
) {
}
