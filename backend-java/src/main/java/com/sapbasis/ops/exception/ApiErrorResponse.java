package com.sapbasis.ops.exception;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * Standardized JSON error envelope compatible with the existing React frontend client.
 */
public record ApiErrorResponse(
        @JsonProperty("error") ErrorDetail error,
        @JsonProperty("timestamp") String timestamp
) {
    /**
     * Inner error payload holding machine code, human message, and optional field details.
     */
    public record ErrorDetail(
            @JsonProperty("code") String code,
            @JsonProperty("message") String message,
            @JsonProperty("details") Map<String, Object> details
    ) {
    }
}
