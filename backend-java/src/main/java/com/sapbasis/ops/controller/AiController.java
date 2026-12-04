package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.AiCasesResponse;
import com.sapbasis.ops.dto.AiTroubleshootRequest;
import com.sapbasis.ops.dto.AiTroubleshootResponse;
import com.sapbasis.ops.service.AiTroubleshooterService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing AI Troubleshooting sample cases and diagnostic advisories.
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiTroubleshooterService aiTroubleshooterService;

    public AiController(AiTroubleshooterService aiTroubleshooterService) {
        this.aiTroubleshooterService = aiTroubleshooterService;
    }

    @GetMapping("/cases")
    public ResponseEntity<AiCasesResponse> getCases() {
        return ResponseEntity.ok(aiTroubleshooterService.listSampleCases());
    }

    @PostMapping("/troubleshoot")
    public ResponseEntity<AiTroubleshootResponse> troubleshoot(@Valid @RequestBody AiTroubleshootRequest request) {
        return ResponseEntity.ok(aiTroubleshooterService.troubleshootError(request.errorText(), request.context()));
    }
}
