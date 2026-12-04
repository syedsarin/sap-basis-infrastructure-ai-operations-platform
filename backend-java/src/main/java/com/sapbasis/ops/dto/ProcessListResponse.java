package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Running Windows OS processes list payload.
 */
public record ProcessListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("total_count") int totalCount,
        @JsonProperty("processes") List<ProcessItem> processes
) {
}
