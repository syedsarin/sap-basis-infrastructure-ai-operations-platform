package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request body for generating a timestamped consolidated report snapshot.
 */
public record GenerateReportRequest(
        @NotBlank(message = "category is required")
        @Pattern(
                regexp = "Windows Infrastructure Report|SAP Environment Report|SAP Log Analysis Report|AI Troubleshooting Report|Alerts Report|Automation Execution Report",
                message = "Unsupported report category"
        )
        @JsonProperty("category")
        String category
) {
}
