package com.sapbasis.ops.domain;

import com.sapbasis.ops.domain.converter.SqliteTimestampConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity mapped to the {@code log_analyses} table storing SAP log analysis summaries.
 */
@Entity
@Table(
        name = "log_analyses",
        indexes = @Index(name = "ix_log_analyses_analyzed_at", columnList = "analyzed_at")
)
public class LogAnalysisEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "filename", nullable = false, length = 255)
    private String filename;

    @Column(name = "source_origin", nullable = false, length = 32)
    private String sourceOrigin;

    @Column(name = "log_category", nullable = false, length = 64)
    private String logCategory = "SAP_TRACE";

    @Column(name = "provenance", nullable = false, length = 32)
    private String provenance = "SIMULATED_DATA";

    @Column(name = "ai_source", nullable = false, length = 32)
    private String aiSource = "rule_based";

    @Column(name = "total_lines", nullable = false)
    private Integer totalLines = 0;

    @Column(name = "info_count", nullable = false)
    private Integer infoCount = 0;

    @Column(name = "warning_count", nullable = false)
    private Integer warningCount = 0;

    @Column(name = "error_count", nullable = false)
    private Integer errorCount = 0;

    @Column(name = "critical_count", nullable = false)
    private Integer criticalCount = 0;

    @Column(name = "summary", nullable = false, columnDefinition = "TEXT")
    private String summary;

    @Column(name = "detected_issues_json", columnDefinition = "TEXT")
    private String detectedIssuesJson;

    @Column(name = "root_cause_suggestions_json", columnDefinition = "TEXT")
    private String rootCauseSuggestionsJson;

    @Column(name = "recommended_actions_json", columnDefinition = "TEXT")
    private String recommendedActionsJson;

    @Convert(converter = SqliteTimestampConverter.class)
    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<LogEntryEntity> entries = new ArrayList<>();

    public void addEntry(LogEntryEntity entry) {
        entries.add(entry);
        entry.setAnalysis(this);
    }

    public void removeEntry(LogEntryEntity entry) {
        entries.remove(entry);
        entry.setAnalysis(null);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getSourceOrigin() {
        return sourceOrigin;
    }

    public void setSourceOrigin(String sourceOrigin) {
        this.sourceOrigin = sourceOrigin;
    }

    public String getLogCategory() {
        return logCategory;
    }

    public void setLogCategory(String logCategory) {
        this.logCategory = logCategory;
    }

    public String getProvenance() {
        return provenance;
    }

    public void setProvenance(String provenance) {
        this.provenance = provenance;
    }

    public String getAiSource() {
        return aiSource;
    }

    public void setAiSource(String aiSource) {
        this.aiSource = aiSource;
    }

    public Integer getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(Integer totalLines) {
        this.totalLines = totalLines;
    }

    public Integer getInfoCount() {
        return infoCount;
    }

    public void setInfoCount(Integer infoCount) {
        this.infoCount = infoCount;
    }

    public Integer getWarningCount() {
        return warningCount;
    }

    public void setWarningCount(Integer warningCount) {
        this.warningCount = warningCount;
    }

    public Integer getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(Integer errorCount) {
        this.errorCount = errorCount;
    }

    public Integer getCriticalCount() {
        return criticalCount;
    }

    public void setCriticalCount(Integer criticalCount) {
        this.criticalCount = criticalCount;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getDetectedIssuesJson() {
        return detectedIssuesJson;
    }

    public void setDetectedIssuesJson(String detectedIssuesJson) {
        this.detectedIssuesJson = detectedIssuesJson;
    }

    public String getRootCauseSuggestionsJson() {
        return rootCauseSuggestionsJson;
    }

    public void setRootCauseSuggestionsJson(String rootCauseSuggestionsJson) {
        this.rootCauseSuggestionsJson = rootCauseSuggestionsJson;
    }

    public String getRecommendedActionsJson() {
        return recommendedActionsJson;
    }

    public void setRecommendedActionsJson(String recommendedActionsJson) {
        this.recommendedActionsJson = recommendedActionsJson;
    }

    public Instant getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(Instant analyzedAt) {
        this.analyzedAt = analyzedAt;
    }

    public List<LogEntryEntity> getEntries() {
        return entries;
    }

    public void setEntries(List<LogEntryEntity> entries) {
        this.entries = entries;
    }
}
