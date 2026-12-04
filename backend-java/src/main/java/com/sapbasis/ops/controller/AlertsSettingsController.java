package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.SettingsResponse;
import com.sapbasis.ops.dto.SettingsUpdateRequest;
import com.sapbasis.ops.dto.UnifiedAlertsResponse;
import com.sapbasis.ops.service.AlertService;
import com.sapbasis.ops.service.SettingsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing unified alerts and non-secret application settings endpoints.
 */
@RestController
@RequestMapping("/api")
@Validated
public class AlertsSettingsController {

    private final AlertService alertService;
    private final SettingsService settingsService;

    public AlertsSettingsController(AlertService alertService, SettingsService settingsService) {
        this.alertService = alertService;
        this.settingsService = settingsService;
    }

    @GetMapping("/alerts")
    public ResponseEntity<UnifiedAlertsResponse> getUnifiedAlerts(
            @RequestParam(defaultValue = "ALL")
            @Pattern(regexp = "ALL|REAL_WINDOWS_DATA|SIMULATED_DATA", message = "source must be ALL, REAL_WINDOWS_DATA, or SIMULATED_DATA")
            String source,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit
    ) {
        return ResponseEntity.ok(alertService.getUnifiedAlerts(source, limit));
    }

    @GetMapping("/settings")
    public ResponseEntity<SettingsResponse> getSettings() {
        return ResponseEntity.ok(settingsService.getSettings());
    }

    @PutMapping("/settings")
    public ResponseEntity<SettingsResponse> updateSettings(@Valid @RequestBody SettingsUpdateRequest request) {
        return ResponseEntity.ok(settingsService.updateSettings(request));
    }
}
