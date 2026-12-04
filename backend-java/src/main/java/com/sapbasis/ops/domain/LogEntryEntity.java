package com.sapbasis.ops.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * JPA entity mapped to the {@code log_entries} table storing individual parsed log lines.
 */
@Entity
@Table(
        name = "log_entries",
        indexes = {
                @Index(name = "ix_log_entries_analysis_id", columnList = "analysis_id"),
                @Index(name = "ix_log_entries_severity", columnList = "severity")
        }
)
public class LogEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "analysis_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_log_entries_analysis_id")
    )
    private LogAnalysisEntity analysis;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;

    @Column(name = "entry_timestamp", length = 64)
    private String entryTimestamp;

    @Column(name = "component", nullable = false, length = 64)
    private String component = "SYSTEM";

    @Column(name = "severity", nullable = false, length = 16)
    private String severity;

    @Column(name = "error_code", length = 64)
    private String errorCode;

    @Column(name = "pattern_category", length = 64)
    private String patternCategory;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LogAnalysisEntity getAnalysis() {
        return analysis;
    }

    public void setAnalysis(LogAnalysisEntity analysis) {
        this.analysis = analysis;
    }

    public Integer getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(Integer lineNumber) {
        this.lineNumber = lineNumber;
    }

    public String getEntryTimestamp() {
        return entryTimestamp;
    }

    public void setEntryTimestamp(String entryTimestamp) {
        this.entryTimestamp = entryTimestamp;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getPatternCategory() {
        return patternCategory;
    }

    public void setPatternCategory(String patternCategory) {
        this.patternCategory = patternCategory;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
