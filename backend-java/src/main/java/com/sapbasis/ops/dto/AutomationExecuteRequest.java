package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Automation execution request accepting strictly an allowlisted script ID.
 */
public record AutomationExecuteRequest(
        @NotBlank(message = "script_id is required")
        @Size(min = 3, max = 32, message = "script_id must be between 3 and 32 characters")
        @JsonProperty("script_id")
        String scriptId,

        @Size(max = 64, message = "preset_id must be at most 64 characters")
        @JsonProperty("preset_id")
        String presetId
) {
}
