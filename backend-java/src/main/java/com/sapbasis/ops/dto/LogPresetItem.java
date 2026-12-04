package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Built-in simulated SAP sample log preset metadata entry.
 */
public record LogPresetItem(
        @JsonProperty("id") String id,
        @JsonProperty("filename") String filename,
        @JsonProperty("label") String label,
        @JsonProperty("category") String category,
        @JsonProperty("subtitle") String subtitle
) {
}
