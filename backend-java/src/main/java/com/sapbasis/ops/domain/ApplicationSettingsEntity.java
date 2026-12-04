package com.sapbasis.ops.domain;

import com.sapbasis.ops.domain.converter.SqliteTimestampConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;

/**
 * JPA entity mapped to the singleton {@code application_settings} row ({@code id = 1}).
 */
@Entity
@Table(name = "application_settings")
public class ApplicationSettingsEntity {

    @Id
    @Column(name = "id", nullable = false)
    private Integer id = 1;

    @Column(name = "host_label", nullable = false, length = 128)
    private String hostLabel = "Local Windows 11";

    @Column(name = "polling_interval_seconds", nullable = false)
    private Integer pollingIntervalSeconds = 10;

    @Min(50)
    @Max(95)
    @Column(name = "cpu_warn_threshold", nullable = false)
    private Integer cpuWarnThreshold = 75;

    @Min(50)
    @Max(95)
    @Column(name = "ram_warn_threshold", nullable = false)
    private Integer ramWarnThreshold = 80;

    @Min(50)
    @Max(95)
    @Column(name = "disk_warn_threshold", nullable = false)
    private Integer diskWarnThreshold = 85;

    @Column(name = "default_sap_scenario", nullable = false, length = 64)
    private String defaultSapScenario = "healthy";

    @Convert(converter = SqliteTimestampConverter.class)
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getHostLabel() {
        return hostLabel;
    }

    public void setHostLabel(String hostLabel) {
        this.hostLabel = hostLabel;
    }

    public Integer getPollingIntervalSeconds() {
        return pollingIntervalSeconds;
    }

    public void setPollingIntervalSeconds(Integer pollingIntervalSeconds) {
        this.pollingIntervalSeconds = pollingIntervalSeconds;
    }

    public Integer getCpuWarnThreshold() {
        return cpuWarnThreshold;
    }

    public void setCpuWarnThreshold(Integer cpuWarnThreshold) {
        this.cpuWarnThreshold = cpuWarnThreshold;
    }

    public Integer getRamWarnThreshold() {
        return ramWarnThreshold;
    }

    public void setRamWarnThreshold(Integer ramWarnThreshold) {
        this.ramWarnThreshold = ramWarnThreshold;
    }

    public Integer getDiskWarnThreshold() {
        return diskWarnThreshold;
    }

    public void setDiskWarnThreshold(Integer diskWarnThreshold) {
        this.diskWarnThreshold = diskWarnThreshold;
    }

    public String getDefaultSapScenario() {
        return defaultSapScenario;
    }

    public void setDefaultSapScenario(String defaultSapScenario) {
        this.defaultSapScenario = defaultSapScenario;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
