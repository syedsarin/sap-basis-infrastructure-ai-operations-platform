package com.sapbasis.ops.controller;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests verifying {@code GET /api/health}, root metadata, actuator health, and error handling.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HealthControllerIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTempDatabase(DynamicPropertyRegistry registry) {
        registry.add("app.database.path", () -> tempDir.resolve("health-test.db").toString());
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @SuppressWarnings("unchecked")
    void getApiHealthReturnsConsistentJsonResponse() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo("ok");
        assertThat(body.get("app_name")).isEqualTo("SAP Basis Infrastructure & AI Operations Platform");
        assertThat(body.get("version")).isEqualTo("1.0.0");
        assertThat(body.get("environment")).isEqualTo("development");
        assertThat(body.get("backend_technology")).isEqualTo("Java 17 / Spring Boot 3.3.6");
        assertThat(body.get("java_version")).asString().isNotBlank();
        assertThat(body.get("os")).asString().isNotBlank();
        assertThat(body.get("database")).isEqualTo("connected");
        assertThat(body.get("timestamp")).asString().isNotBlank();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getRootReturnsEndpointMetadata() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("message")).isEqualTo("SAP Basis Infrastructure & AI Operations Platform");
        assertThat(body.get("health_url")).isEqualTo("/api/health");
        assertThat(body.get("actuator_health_url")).isEqualTo("/actuator/health");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getActuatorHealthReturnsUp() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/actuator/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "UP");
    }

    @Test
    @SuppressWarnings("unchecked")
    void unknownPathReturnsConsistentErrorEnvelope() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/does-not-exist", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("timestamp")).asString().isNotBlank();
        Map<String, Object> error = (Map<String, Object>) body.get("error");
        assertThat(error).containsEntry("code", "NOT_FOUND");
        assertThat(error.get("message")).asString().isNotBlank();
    }
}
