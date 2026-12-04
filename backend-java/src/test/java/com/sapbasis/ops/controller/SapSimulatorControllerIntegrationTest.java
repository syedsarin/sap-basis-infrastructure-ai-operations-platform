package com.sapbasis.ops.controller;

import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.BackgroundJobHistoryRepository;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration tests for {@link SapSimulatorController} against an isolated temporary SQLite database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SapSimulatorControllerIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTempDatabase(DynamicPropertyRegistry registry) {
        registry.add("app.database.path", () -> tempDir.resolve("sap-simulator-test.db").toString());
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ApplicationSettingsRepository settingsRepository;

    @Autowired
    private BackgroundJobHistoryRepository jobHistoryRepository;

    @BeforeEach
    void initTempSchema() throws Exception {
        try (var conn = jdbcTemplate.getDataSource().getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("test-schema.sql"));
        }
        jdbcTemplate.execute("DELETE FROM alerts");
        jdbcTemplate.execute("DELETE FROM background_job_history");
        jdbcTemplate.execute("DELETE FROM application_settings");
    }

    @Test
    @SuppressWarnings("unchecked")
    void overviewAllFiveScenariosAndPersistenceWorkConsistently() {
        ResponseEntity<Map> initialResp = restTemplate.getForEntity("/api/sap/simulator/overview", Map.class);
        assertThat(initialResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> ov = initialResp.getBody();
        assertThat(ov).isNotNull();
        assertThat(ov.get("is_simulated")).isEqualTo(true);
        assertThat(ov.get("data_source")).isEqualTo("SIMULATED_DATA");
        assertThat(ov.get("sid")).isEqualTo("S4H");
        assertThat(ov.get("instance_number")).isEqualTo("00");
        assertThat(ov.get("client")).isEqualTo("100");
        assertThat(ov.get("system_role")).asString().isNotBlank();
        assertThat(ov.get("application_server")).isEqualTo("s4h-app01_S4H_00");
        assertThat(ov.get("database_type")).asString().contains("HANA");
        assertThat(ov.get("sap_kernel_version")).asString().isNotBlank();
        assertThat((List<?>) ov.get("software_components")).hasSize(4);
        assertThat((List<?>) ov.get("available_scenarios")).hasSize(5);

        record ScenarioExpectation(String id, String systemStatus, int cancelledJobs, String firstRfcStatus) {
        }

        List<ScenarioExpectation> checks = List.of(
                new ScenarioExpectation("high_wp_load", "DEGRADED", 1, "Connected"),
                new ScenarioExpectation("db_performance", "WARNING", 1, "Latency Warning"),
                new ScenarioExpectation("app_server_issue", "CRITICAL", 2, "Connected"),
                new ScenarioExpectation("rfc_failure", "WARNING", 1, "Failed"),
                new ScenarioExpectation("healthy", "ACTIVE", 0, "Connected")
        );

        for (ScenarioExpectation expected : checks) {
            ResponseEntity<Map> switchResp = restTemplate.postForEntity(
                    "/api/sap/simulator/scenario",
                    new HttpEntity<>(Map.of("scenario_id", expected.id())),
                    Map.class
            );
            assertThat(switchResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            Map<String, Object> body = switchResp.getBody();
            assertThat(body.get("scenario_id")).isEqualTo(expected.id());
            assertThat(body.get("system_status")).isEqualTo(expected.systemStatus());
            assertThat(body.get("failedJobs")).isEqualTo(expected.cancelledJobs());

            ResponseEntity<Map> jobsResp = restTemplate.getForEntity(
                    "/api/sap/simulator/background-jobs?status=CANCELLED",
                    Map.class
            );
            assertThat(jobsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(jobsResp.getBody().get("total_count")).isEqualTo(expected.cancelledJobs());

            ResponseEntity<Map> rfcResp = restTemplate.getForEntity("/api/sap/simulator/rfc-connections", Map.class);
            assertThat(rfcResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            List<Map<String, Object>> conns = (List<Map<String, Object>>) rfcResp.getBody().get("connections");
            assertThat(conns.get(0).get("status")).isEqualTo(expected.firstRfcStatus());
        }

        // Persisted in temporary SQLite settings & background_job_history (6 baseline + high_wp_load job 14194509)
        assertThat(settingsRepository.findById(1).orElseThrow().getDefaultSapScenario()).isEqualTo("healthy");
        assertThat(jobHistoryRepository.findBySimulatedTrueOrderByIdAsc())
                .hasSize(7)
                .extracting(j -> j.getJobId())
                .contains("14231001", "14194509");
    }

    @Test
    @SuppressWarnings("unchecked")
    void workProcessesJobsRfcTestsAlertsAndValidationErrorsMatchContracts() {
        // Invalid scenario returns 422 VALIDATION_ERROR
        ResponseEntity<Map> invalidScenario = restTemplate.postForEntity(
                "/api/sap/simulator/scenario",
                new HttpEntity<>(Map.of("scenario_id", "invalid_mode")),
                Map.class
        );
        assertThat(invalidScenario.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(((Map<String, Object>) invalidScenario.getBody().get("error")).get("code"))
                .isEqualTo("VALIDATION_ERROR");

        // Switch to high_wp_load -> test SM50 filters + ENQ
        restTemplate.postForEntity("/api/sap/simulator/scenario", Map.of("scenario_id", "high_wp_load"), Map.class);
        ResponseEntity<Map> allWps = restTemplate.getForEntity("/api/sap/simulator/work-processes", Map.class);
        assertThat(allWps.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> summary = (List<Map<String, Object>>) allWps.getBody().get("summary");
        assertThat(summary).extracting(m -> m.get("type"))
                .containsExactlyInAnyOrder("DIA", "BTC", "UPD", "SPO", "ENQ");

        ResponseEntity<Map> privWps = restTemplate.getForEntity(
                "/api/sap/simulator/work-processes?type=DIA&status=PRIV",
                Map.class
        );
        assertThat(privWps.getBody().get("total_count")).isEqualTo(1);

        // Switch to rfc_failure -> test SM37 all 5 statuses & SM59 ping
        restTemplate.postForEntity("/api/sap/simulator/scenario", Map.of("scenario_id", "rfc_failure"), Map.class);
        for (String st : List.of("SCHEDULED", "RELEASED", "ACTIVE", "FINISHED", "CANCELLED")) {
            ResponseEntity<Map> stResp = restTemplate.getForEntity(
                    "/api/sap/simulator/background-jobs?status=" + st,
                    Map.class
            );
            assertThat(stResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(((Number) stResp.getBody().get("total_count")).intValue()).isGreaterThanOrEqualTo(1);
        }

        ResponseEntity<Map> failPing = restTemplate.postForEntity(
                "/api/sap/simulator/rfc-connections/S4H_TO_BW_PROD/test",
                null,
                Map.class
        );
        assertThat(failPing.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Map<String, Object>) failPing.getBody().get("connection")).get("lastTestResult"))
                .asString().contains("FAILED");

        ResponseEntity<Map> okPing = restTemplate.postForEntity(
                "/api/sap/simulator/rfc-connections/SAPOSS/test",
                null,
                Map.class
        );
        assertThat(okPing.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Map<String, Object>) okPing.getBody().get("connection")).get("lastTestResult"))
                .asString().contains("SUCCESS");

        ResponseEntity<Map> unknownRfc = restTemplate.postForEntity(
                "/api/sap/simulator/rfc-connections/UNKNOWN_DEST/test",
                null,
                Map.class
        );
        assertThat(unknownRfc.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(((Map<String, Object>) unknownRfc.getBody().get("error")).get("code"))
                .isEqualTo("RFC_DESTINATION_NOT_FOUND");

        // Verify simulated alert deduplication & auto-resolution
        restTemplate.postForEntity("/api/sap/simulator/scenario", Map.of("scenario_id", "db_performance"), Map.class);
        restTemplate.postForEntity("/api/sap/simulator/scenario", Map.of("scenario_id", "db_performance"), Map.class);

        ResponseEntity<Map> unresolvedAlerts = restTemplate.getForEntity("/api/sap/simulator/alerts", Map.class);
        List<Map<String, Object>> alerts = (List<Map<String, Object>>) unresolvedAlerts.getBody().get("alerts");
        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0)).containsEntry("source", "SIMULATED_DATA").containsEntry("is_resolved", false);

        restTemplate.postForEntity("/api/sap/simulator/scenario", Map.of("scenario_id", "healthy"), Map.class);
        ResponseEntity<Map> afterHealthy = restTemplate.getForEntity("/api/sap/simulator/alerts", Map.class);
        assertThat((List<?>) afterHealthy.getBody().get("alerts")).isEmpty();

        ResponseEntity<Map> withResolved = restTemplate.getForEntity(
                "/api/sap/simulator/alerts?include_resolved=true",
                Map.class
        );
        assertThat((List<?>) withResolved.getBody().get("alerts")).isNotEmpty();
    }
}
