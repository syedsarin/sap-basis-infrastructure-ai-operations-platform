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
 * JPA entity mapped to the {@code system_metrics} table storing real Windows hardware telemetry.
 */
@Entity
@Table(
        name = "system_metrics",
        indexes = @Index(name = "ix_system_metrics_recorded_at", columnList = "recorded_at")
)
public class SystemMetricEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "hostname", nullable = false, length = 128)
    private String hostname;

    @Column(name = "cpu_percent", nullable = false)
    private Double cpuPercent;

    @Column(name = "memory_percent", nullable = false)
    private Double memoryPercent;

    @Column(name = "memory_used_gb", nullable = false)
    private Double memoryUsedGb;

    @Column(name = "memory_total_gb", nullable = false)
    private Double memoryTotalGb;

    @Column(name = "disk_percent", nullable = false)
    private Double diskPercent;

    @Column(name = "disk_used_gb", nullable = false)
    private Double diskUsedGb;

    @Column(name = "disk_free_gb", nullable = false)
    private Double diskFreeGb;

    @Column(name = "uptime_seconds", nullable = false)
    private Long uptimeSeconds;

    @Convert(converter = SqliteTimestampConverter.class)
    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    public Double getCpuPercent() {
        return cpuPercent;
    }

    public void setCpuPercent(Double cpuPercent) {
        this.cpuPercent = cpuPercent;
    }

    public Double getMemoryPercent() {
        return memoryPercent;
    }

    public void setMemoryPercent(Double memoryPercent) {
        this.memoryPercent = memoryPercent;
    }

    public Double getMemoryUsedGb() {
        return memoryUsedGb;
    }

    public void setMemoryUsedGb(Double memoryUsedGb) {
        this.memoryUsedGb = memoryUsedGb;
    }

    public Double getMemoryTotalGb() {
        return memoryTotalGb;
    }

    public void setMemoryTotalGb(Double memoryTotalGb) {
        this.memoryTotalGb = memoryTotalGb;
    }

    public Double getDiskPercent() {
        return diskPercent;
    }

    public void setDiskPercent(Double diskPercent) {
        this.diskPercent = diskPercent;
    }

    public Double getDiskUsedGb() {
        return diskUsedGb;
    }

    public void setDiskUsedGb(Double diskUsedGb) {
        this.diskUsedGb = diskUsedGb;
    }

    public Double getDiskFreeGb() {
        return diskFreeGb;
    }

    public void setDiskFreeGb(Double diskFreeGb) {
        this.diskFreeGb = diskFreeGb;
    }

    public Long getUptimeSeconds() {
        return uptimeSeconds;
    }

    public void setUptimeSeconds(Long uptimeSeconds) {
        this.uptimeSeconds = uptimeSeconds;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
