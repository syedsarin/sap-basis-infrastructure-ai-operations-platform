package com.sapbasis.ops.domain;

import com.sapbasis.ops.domain.converter.SqliteTimestampConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * JPA entity mapped to the {@code background_job_history} table storing SM37 background jobs.
 */
@Entity
@Table(
        name = "background_job_history",
        indexes = {
                @Index(name = "ix_background_job_history_job_id", columnList = "job_id"),
                @Index(name = "ix_background_job_history_job_name", columnList = "job_name"),
                @Index(name = "ix_background_job_history_status", columnList = "status")
        }
)
public class BackgroundJobHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "job_id", nullable = false, length = 32)
    private String jobId;

    @Column(name = "job_name", nullable = false, length = 128)
    private String jobName;

    @Column(name = "start_condition", nullable = false, length = 64)
    private String startCondition = "Immediate";

    @Column(name = "scheduled_start", length = 64)
    private String scheduledStart;

    @Column(name = "start_time", nullable = false, length = 64)
    private String startTime;

    @Column(name = "end_time", length = 64)
    private String endTime;

    @Column(name = "duration", nullable = false, length = 32)
    private String duration;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "initiator", nullable = false, length = 64)
    private String initiator;

    @Column(name = "wp_id", length = 32)
    private String wpId;

    @Column(name = "error_details", columnDefinition = "TEXT")
    private String errorDetails;

    @Column(name = "is_simulated", nullable = false)
    private Boolean simulated = Boolean.TRUE;

    @Convert(converter = SqliteTimestampConverter.class)
    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getStartCondition() {
        return startCondition;
    }

    public void setStartCondition(String startCondition) {
        this.startCondition = startCondition;
    }

    public String getScheduledStart() {
        return scheduledStart;
    }

    public void setScheduledStart(String scheduledStart) {
        this.scheduledStart = scheduledStart;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getInitiator() {
        return initiator;
    }

    public void setInitiator(String initiator) {
        this.initiator = initiator;
    }

    public String getWpId() {
        return wpId;
    }

    public void setWpId(String wpId) {
        this.wpId = wpId;
    }

    public String getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
    }

    public Boolean getSimulated() {
        return simulated;
    }

    public void setSimulated(Boolean simulated) {
        this.simulated = simulated;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
