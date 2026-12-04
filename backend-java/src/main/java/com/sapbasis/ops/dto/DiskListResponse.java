package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Accessible local Windows disk volumes payload.
 */
public record DiskListResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("total_count") int totalCount,
        @JsonProperty("disks") List<DiskVolumeItem> disks
) {
}
