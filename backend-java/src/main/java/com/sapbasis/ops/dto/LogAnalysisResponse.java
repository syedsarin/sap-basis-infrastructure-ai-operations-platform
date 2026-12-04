package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/**
 * Complete parsed log analysis response persisted in SQLite.
 */
public record LogAnalysisResponse(
        @JsonProperty("id") String id,
        @JsonProperty("filename") String filename,
        @JsonProperty("sourceType") String sourceType,
        @JsonProperty("sourceOrigin") String sourceOrigin,
        @JsonProperty("log_category") String logCategory,
        @JsonProperty("provenance") String provenance,
        @JsonProperty("ai_source") String aiSource,
        @JsonProperty("total_lines") int totalLines,
        @JsonProperty("counts") LogSeverityCounts counts,
        @JsonProperty("summary") String summary,
        @JsonProperty("main_issues") List<DetectedIssueItem> mainIssues,
        @JsonProperty("root_cause_suggestions") List<Map<String, Object>> rootCauseSuggestions,
        @JsonProperty("recommended_actions") List<String> recommendedActions,
        @JsonProperty("preview_lines") List<String> previewLines,
        @JsonProperty("analyzedAt") String analyzedAt,
        @JsonProperty("entries") List<LogEntryItem> entries
) {
}
