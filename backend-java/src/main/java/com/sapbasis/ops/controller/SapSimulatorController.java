package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.BackgroundJobListResponse;
import com.sapbasis.ops.dto.RfcConnectionListResponse;
import com.sapbasis.ops.dto.RfcTestResponse;
import com.sapbasis.ops.dto.SapAlertListResponse;
import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import com.sapbasis.ops.dto.ScenarioSwitchRequest;
import com.sapbasis.ops.dto.WorkProcessListResponse;
import com.sapbasis.ops.service.SapSimulatorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing isolated SAP Environment Simulator endpoints ({@code SIMULATED_DATA}).
 */
@RestController
@RequestMapping("/api/sap/simulator")
@Validated
public class SapSimulatorController {

    private final SapSimulatorService sapSimulatorService;

    public SapSimulatorController(SapSimulatorService sapSimulatorService) {
        this.sapSimulatorService = sapSimulatorService;
    }

    @GetMapping("/overview")
    public ResponseEntity<SapSimulatorOverviewResponse> getOverview() {
        return ResponseEntity.ok(sapSimulatorService.getOverview());
    }

    @PostMapping("/scenario")
    public ResponseEntity<SapSimulatorOverviewResponse> switchScenario(
            @Valid @RequestBody ScenarioSwitchRequest request
    ) {
        return ResponseEntity.ok(sapSimulatorService.switchScenario(request.scenarioId()));
    }

    @GetMapping("/work-processes")
    public ResponseEntity<WorkProcessListResponse> getWorkProcesses(
            @RequestParam(defaultValue = "ALL")
            @Pattern(regexp = "ALL|DIA|BTC|UPD|SPO|ENQ", message = "type must be one of ALL, DIA, BTC, UPD, SPO, ENQ")
            String type,
            @RequestParam(defaultValue = "ALL")
            @Pattern(
                    regexp = "ALL|RUNNING|WAITING|PRIV|ON HOLD",
                    message = "status must be one of ALL, RUNNING, WAITING, PRIV, ON HOLD"
            )
            String status
    ) {
        return ResponseEntity.ok(sapSimulatorService.getWorkProcesses(type, status));
    }

    @GetMapping("/background-jobs")
    public ResponseEntity<BackgroundJobListResponse> getBackgroundJobs(
            @RequestParam(defaultValue = "ALL")
            @Pattern(
                    regexp = "ALL|SCHEDULED|RELEASED|ACTIVE|FINISHED|CANCELLED",
                    message = "status must be one of ALL, SCHEDULED, RELEASED, ACTIVE, FINISHED, CANCELLED"
            )
            String status
    ) {
        return ResponseEntity.ok(sapSimulatorService.getBackgroundJobs(status));
    }

    @GetMapping("/rfc-connections")
    public ResponseEntity<RfcConnectionListResponse> getRfcConnections() {
        return ResponseEntity.ok(sapSimulatorService.getRfcConnections());
    }

    @PostMapping("/rfc-connections/{name}/test")
    public ResponseEntity<RfcTestResponse> testRfcConnection(@PathVariable String name) {
        return ResponseEntity.ok(sapSimulatorService.testRfcConnection(name));
    }

    @GetMapping("/alerts")
    public ResponseEntity<SapAlertListResponse> getAlerts(
            @RequestParam(name = "include_resolved", defaultValue = "false") boolean includeResolved
    ) {
        return ResponseEntity.ok(sapSimulatorService.getAlerts(includeResolved));
    }
}
