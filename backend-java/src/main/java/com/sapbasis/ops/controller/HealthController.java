package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.HealthResponse;
import com.sapbasis.ops.dto.RootResponse;
import com.sapbasis.ops.service.HealthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing root metadata and {@code GET /api/health}.
 */
@RestController
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/")
    public ResponseEntity<RootResponse> getRoot() {
        return ResponseEntity.ok(healthService.getRootInfo());
    }

    @GetMapping("/api/health")
    public ResponseEntity<HealthResponse> getHealth() {
        return ResponseEntity.ok(healthService.getHealth());
    }
}
