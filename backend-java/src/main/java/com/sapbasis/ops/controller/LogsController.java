package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.LogAnalysisResponse;
import com.sapbasis.ops.dto.LogAnalyzeRequest;
import com.sapbasis.ops.dto.LogHistoryListResponse;
import com.sapbasis.ops.dto.LogPresetsResponse;
import com.sapbasis.ops.service.LogAnalyzerService;
import com.sapbasis.ops.service.LogAnalyzerService.ExportPayload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.io.IOException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller exposing SAP Log Analyzer upload, preset/raw analysis, history, and export endpoints.
 */
@RestController
@RequestMapping("/api/logs")
@Validated
public class LogsController {

    private final LogAnalyzerService logAnalyzerService;

    public LogsController(LogAnalyzerService logAnalyzerService) {
        this.logAnalyzerService = logAnalyzerService;
    }

    @GetMapping("/presets")
    public ResponseEntity<LogPresetsResponse> listPresets() {
        return ResponseEntity.ok(logAnalyzerService.getPresets());
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LogAnalysisResponse> uploadLog(@RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(logAnalyzerService.handleLogUpload(file.getOriginalFilename(), file.getBytes()));
    }

    @PostMapping("/analyze")
    public ResponseEntity<LogAnalysisResponse> analyzeLog(@Valid @RequestBody LogAnalyzeRequest request) {
        return ResponseEntity.ok(logAnalyzerService.analyze(request));
    }

    @GetMapping("/history")
    public ResponseEntity<LogHistoryListResponse> getHistory() {
        return ResponseEntity.ok(logAnalyzerService.getHistory());
    }

    @GetMapping("/history/{analysisId}")
    public ResponseEntity<LogAnalysisResponse> getDetail(
            @PathVariable String analysisId,
            @RequestParam(defaultValue = "ALL")
            @Pattern(regexp = "ALL|CRITICAL|ERROR|WARNING|INFO", message = "severity must be ALL, CRITICAL, ERROR, WARNING, or INFO")
            String severity,
            @RequestParam(defaultValue = "") String search
    ) {
        return ResponseEntity.ok(logAnalyzerService.getAnalysisDetail(analysisId, severity, search));
    }

    @GetMapping("/history/{analysisId}/export")
    public ResponseEntity<byte[]> exportAnalysis(
            @PathVariable String analysisId,
            @RequestParam(defaultValue = "csv")
            @Pattern(regexp = "csv|json", message = "format must be 'csv' or 'json'")
            String format
    ) {
        ExportPayload payload = logAnalyzerService.exportAnalysis(analysisId, format);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename(payload.filename()).build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(payload.mediaType()))
                .body(payload.bytes());
    }
}
