package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.AutomationHistoryEntity;
import com.sapbasis.ops.domain.BackgroundJobHistoryEntity;
import com.sapbasis.ops.domain.LogAnalysisEntity;
import com.sapbasis.ops.domain.LogEntryEntity;
import com.sapbasis.ops.domain.SystemMetricEntity;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Write and destructive persistence tests executed strictly against an isolated temporary SQLite database.
 */
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TempDatabaseRepositoryIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTempDatabase(DynamicPropertyRegistry registry) {
        registry.add("app.database.path", () -> tempDir.resolve("repo-write-test.db").toString());
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SystemMetricRepository systemMetricRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private LogAnalysisRepository logAnalysisRepository;

    @Autowired
    private LogEntryRepository logEntryRepository;

    @Autowired
    private BackgroundJobHistoryRepository backgroundJobHistoryRepository;

    @Autowired
    private AutomationHistoryRepository automationHistoryRepository;

    @Autowired
    private ApplicationSettingsRepository applicationSettingsRepository;

    @BeforeEach
    void initCleanTempSchema() throws Exception {
        try (var conn = jdbcTemplate.getDataSource().getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("test-schema.sql"));
        }
        jdbcTemplate.execute("DELETE FROM log_entries");
        jdbcTemplate.execute("DELETE FROM log_analyses");
        jdbcTemplate.execute("DELETE FROM alerts");
        jdbcTemplate.execute("DELETE FROM system_metrics");
        jdbcTemplate.execute("DELETE FROM background_job_history");
        jdbcTemplate.execute("DELETE FROM automation_history");
        jdbcTemplate.execute("DELETE FROM application_settings");
    }

    @Test
    void crudOperationsAndMicrosecondTimestampsPersistAcrossRepositories() {
        Instant t0 = Instant.parse("2026-12-03T19:15:30.654321Z");

        SystemMetricEntity metric = new SystemMetricEntity();
        metric.setHostname("test-host");
        metric.setCpuPercent(42.5);
        metric.setMemoryPercent(68.2);
        metric.setMemoryUsedGb(5.3);
        metric.setMemoryTotalGb(7.8);
        metric.setDiskPercent(71.0);
        metric.setDiskUsedGb(71.0);
        metric.setDiskFreeGb(29.0);
        metric.setUptimeSeconds(3600L);
        metric.setRecordedAt(t0);
        systemMetricRepository.save(metric);

        assertThat(systemMetricRepository.findTopByOrderByRecordedAtDesc())
                .isPresent()
                .get()
                .satisfies(saved -> {
                    assertThat(saved.getHostname()).isEqualTo("test-host");
                    assertThat(saved.getRecordedAt()).isEqualTo(t0);
                });

        AlertEntity alert = new AlertEntity();
        alert.setSourceType("REAL_WINDOWS_DATA");
        alert.setSeverity("Warning");
        alert.setCategory("CPU");
        alert.setTitle("High CPU");
        alert.setMessage("CPU reached threshold");
        alert.setResolved(false);
        alert.setCreatedAt(t0);
        alertRepository.save(alert);
        assertThat(alertRepository.findBySourceTypeAndResolvedFalseOrderByCreatedAtDesc("REAL_WINDOWS_DATA")).hasSize(1);

        BackgroundJobHistoryEntity job = new BackgroundJobHistoryEntity();
        job.setJobId("14000001");
        job.setJobName("Z_TEST_JOB");
        job.setStartCondition("Immediate");
        job.setScheduledStart("2026-12-03 19:00:00");
        job.setStartTime("2026-12-03 19:00:01");
        job.setDuration("10s");
        job.setStatus("Finished");
        job.setInitiator("BASIS_ADMIN");
        job.setSimulated(true);
        job.setRecordedAt(t0);
        backgroundJobHistoryRepository.save(job);
        assertThat(backgroundJobHistoryRepository.findByStatusOrderByIdAsc("Finished")).hasSize(1);

        AutomationHistoryEntity run = new AutomationHistoryEntity();
        run.setScriptId("SCR-01");
        run.setScriptName("Windows Infrastructure Health Check");
        run.setSourceType("REAL_WINDOWS_DATA");
        run.setStatus("Completed");
        run.setDurationSeconds(0.25);
        run.setOutput("OK");
        run.setExecutedAt(t0);
        automationHistoryRepository.save(run);
        assertThat(automationHistoryRepository.findAllByOrderByExecutedAtDesc(PageRequest.of(0, 5))).hasSize(1);

        ApplicationSettingsEntity settings = new ApplicationSettingsEntity();
        settings.setId(1);
        settings.setHostLabel("Temp Host");
        settings.setPollingIntervalSeconds(10);
        settings.setCpuWarnThreshold(75);
        settings.setRamWarnThreshold(80);
        settings.setDiskWarnThreshold(85);
        settings.setDefaultSapScenario("healthy");
        settings.setUpdatedAt(t0);
        applicationSettingsRepository.save(settings);
        assertThat(applicationSettingsRepository.findById(1)).isPresent();
    }

    @Test
    void cascadeRelationshipAndSqliteForeignKeyAndCheckConstraintsAreEnforced() {
        Instant now = Instant.parse("2026-12-03T19:20:00.123456Z");

        LogAnalysisEntity analysis = new LogAnalysisEntity();
        analysis.setFilename("dev_w0.log");
        analysis.setSourceOrigin("upload");
        analysis.setSummary("1 critical dump");
        analysis.setTotalLines(2);
        analysis.setCriticalCount(1);
        analysis.setInfoCount(1);
        analysis.setAnalyzedAt(now);

        LogEntryEntity line1 = new LogEntryEntity();
        line1.setLineNumber(1);
        line1.setComponent("DIA-01");
        line1.setSeverity("INFO");
        line1.setMessage("Work process started");
        analysis.addEntry(line1);

        LogEntryEntity line2 = new LogEntryEntity();
        line2.setLineNumber(2);
        line2.setComponent("DIA-01");
        line2.setSeverity("CRITICAL");
        line2.setErrorCode("TSV_TNEW_PAGE_ALLOC_FAILED");
        line2.setMessage("Memory allocation failed");
        analysis.addEntry(line2);

        LogAnalysisEntity saved = logAnalysisRepository.save(analysis);
        List<LogEntryEntity> savedEntries = logEntryRepository.findByAnalysisIdOrderByLineNumberAsc(saved.getId());
        assertThat(savedEntries).hasSize(2);
        assertThat(savedEntries.get(1).getErrorCode()).isEqualTo("TSV_TNEW_PAGE_ALLOC_FAILED");

        // Verify cascading delete removes both parent LogAnalysis and child LogEntry rows
        logAnalysisRepository.deleteById(saved.getId());
        logAnalysisRepository.flush();
        assertThat(logAnalysisRepository.findById(saved.getId())).isEmpty();
        assertThat(logEntryRepository.findByAnalysisIdOrderByLineNumberAsc(saved.getId())).isEmpty();

        // Verify SQLite PRAGMA foreign_keys = ON rejects orphan log_entries
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO log_entries (analysis_id, line_number, component, severity, message) VALUES (?, ?, ?, ?, ?)",
                99999, 1, "SYS", "ERROR", "Orphan row"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("SQLITE_CONSTRAINT_FOREIGNKEY");

        // Verify SQLite CHECK constraint ck_cpu_thresh rejects out-of-range thresholds
        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO application_settings (id, host_label, polling_interval_seconds, cpu_warn_threshold, ram_warn_threshold, disk_warn_threshold, default_sap_scenario, updated_at) "
                        + "VALUES (1, 'Bad', 10, 40, 80, 85, 'healthy', '2026-12-03 19:20:00.000000')"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("SQLITE_CONSTRAINT_CHECK");
    }
}
