package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Wrapper response for {@code GET /api/logs/presets}.
 */
public record LogPresetsResponse(
        @JsonProperty("presets") List<LogPresetItem> presets
) {
}
