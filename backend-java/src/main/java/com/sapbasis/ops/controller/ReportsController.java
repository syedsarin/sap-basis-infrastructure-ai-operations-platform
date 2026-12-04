package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.GenerateReportRequest;
import com.sapbasis.ops.dto.ReportItem;
import com.sapbasis.ops.dto.ReportListResponse;
import com.sapbasis.ops.service.LogAnalyzerService.ExportPayload;
import com.sapbasis.ops.service.ReportsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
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

/**
 * REST controller exposing consolidated operational reports and CSV/JSON downloads.
 */
@RestController
@RequestMapping("/api/reports")
@Validated
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping
    public ResponseEntity<ReportListResponse> listReports(@RequestParam(defaultValue = "ALL") String category) {
        return ResponseEntity.ok(reportsService.listReports(category));
    }

    @PostMapping("/generate")
    public ResponseEntity<ReportItem> generateReport(@Valid @RequestBody GenerateReportRequest request) {
        return ResponseEntity.ok(reportsService.generateReport(request.category()));
    }

    @GetMapping("/{reportId}/export")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String reportId,
            @RequestParam(defaultValue = "csv")
            @Pattern(regexp = "csv|json", message = "format must be 'csv' or 'json'")
            String format
    ) {
        ExportPayload payload = reportsService.exportReport(reportId, format);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename(payload.filename()).build());
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(payload.mediaType()))
                .body(payload.bytes());
    }
}
