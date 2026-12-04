package com.sapbasis.ops.controller;

import com.sapbasis.ops.repository.SystemMetricRepository;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for {@link InfrastructureController} against real local Windows OSHI telemetry
 * and an isolated temporary SQLite database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class InfrastructureControllerIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTempProperties(DynamicPropertyRegistry registry) {
        registry.add("app.database.path", () -> tempDir.resolve("infra-test.db").toString());
        registry.add("app.monitoring.persist-snapshots", () -> "true");
        registry.add("app.monitoring.min-persist-interval-seconds", () -> "10");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SystemMetricRepository systemMetricRepository;

    @BeforeEach
    void initTempSchema() throws Exception {
        try (var conn = jdbcTemplate.getDataSource().getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("test-schema.sql"));
        }
        jdbcTemplate.execute("DELETE FROM alerts");
        jdbcTemplate.execute("DELETE FROM system_metrics");
        jdbcTemplate.execute("DELETE FROM application_settings");
    }

    @Test
    @SuppressWarnings("unchecked")
    void overviewCpuMemoryDiskProcessesAndServicesReturnRealWindowsData() {
        ResponseEntity<Map> overviewResp = restTemplate.getForEntity("/api/infrastructure/overview", Map.class);
        assertThat(overviewResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> ov = overviewResp.getBody();
        assertThat(ov).isNotNull();
        assertThat(ov.get("data_source")).isEqualTo("REAL_WINDOWS_DATA");
        assertThat(ov.get("is_simulated")).isEqualTo(false);
        assertThat(ov.get("hostname")).asString().isNotBlank().isNotEqualTo("Unknown");
        assertThat(ov.get("os_name")).asString().containsIgnoringCase("Windows");
        assertThat(((Number) ov.get("cpu_cores_logical")).intValue())
                .isGreaterThanOrEqualTo(((Number) ov.get("cpu_cores_physical")).intValue())
                .isGreaterThan(0);
        assertThat(((Number) ov.get("memory_total_gb")).doubleValue()).isGreaterThan(0.0);
        assertThat(((Number) ov.get("process_count")).intValue()).isGreaterThan(0);
        assertThat((Map<String, Object>) ov.get("disk_primary")).isNotNull();

        // Snapshot persisted once; immediate repeat call throttled to avoid duplicate rows
        assertThat(systemMetricRepository.count()).isEqualTo(1L);
        restTemplate.getForEntity("/api/infrastructure/overview", Map.class);
        assertThat(systemMetricRepository.count()).isEqualTo(1L);

        ResponseEntity<Map> cpuResp = restTemplate.getForEntity("/api/infrastructure/cpu?range=1H", Map.class);
        assertThat(cpuResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> cpu = cpuResp.getBody();
        assertThat(cpu).containsEntry("data_source", "REAL_WINDOWS_DATA").containsEntry("range", "1H");
        assertThat((List<?>) cpu.get("per_core_percent")).isNotEmpty();
        assertThat((List<?>) cpu.get("history")).isNotEmpty();

        ResponseEntity<Map> memResp = restTemplate.getForEntity("/api/infrastructure/memory?range=6H", Map.class);
        assertThat(memResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> mem = memResp.getBody();
        assertThat(mem).containsEntry("data_source", "REAL_WINDOWS_DATA").containsEntry("range", "6H");
        assertThat(((Number) mem.get("total_gb")).doubleValue()).isGreaterThan(0.0);

        ResponseEntity<Map> diskResp = restTemplate.getForEntity("/api/infrastructure/disk", Map.class);
        assertThat(diskResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Number) diskResp.getBody().get("total_count")).intValue()).isGreaterThanOrEqualTo(1);

        ResponseEntity<Map> procResp = restTemplate.getForEntity("/api/infrastructure/processes?limit=10", Map.class);
        assertThat(procResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> procs = (List<?>) procResp.getBody().get("processes");
        assertThat(procs).isNotEmpty().hasSizeLessThanOrEqualTo(10);

        ResponseEntity<Map> srvResp = restTemplate.getForEntity("/api/infrastructure/services", Map.class);
        assertThat(srvResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(srvResp.getBody()).containsEntry("data_source", "REAL_WINDOWS_DATA");
    }

    @Test
    @SuppressWarnings("unchecked")
    void invalidRangeAndLimitReturn422ValidationErrorEnvelope() {
        ResponseEntity<Map> badRange = restTemplate.getForEntity("/api/infrastructure/cpu?range=99H", Map.class);
        assertThat(badRange.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        Map<String, Object> rangeError = (Map<String, Object>) badRange.getBody().get("error");
        assertThat(rangeError).containsEntry("code", "VALIDATION_ERROR");

        ResponseEntity<Map> badLimit = restTemplate.getForEntity("/api/infrastructure/processes?limit=999", Map.class);
        assertThat(badLimit.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        Map<String, Object> limitError = (Map<String, Object>) badLimit.getBody().get("error");
        assertThat(limitError).containsEntry("code", "VALIDATION_ERROR");
    }
}
