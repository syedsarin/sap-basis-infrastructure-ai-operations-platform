package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Windows OS services list payload.
 */
public record WindowsServiceListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("supported") boolean supported,
        @JsonProperty("note") String note,
        @JsonProperty("total_count") int totalCount,
        @JsonProperty("services") List<WindowsServiceItem> services
) {
}
