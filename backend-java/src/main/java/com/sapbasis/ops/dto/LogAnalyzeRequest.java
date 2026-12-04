package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body for analyzing raw log text or a built-in SAP sample preset.
 */
public record LogAnalyzeRequest(
        @Pattern(regexp = "preset|raw", message = "source_type must be 'preset' or 'raw'")
        @JsonProperty("source_type")
        String sourceType,

        @Size(max = 64, message = "preset_id must be at most 64 characters")
        @JsonProperty("preset_id")
        String presetId,

        @Size(max = 255, message = "filename must be at most 255 characters")
        @JsonProperty("filename")
        String filename,

        @Size(max = 2_000_000, message = "raw_content must be at most 2,000,000 characters")
        @JsonProperty("raw_content")
        String rawContent
) {
}
