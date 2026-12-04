package com.sapbasis.ops.controller;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration tests for AI, Automation, Alerts, Settings, and Consolidated Reports
 * against an isolated temporary SQLite database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AiAutomationAlertsSettingsReportsIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTempProperties(DynamicPropertyRegistry registry) {
        registry.add("app.database.path", () -> tempDir.resolve("phase5-ops-test.db").toString());
        registry.add("app.monitoring.persist-snapshots", () -> "true");
        registry.add("app.monitoring.min-persist-interval-seconds", () -> "0");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void initTempSchema() throws Exception {
        try (var conn = jdbcTemplate.getDataSource().getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("test-schema.sql"));
        }
        jdbcTemplate.execute("DELETE FROM log_entries");
        jdbcTemplate.execute("DELETE FROM log_analyses");
        jdbcTemplate.execute("DELETE FROM automation_history");
        jdbcTemplate.execute("DELETE FROM alerts");
        jdbcTemplate.execute("DELETE FROM system_metrics");
        jdbcTemplate.execute("DELETE FROM background_job_history");
        jdbcTemplate.execute("DELETE FROM application_settings");
    }

    @Test
    @SuppressWarnings("unchecked")
    void aiAndAllFourAllowlistedAutomationScriptsWorkCleanly() {
        ResponseEntity<Map> casesResp = restTemplate.getForEntity("/api/ai/cases", Map.class);
        assertThat(casesResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<?>) casesResp.getBody().get("cases")).hasSize(9);

        ResponseEntity<Map> diagResp = restTemplate.postForEntity(
                "/api/ai/troubleshoot",
                Map.of("error_text", "TSV_TNEW_PAGE_ALLOC_FAILED in ZFI_GL_EXTRACT_ALL"),
                Map.class
        );
        assertThat(diagResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(diagResp.getBody())
                .containsEntry("data_source", "AI_ADVISORY")
                .containsEntry("engine_mode", "rule_based")
                .containsEntry("verification_required", true)
                .containsEntry("matched_key", "TSV_TNEW_PAGE_ALLOC_FAILED");

        // Automation scripts list
        ResponseEntity<Map> scriptsResp = restTemplate.getForEntity("/api/automation/scripts", Map.class);
        assertThat(scriptsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<Map<String, Object>>) scriptsResp.getBody().get("scripts"))
                .extracting(s -> s.get("id"))
                .containsExactlyInAnyOrder("SCR-01", "SCR-02", "SCR-03", "SCR-04");

        // SCR-01, SCR-02, SCR-03 (REAL_WINDOWS_DATA) and SCR-04 (SIMULATED_DATA)
        ResponseEntity<Map> r1 = restTemplate.postForEntity("/api/automation/execute", Map.of("script_id", "SCR-01"), Map.class);
        assertThat(r1.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r1.getBody().get("provenance")).isEqualTo("REAL_WINDOWS_DATA");

        ResponseEntity<Map> r2 = restTemplate.postForEntity("/api/automation/execute", Map.of("script_id", "SCR-02"), Map.class);
        assertThat(r2.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r2.getBody().get("provenance")).isEqualTo("REAL_WINDOWS_DATA");

        ResponseEntity<Map> r3 = restTemplate.postForEntity("/api/automation/execute", Map.of("script_id", "SCR-03"), Map.class);
        assertThat(r3.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r3.getBody().get("provenance")).isEqualTo("REAL_WINDOWS_DATA");

        ResponseEntity<Map> r4 = restTemplate.postForEntity(
                "/api/automation/execute",
                Map.of("script_id", "SCR-04", "preset_id", "sm59_rfc"),
                Map.class
        );
        assertThat(r4.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(r4.getBody().get("provenance")).isEqualTo("SIMULATED_DATA");
        assertThat(r4.getBody().get("output")).asString().contains("SM59_RFC_Gateway_Trace.csv");

        // Arbitrary shell command rejected with 400 DISALLOWED_SCRIPT_ID
        ResponseEntity<Map> badCmd = restTemplate.postForEntity(
                "/api/automation/execute",
                Map.of("script_id", "rm -rf / && calc.exe"),
                Map.class
        );
        assertThat(badCmd.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((Map<String, Object>) badCmd.getBody().get("error")).get("code"))
                .isEqualTo("DISALLOWED_SCRIPT_ID");

        // History persisted
        ResponseEntity<Map> hist = restTemplate.getForEntity("/api/automation/history?limit=10", Map.class);
        assertThat(hist.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<?>) hist.getBody().get("history")).hasSize(4);
    }

    @Test
    @SuppressWarnings("unchecked")
    void unifiedAlertsSettingsValidationAndConsolidatedReportsExportsWork() {
        // Unified alerts filter check
        jdbcTemplate.update(
                "INSERT INTO alerts (source_type, severity, category, title, message, error_code, is_resolved, created_at) "
                        + "VALUES ('REAL_WINDOWS_DATA', 'Warning', 'CPU', 'Win CPU High', 'CPU 88%', NULL, 0, '2026-12-03 19:00:00.000000')");
        jdbcTemplate.update(
                "INSERT INTO alerts (source_type, severity, category, title, message, error_code, is_resolved, created_at) "
                        + "VALUES ('SIMULATED_DATA', 'Critical', 'SAP_WP_LOAD', 'SIM Priv Mode', 'WP3 PRIV', 'TSV_TNEW', 0, '2026-12-03 19:01:00.000000')");
        jdbcTemplate.update(
                "INSERT INTO alerts (source_type, severity, category, title, message, error_code, is_resolved, created_at) "
                        + "VALUES ('SIMULATED_DATA', 'Warning', 'SAP_RFC_CONN', 'Resolved RFC', 'Old', NULL, 1, '2026-12-03 18:00:00.000000')");

        ResponseEntity<Map> allAlerts = restTemplate.getForEntity("/api/alerts", Map.class);
        assertThat(allAlerts.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(allAlerts.getBody().get("data_source")).isEqualTo("HYBRID");
        assertThat((List<?>) allAlerts.getBody().get("alerts")).hasSize(2);

        ResponseEntity<Map> localAlerts = restTemplate.getForEntity("/api/alerts?source=REAL_WINDOWS_DATA", Map.class);
        List<Map<String, Object>> localList = (List<Map<String, Object>>) localAlerts.getBody().get("alerts");
        assertThat(localList).hasSize(1);
        assertThat(localList.get(0)).containsEntry("sourceType", "local");

        // Settings defaults & updates + validation
        ResponseEntity<Map> initialSettings = restTemplate.getForEntity("/api/settings", Map.class);
        assertThat(initialSettings.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(initialSettings.getBody())
                .containsEntry("cpu_warn_threshold", 75)
                .containsEntry("openai_configured", false);

        Map<String, Object> updatedPayload = Map.of(
                "host_label", "Basis QA Node",
                "polling_interval_seconds", 30,
                "cpu_warn_threshold", 80,
                "ram_warn_threshold", 85,
                "disk_warn_threshold", 90,
                "default_sap_scenario", "rfc_failure"
        );
        ResponseEntity<Map> putResp = restTemplate.exchange(
                "/api/settings",
                HttpMethod.PUT,
                new HttpEntity<>(updatedPayload),
                Map.class
        );
        assertThat(putResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(putResp.getBody())
                .containsEntry("host_label", "Basis QA Node")
                .containsEntry("polling_interval_seconds", 30)
                .containsEntry("cpu_warn_threshold", 80)
                .containsEntry("default_sap_scenario", "rfc_failure");

        // Out-of-range threshold and invalid polling interval rejected with 422
        Map<String, Object> badThreshold = Map.of(
                "host_label", "Bad Node",
                "polling_interval_seconds", 15,
                "cpu_warn_threshold", 40,
                "ram_warn_threshold", 80,
                "disk_warn_threshold", 85,
                "default_sap_scenario", "healthy"
        );
        ResponseEntity<Map> badPut = restTemplate.exchange(
                "/api/settings",
                HttpMethod.PUT,
                new HttpEntity<>(badThreshold),
                Map.class
        );
        assertThat(badPut.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(((Map<String, Object>) badPut.getBody().get("error")).get("code"))
                .isEqualTo("VALIDATION_ERROR");

        // Trigger SCR-01 & SCR-04 so reports contain real + simulated persisted rows
        restTemplate.postForEntity("/api/automation/execute", Map.of("script_id", "SCR-01"), Map.class);
        restTemplate.postForEntity("/api/automation/execute", Map.of("script_id", "SCR-04"), Map.class);

        ResponseEntity<Map> reportsResp = restTemplate.getForEntity("/api/reports?category=ALL", Map.class);
        assertThat(reportsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> reports = (List<Map<String, Object>>) reportsResp.getBody().get("reports");
        assertThat(reports).hasSize(6);

        ResponseEntity<Map> generated = restTemplate.postForEntity(
                "/api/reports/generate",
                Map.of("category", "SAP Log Analysis Report"),
                Map.class
        );
        assertThat(generated.getStatusCode()).isEqualTo(HttpStatus.OK);
        String genId = (String) generated.getBody().get("id");
        assertThat(genId).startsWith("RPT-");

        ResponseEntity<String> rptCsv = restTemplate.getForEntity(
                "/api/reports/" + genId + "/export?format=csv",
                String.class
        );
        assertThat(rptCsv.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rptCsv.getBody()).contains("SIMULATED_DATA").contains("dev_w0.log");

        ResponseEntity<Map> rptJson = restTemplate.getForEntity(
                "/api/reports/RPT-WIN-INFRA/export?format=json",
                Map.class
        );
        assertThat(rptJson.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rptJson.getBody().get("data_source")).isEqualTo("REAL_WINDOWS_DATA");
        assertThat((List<?>) rptJson.getBody().get("records")).isNotEmpty();

        ResponseEntity<Map> missingRpt = restTemplate.getForEntity("/api/reports/RPT-NOPE/export?format=csv", Map.class);
        assertThat(missingRpt.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(((Map<String, Object>) missingRpt.getBody().get("error")).get("code"))
                .isEqualTo("REPORT_NOT_FOUND");
    }
}
