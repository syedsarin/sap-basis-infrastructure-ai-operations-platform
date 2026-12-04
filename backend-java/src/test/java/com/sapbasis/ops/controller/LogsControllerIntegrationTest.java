package com.sapbasis.ops.controller;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for {@link LogsController} covering presets, uploads, validation, persistence, and exports.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LogsControllerIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTempDatabase(DynamicPropertyRegistry registry) {
        registry.add("app.database.path", () -> tempDir.resolve("logs-test.db").toString());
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
    }

    @Test
    @SuppressWarnings("unchecked")
    void presetsAnalysisHistoryFilteringAndExportsWorkEndToEnd() {
        ResponseEntity<Map> presetsResp = restTemplate.getForEntity("/api/logs/presets", Map.class);
        assertThat(presetsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> presets = (List<Map<String, Object>>) presetsResp.getBody().get("presets");
        assertThat(presets).extracting(p -> p.get("id"))
                .containsExactlyInAnyOrder("dev_w0", "sm21_sys", "st22_dump", "sm37_jobs", "hana_db", "sm59_rfc");

        ResponseEntity<Map> hanaResp = restTemplate.postForEntity(
                "/api/logs/analyze",
                Map.of("source_type", "preset", "preset_id", "hana_db"),
                Map.class
        );
        assertThat(hanaResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> hana = hanaResp.getBody();
        assertThat(hana.get("provenance")).isEqualTo("SIMULATED_DATA");
        Map<String, Object> hanaCounts = (Map<String, Object>) hana.get("counts");
        assertThat(((Number) hanaCounts.get("CRITICAL")).intValue()).isGreaterThanOrEqualTo(1);
        assertThat(((Number) hanaCounts.get("ERROR")).intValue()).isGreaterThanOrEqualTo(1);
        assertThat((List<?>) hana.get("main_issues")).isNotEmpty();
        assertThat((List<?>) hana.get("root_cause_suggestions")).isNotEmpty();
        assertThat((List<?>) hana.get("recommended_actions")).isNotEmpty();

        // CSV preset (sm59_rfc)
        ResponseEntity<Map> csvPreset = restTemplate.postForEntity(
                "/api/logs/analyze",
                Map.of("source_type", "preset", "preset_id", "sm59_rfc"),
                Map.class
        );
        assertThat(csvPreset.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> sm59Counts = (Map<String, Object>) csvPreset.getBody().get("counts");
        assertThat(sm59Counts.get("ERROR")).isEqualTo(1);
        assertThat(sm59Counts.get("WARNING")).isEqualTo(2);

        // History & detail filtering
        ResponseEntity<Map> histResp = restTemplate.getForEntity("/api/logs/history", Map.class);
        assertThat(histResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> hist = (List<Map<String, Object>>) histResp.getBody().get("history");
        assertThat(hist).hasSize(2);

        String analysisId = (String) hana.get("id");
        ResponseEntity<Map> detailResp = restTemplate.getForEntity(
                "/api/logs/history/" + analysisId + "?severity=CRITICAL",
                Map.class
        );
        assertThat(detailResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<?>) detailResp.getBody().get("entries")).isNotEmpty();

        // CSV and JSON exports
        ResponseEntity<String> csvExport = restTemplate.getForEntity(
                "/api/logs/history/" + analysisId + "/export?format=csv",
                String.class
        );
        assertThat(csvExport.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(csvExport.getHeaders().getContentType().toString()).contains("text/csv");
        assertThat(csvExport.getBody()).contains("HANA_DB_Trace_Sample.log").contains("-10709");

        ResponseEntity<Map> jsonExport = restTemplate.getForEntity(
                "/api/logs/history/" + analysisId + "/export?format=json",
                Map.class
        );
        assertThat(jsonExport.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(jsonExport.getBody().get("id")).isEqualTo(analysisId);

        // Unknown ID returns 404 LOG_ANALYSIS_NOT_FOUND
        ResponseEntity<Map> missing = restTemplate.getForEntity("/api/logs/history/999999", Map.class);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(((Map<String, Object>) missing.getBody().get("error")).get("code"))
                .isEqualTo("LOG_ANALYSIS_NOT_FOUND");
    }

    @Test
    @SuppressWarnings("unchecked")
    void uploadValidationRejectsBadExtensionsEmptyBinaryOversizedAndAcceptsValidLogs() {
        // 415 on disallowed extension
        ResponseEntity<Map> badExt = uploadBytes("malware.exe", "MZtest".getBytes(StandardCharsets.UTF_8));
        assertThat(badExt.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertThat(((Map<String, Object>) badExt.getBody().get("error")).get("code"))
                .isEqualTo("UNSUPPORTED_MEDIA_TYPE");

        // 400 on empty log
        ResponseEntity<Map> emptyLog = uploadBytes("empty.log", "   \n".getBytes(StandardCharsets.UTF_8));
        assertThat(emptyLog.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((Map<String, Object>) emptyLog.getBody().get("error")).get("code"))
                .isEqualTo("EMPTY_FILE");

        // 400 on binary NUL bytes
        ResponseEntity<Map> binaryLog = uploadBytes("fake.log", new byte[] {0x00, 0x01, 0x02, 'E', 'R', 'R'});
        assertThat(binaryLog.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(((Map<String, Object>) binaryLog.getBody().get("error")).get("code"))
                .isEqualTo("BINARY_FILE_REJECTED");

        // 413 on oversized >5MB file
        byte[] oversized = new byte[5 * 1024 * 1024 + 128];
        java.util.Arrays.fill(oversized, (byte) 'A');
        ResponseEntity<Map> tooBig = uploadBytes("huge.log", oversized);
        assertThat(tooBig.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(((Map<String, Object>) tooBig.getBody().get("error")).get("code"))
                .isEqualTo("FILE_TOO_LARGE");

        // Valid .txt upload with path traversal prefix & neutral line -> INFO (not ERROR)
        String sampleText = """
                2026-12-03 22:10:00 | ABAP | INFO | Startup complete
                Unrecognized neutral informational trace note without fault
                2026-12-03 22:11:00 | RFC | ERROR | RFC_COMMUNICATION_FAILURE CPIC return code 020
                """;
        ResponseEntity<Map> okTxt = uploadBytes("../dir/test_trace.txt", sampleText.getBytes(StandardCharsets.UTF_8));
        assertThat(okTxt.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> parsed = okTxt.getBody();
        assertThat(parsed.get("filename")).isEqualTo("test_trace.txt");
        assertThat(parsed.get("provenance")).isEqualTo("USER_UPLOADED_LOG");
        Map<String, Object> counts = (Map<String, Object>) parsed.get("counts");
        assertThat(counts.get("INFO")).isEqualTo(2);
        assertThat(counts.get("ERROR")).isEqualTo(1);

        // Valid .csv upload
        String csvText = """
                Timestamp,Component,Severity,Message
                2026-12-03 22:20:00,SU53,WARNING,Missing authorization object S_TABU_DIS
                """;
        ResponseEntity<Map> okCsv = uploadBytes("auth_audit.csv", csvText.getBytes(StandardCharsets.UTF_8));
        assertThat(okCsv.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Map<String, Object>) okCsv.getBody().get("counts")).get("WARNING")).isEqualTo(1);
        List<Map<String, Object>> csvEntries = (List<Map<String, Object>>) okCsv.getBody().get("entries");
        assertThat(csvEntries.get(0).get("error_code")).isEqualTo("AUTH_CHECK_FAILED");
    }

    @SuppressWarnings("rawtypes")
    private ResponseEntity<Map> uploadBytes(String filename, byte[] bytes) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        body.add("file", resource);
        return restTemplate.postForEntity("/api/logs/upload", new HttpEntity<>(body, headers), Map.class);
    }
}
