package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Single parsed log entry belonging to a persisted log analysis.
 */
public record LogEntryItem(
        @JsonProperty("id") String id,
        @JsonProperty("line_number") int lineNumber,
        @JsonProperty("time") String time,
        @JsonProperty("component") String component,
        @JsonProperty("severity") String severity,
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("pattern_category") String patternCategory,
        @JsonProperty("message") String message
) {
}
