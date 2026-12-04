package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Error snippet submitted for AI or rule-based SAP Basis troubleshooting.
 */
public record AiTroubleshootRequest(
        @NotBlank(message = "error_text is required")
        @Size(min = 2, max = 4000, message = "error_text must be between 2 and 4000 characters")
        @JsonProperty("error_text")
        String errorText,

        @Size(max = 2000, message = "context must be at most 2000 characters")
        @JsonProperty("context")
        String context
) {
}
