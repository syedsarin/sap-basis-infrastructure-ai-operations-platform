package com.sapbasis.ops.controller;

import com.sapbasis.ops.dto.CpuMetricsResponse;
import com.sapbasis.ops.dto.DiskListResponse;
import com.sapbasis.ops.dto.InfrastructureOverviewResponse;
import com.sapbasis.ops.dto.MemoryMetricsResponse;
import com.sapbasis.ops.dto.ProcessListResponse;
import com.sapbasis.ops.dto.WindowsServiceListResponse;
import com.sapbasis.ops.service.WindowsMonitorService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing real Windows infrastructure monitoring endpoints ({@code REAL_WINDOWS_DATA}).
 */
@RestController
@RequestMapping("/api/infrastructure")
@Validated
public class InfrastructureController {

    private final WindowsMonitorService windowsMonitorService;

    public InfrastructureController(WindowsMonitorService windowsMonitorService) {
        this.windowsMonitorService = windowsMonitorService;
    }

    @GetMapping("/overview")
    public ResponseEntity<InfrastructureOverviewResponse> getOverview() {
        return ResponseEntity.ok(windowsMonitorService.getOverview());
    }

    @GetMapping("/cpu")
    public ResponseEntity<CpuMetricsResponse> getCpu(
            @RequestParam(defaultValue = "1H")
            @Pattern(regexp = "1H|6H|24H", message = "range must be one of 1H, 6H, or 24H")
            String range
    ) {
        return ResponseEntity.ok(windowsMonitorService.getCpuMetrics(range));
    }

    @GetMapping("/memory")
    public ResponseEntity<MemoryMetricsResponse> getMemory(
            @RequestParam(defaultValue = "1H")
            @Pattern(regexp = "1H|6H|24H", message = "range must be one of 1H, 6H, or 24H")
            String range
    ) {
        return ResponseEntity.ok(windowsMonitorService.getMemoryMetrics(range));
    }

    @GetMapping("/disk")
    public ResponseEntity<DiskListResponse> getDisk() {
        return ResponseEntity.ok(windowsMonitorService.getDiskMetrics());
    }

    @GetMapping("/processes")
    public ResponseEntity<ProcessListResponse> getProcesses(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit
    ) {
        return ResponseEntity.ok(windowsMonitorService.getRunningProcesses(search, limit));
    }

    @GetMapping("/services")
    public ResponseEntity<WindowsServiceListResponse> getServices(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status
    ) {
        return ResponseEntity.ok(windowsMonitorService.getWindowsServices(search, status));
    }
}
