package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.AutomationExecuteRequest;
import com.sapbasis.ops.dto.AutomationExecutionRecord;
import com.sapbasis.ops.dto.AutomationHistoryListResponse;
import com.sapbasis.ops.dto.AutomationScriptsResponse;
import com.sapbasis.ops.service.AutomationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing allowlisted Automation Center scripts and execution history.
 */
@RestController
@RequestMapping("/api/automation")
@Validated
public class AutomationController {

    private final AutomationService automationService;

    public AutomationController(AutomationService automationService) {
        this.automationService = automationService;
    }

    @GetMapping("/scripts")
    public ResponseEntity<AutomationScriptsResponse> getScripts() {
        return ResponseEntity.ok(automationService.listScripts());
    }

    @PostMapping("/execute")
    public ResponseEntity<AutomationExecutionRecord> execute(@Valid @RequestBody AutomationExecuteRequest request) {
        return ResponseEntity.ok(automationService.executeScript(request.scriptId(), request.presetId()));
    }

    @GetMapping("/history")
    public ResponseEntity<AutomationHistoryListResponse> getHistory(
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit
    ) {
        return ResponseEntity.ok(automationService.getHistory(limit));
    }
}
