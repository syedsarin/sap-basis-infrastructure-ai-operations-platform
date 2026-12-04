package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.AutomationHistoryEntity;
import com.sapbasis.ops.domain.BackgroundJobHistoryEntity;
import com.sapbasis.ops.domain.LogAnalysisEntity;
import com.sapbasis.ops.domain.LogEntryEntity;
import com.sapbasis.ops.domain.SystemMetricEntity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Strictly read-only verification against {@code ./data/sap_ops.db}.
 * Never writes, updates, deletes, or executes DDL against the live database.
 */
@SpringBootTest
@Transactional(readOnly = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ExistingDatabaseReadOnlyIntegrationTest {

    private static final Path EXISTING_DB_PATH = Path.of("data", "sap_ops.db");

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

    @Test
    void verifiesSqlitePragmasAllSevenTablesAndExistingRecords() {
        Assumptions.assumeTrue(
                Files.exists(EXISTING_DB_PATH),
                "Skipping live DB read-only check when ./data/sap_ops.db is absent"
        );

        Integer ping = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertThat(ping).isEqualTo(1);

        Integer fkEnabled = jdbcTemplate.queryForObject("PRAGMA foreign_keys", Integer.class);
        String journalMode = jdbcTemplate.queryForObject("PRAGMA journal_mode", String.class);
        assertThat(fkEnabled).isEqualTo(1);
        assertThat(journalMode).isEqualToIgnoringCase("wal");

        List<String> tables = jdbcTemplate.queryForList(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder(
                "alerts",
                "application_settings",
                "automation_history",
                "background_job_history",
                "log_analyses",
                "log_entries",
                "system_metrics"
        );

        Optional<ApplicationSettingsEntity> settings = applicationSettingsRepository.findById(1);
        assertThat(settings).isPresent();
        assertThat(settings.get().getHostLabel()).isNotBlank();
        assertThat(settings.get().getCpuWarnThreshold()).isBetween(50, 95);
        assertThat(settings.get().getUpdatedAt()).isNotNull();

        List<SystemMetricEntity> metrics = systemMetricRepository.findAllByOrderByRecordedAtDesc(PageRequest.of(0, 5));
        assertThat(metrics).isNotEmpty();
        assertThat(metrics.get(0).getRecordedAt()).isNotNull();

        List<AlertEntity> alerts = alertRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 5));
        assertThat(alerts).isNotEmpty();
        assertThat(alerts.get(0).getCreatedAt()).isNotNull();
        assertThat(alerts.get(0).getResolved()).isNotNull();

        List<BackgroundJobHistoryEntity> jobs = backgroundJobHistoryRepository.findAllByOrderByIdAsc();
        assertThat(jobs).isNotEmpty();
        assertThat(jobs.get(0).getRecordedAt()).isNotNull();
        assertThat(jobs.get(0).getSimulated()).isNotNull();

        List<AutomationHistoryEntity> automations = automationHistoryRepository.findAllByOrderByExecutedAtDesc(PageRequest.of(0, 5));
        assertThat(automations).isNotEmpty();
        assertThat(automations.get(0).getExecutedAt()).isNotNull();

        List<LogAnalysisEntity> analyses = logAnalysisRepository.findAllByOrderByAnalyzedAtDesc();
        assertThat(analyses).isNotEmpty();
        LogAnalysisEntity firstAnalysis = logAnalysisRepository.findWithEntriesById(analyses.get(0).getId()).orElseThrow();
        assertThat(firstAnalysis.getAnalyzedAt()).isNotNull();
        List<LogEntryEntity> entries = logEntryRepository.findByAnalysisIdOrderByLineNumberAsc(firstAnalysis.getId());
        assertThat(entries).isNotEmpty();
        assertThat(firstAnalysis.getEntries()).hasSameSizeAs(entries);
    }
}
