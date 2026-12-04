package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Result of testing a single simulated RFC destination.
 */
public record RfcTestResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("connection") RfcConnectionItem connection,
        @JsonProperty("message") String message
) {
}
