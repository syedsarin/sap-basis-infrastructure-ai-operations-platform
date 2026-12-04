package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Summary of a recognized SAP error pattern in an analyzed log.
 */
public record DetectedIssueItem(
        @JsonProperty("pattern_category") String patternCategory,
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("severity") String severity,
        @JsonProperty("occurrences") int occurrences,
        @JsonProperty("sample_message") String sampleMessage
) {
}
