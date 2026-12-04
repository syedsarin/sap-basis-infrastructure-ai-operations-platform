package com.sapbasis.ops.service;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.AutomationHistoryEntity;
import com.sapbasis.ops.dto.AutomationExecutionRecord;
import com.sapbasis.ops.dto.AutomationHistoryListResponse;
import com.sapbasis.ops.dto.AutomationScriptItem;
import com.sapbasis.ops.dto.AutomationScriptsResponse;
import com.sapbasis.ops.dto.CpuMetricsResponse;
import com.sapbasis.ops.dto.DetectedIssueItem;
import com.sapbasis.ops.dto.DiskVolumeItem;
import com.sapbasis.ops.dto.InfrastructureOverviewResponse;
import com.sapbasis.ops.dto.LogAnalysisResponse;
import com.sapbasis.ops.dto.MemoryMetricsResponse;
import com.sapbasis.ops.dto.ProcessItem;
import com.sapbasis.ops.dto.ProcessListResponse;
import com.sapbasis.ops.dto.WindowsServiceItem;
import com.sapbasis.ops.dto.WindowsServiceListResponse;
import com.sapbasis.ops.exception.AppException;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.AutomationHistoryRepository;
import com.sapbasis.ops.security.ScriptAllowlistValidator;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Safe allowlisted Automation Center service ({@code SCR-01}..{@code SCR-04}).
 * Strictly prohibits arbitrary shell commands and runs registered Java handlers under timeout protection.
 */
@Service
public class AutomationService {

    private static final DateTimeFormatter EXECUTED_AT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final Map<String, ScriptMetadata> registry;
    private final AppProperties appProperties;
    private final ScriptAllowlistValidator allowlistValidator;
    private final WindowsMonitorService windowsMonitorService;
    private final LogAnalyzerService logAnalyzerService;
    private final ApplicationSettingsRepository settingsRepository;
    private final AutomationHistoryRepository automationHistoryRepository;
    private final ExecutorService executionPool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "automation-worker");
        t.setDaemon(true);
        return t;
    });

    public AutomationService(
            AppProperties appProperties,
            ScriptAllowlistValidator allowlistValidator,
            WindowsMonitorService windowsMonitorService,
            LogAnalyzerService logAnalyzerService,
            ApplicationSettingsRepository settingsRepository,
            AutomationHistoryRepository automationHistoryRepository
    ) {
        this.appProperties = appProperties;
        this.allowlistValidator = allowlistValidator;
        this.windowsMonitorService = windowsMonitorService;
        this.logAnalyzerService = logAnalyzerService;
        this.settingsRepository = settingsRepository;
        this.automationHistoryRepository = automationHistoryRepository;
        this.registry = createRegistry();
    }

    @PreDestroy
    public void shutdownExecutor() {
        executionPool.shutdownNow();
    }

    @Transactional(readOnly = true)
    public AutomationScriptsResponse listScripts() {
        List<AutomationHistoryEntity> historyRows =
                automationHistoryRepository.findAllByOrderByExecutedAtDescIdDesc(PageRequest.of(0, 100));
        Map<String, AutomationHistoryEntity> latestById = new LinkedHashMap<>();
        for (AutomationHistoryEntity row : historyRows) {
            latestById.putIfAbsent(row.getScriptId(), row);
        }

        List<AutomationScriptItem> items = new ArrayList<>();
        for (ScriptMetadata meta : registry.values()) {
            AutomationHistoryEntity latest = latestById.get(meta.id());
            items.add(new AutomationScriptItem(
                    meta.id(),
                    meta.name(),
                    meta.target(),
                    meta.sourceType(),
                    meta.provenance(),
                    latest != null ? EXECUTED_AT_FORMATTER.format(latest.getExecutedAt()) : "Not run yet",
                    latest != null ? latest.getStatus() : "Ready",
                    meta.description(),
                    latest != null ? latest.getOutput() : "No execution output recorded yet. Click 'Execute' to run.",
                    meta.supportsPreset()
            ));
        }
        return new AutomationScriptsResponse(List.copyOf(items));
    }

    /**
     * Validate script ID against the strict allowlist, run bounded by timeout, and persist history.
     * Intentionally not {@code @Transactional} on the outer wrapper so the worker thread cannot deadlock
     * on SQLite's single-connection Hikari pool.
     */
    public AutomationExecutionRecord executeScript(String scriptId, String presetId) {
        String validatedId = allowlistValidator.validateScriptId(scriptId, registry.keySet());
        ScriptMetadata meta = registry.get(validatedId);
        long timeoutSeconds = Math.max(1L, appProperties.getAutomation().getTimeoutSeconds());

        long startedNanos = System.nanoTime();
        String status;
        String summary;
        String output;
        Map<String, Object> resultData = null;
        String errorMessage = null;

        CompletableFuture<ScriptOutcome> future = CompletableFuture.supplyAsync(
                () -> runAllowlistedHandler(validatedId, presetId),
                executionPool
        );

        try {
            ScriptOutcome outcome = future.get(timeoutSeconds, TimeUnit.SECONDS);
            status = outcome.status();
            summary = outcome.summary();
            output = outcome.output();
            resultData = outcome.resultData();
        } catch (TimeoutException ex) {
            future.cancel(true);
            status = "Failed";
            errorMessage = "Script execution timed out after " + timeoutSeconds + "s.";
            summary = "Execution failed safely: " + errorMessage;
            output = "[" + utcNowStr() + "] ERROR: " + validatedId + " failed safely: " + errorMessage;
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof AppException appEx) {
                throw appEx;
            }
            status = "Failed";
            errorMessage = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
            summary = "Execution failed safely: " + errorMessage;
            output = "[" + utcNowStr() + "] ERROR: " + validatedId + " failed safely: " + errorMessage;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            status = "Failed";
            errorMessage = "Execution interrupted.";
            summary = "Execution failed safely: " + errorMessage;
            output = "[" + utcNowStr() + "] ERROR: " + validatedId + " failed safely: " + errorMessage;
        }

        double durationSeconds = Math.round(((System.nanoTime() - startedNanos) / 1_000_000_000.0) * 1000.0) / 1000.0;

        AutomationHistoryEntity entity = new AutomationHistoryEntity();
        entity.setScriptId(validatedId);
        entity.setScriptName(meta.name());
        entity.setSourceType(meta.provenance());
        entity.setStatus(status);
        entity.setDurationSeconds(durationSeconds);
        entity.setOutput(output);
        entity.setErrorMessage(errorMessage);
        entity.setExecutedAt(Instant.now());

        AutomationHistoryEntity saved = automationHistoryRepository.save(entity);
        return new AutomationExecutionRecord(
                String.valueOf(saved.getId()),
                saved.getScriptId(),
                saved.getScriptName(),
                saved.getSourceType(),
                meta.provenance(),
                saved.getStatus(),
                saved.getDurationSeconds(),
                summary,
                saved.getOutput(),
                resultData,
                saved.getErrorMessage(),
                EXECUTED_AT_FORMATTER.format(saved.getExecutedAt())
        );
    }

    @Transactional(readOnly = true)
    public AutomationHistoryListResponse getHistory(int limit) {
        int clamped = Math.max(1, Math.min(100, limit));
        List<AutomationHistoryEntity> rows =
                automationHistoryRepository.findAllByOrderByExecutedAtDescIdDesc(PageRequest.of(0, clamped));

        List<AutomationExecutionRecord> items = rows.stream()
                .map(row -> {
                    String provenance = ("simulated".equals(row.getSourceType()) || "SIMULATED_DATA".equals(row.getSourceType()))
                            ? "SIMULATED_DATA"
                            : "REAL_WINDOWS_DATA";
                    String lastLine = "";
                    if (row.getOutput() != null && !row.getOutput().isEmpty()) {
                        String[] lines = row.getOutput().split("\\R");
                        lastLine = lines.length > 0 ? lines[lines.length - 1] : "";
                    }
                    return new AutomationExecutionRecord(
                            String.valueOf(row.getId()),
                            row.getScriptId(),
                            row.getScriptName(),
                            row.getSourceType(),
                            provenance,
                            row.getStatus(),
                            row.getDurationSeconds(),
                            lastLine,
                            row.getOutput(),
                            null,
                            row.getErrorMessage(),
                            EXECUTED_AT_FORMATTER.format(row.getExecutedAt())
                    );
                })
                .toList();
        return new AutomationHistoryListResponse(items);
    }

    protected ScriptOutcome runAllowlistedHandler(String validatedId, String presetId) {
        return switch (validatedId) {
            case "SCR-01" -> runScr01HealthCheck();
            case "SCR-02" -> runScr02ResourceMonitoring();
            case "SCR-03" -> runScr03ProcessAndServiceMonitoring();
            case "SCR-04" -> runScr04SapLogAnalysis(presetId);
            default -> throw new AppException(HttpStatus.BAD_REQUEST, "DISALLOWED_SCRIPT_ID", "Unknown script ID.");
        };
    }

    private ScriptOutcome runScr01HealthCheck() {
        InfrastructureOverviewResponse ov = windowsMonitorService.getOverview();
        List<DiskVolumeItem> disks = windowsMonitorService.getDiskMetrics().disks();
        ApplicationSettingsEntity cfg = settingsRepository.findById(1).orElseGet(ApplicationSettingsEntity::new);

        List<String> warnings = new ArrayList<>();
        List<String> criticals = new ArrayList<>();
        evalThreshold("CPU", ov.cpuPercent(), cfg.getCpuWarnThreshold(), warnings, criticals);
        evalThreshold("RAM", ov.memoryPercent(), cfg.getRamWarnThreshold(), warnings, criticals);
        for (DiskVolumeItem disk : disks) {
            evalThreshold("Disk " + disk.mount(), disk.percent(), cfg.getDiskWarnThreshold(), warnings, criticals);
        }

        String healthState = !criticals.isEmpty() ? "Critical" : !warnings.isEmpty() ? "Warning" : "Healthy";
        String execStatus = (!criticals.isEmpty() || !warnings.isEmpty()) ? "Warning" : "Success";
        String ts = utcNowStr();

        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "[%s] PROVENANCE: REAL WINDOWS DATA (Host: %s, %s)", ts, ov.hostname(), ov.osName()));
        lines.add(String.format(Locale.ROOT, "[%s] CPU: %.1f%% (%dC/%dT) | Threshold: %d%%",
                ts, ov.cpuPercent(), ov.cpuCoresPhysical(), ov.cpuCoresLogical(), cfg.getCpuWarnThreshold()));
        lines.add(String.format(Locale.ROOT, "[%s] RAM: %.2f/%.2f GB (%.1f%%) | Threshold: %d%%",
                ts, ov.memoryUsedGb(), ov.memoryTotalGb(), ov.memoryPercent(), cfg.getRamWarnThreshold()));
        lines.add(String.format(Locale.ROOT, "[%s] UPTIME: %s (Boot: %s)", ts, ov.uptimeFormatted(), ov.bootTime()));
        for (DiskVolumeItem d : disks) {
            lines.add(String.format(Locale.ROOT, "[%s] DISK %s: %.1f/%.1f GB (%.1f%% used, %.1f GB free)",
                    ts, d.mount(), d.usedGb(), d.totalGb(), d.percent(), d.freeGb()));
        }
        if (!criticals.isEmpty()) {
            lines.add("[" + ts + "] CRITICAL: " + String.join("; ", criticals));
        }
        if (!warnings.isEmpty()) {
            lines.add("[" + ts + "] WARNINGS: " + String.join("; ", warnings));
        }
        if (criticals.isEmpty() && warnings.isEmpty()) {
            lines.add("[" + ts + "] HEALTH: All monitored CPU, RAM, and Disk thresholds are within normal limits.");
        }

        String summary = String.format(
                Locale.ROOT,
                "Health=%s: CPU %.1f%%, RAM %.1f%%, %d warning(s), %d critical condition(s).",
                healthState, ov.cpuPercent(), ov.memoryPercent(), warnings.size(), criticals.size()
        );

        Map<String, Object> resultData = new LinkedHashMap<>();
        resultData.put("provenance", "REAL_WINDOWS_DATA");
        resultData.put("health_status", healthState);
        resultData.put("hostname", ov.hostname());
        resultData.put("cpu_percent", ov.cpuPercent());
        resultData.put("memory_percent", ov.memoryPercent());
        resultData.put("disks", disks);
        resultData.put("warnings", warnings);
        resultData.put("criticals", criticals);
        return new ScriptOutcome(execStatus, summary, String.join("\n", lines), resultData);
    }

    private ScriptOutcome runScr02ResourceMonitoring() {
        CpuMetricsResponse cpu = windowsMonitorService.getCpuMetrics("1H");
        MemoryMetricsResponse mem = windowsMonitorService.getMemoryMetrics("1H");
        List<DiskVolumeItem> disks = windowsMonitorService.getDiskMetrics().disks();
        ApplicationSettingsEntity cfg = settingsRepository.findById(1).orElseGet(ApplicationSettingsEntity::new);

        List<String> breaches = new ArrayList<>();
        if (cpu.currentPercent() >= cfg.getCpuWarnThreshold()) {
            breaches.add(String.format(Locale.ROOT, "CPU %.1f%% >= %d%%", cpu.currentPercent(), cfg.getCpuWarnThreshold()));
        }
        if (mem.percent() >= cfg.getRamWarnThreshold()) {
            breaches.add(String.format(Locale.ROOT, "RAM %.1f%% >= %d%%", mem.percent(), cfg.getRamWarnThreshold()));
        }
        for (DiskVolumeItem d : disks) {
            if (d.percent() >= cfg.getDiskWarnThreshold()) {
                breaches.add(String.format(Locale.ROOT, "Disk %s %.1f%% >= %d%%", d.mount(), d.percent(), cfg.getDiskWarnThreshold()));
            }
        }

        String execStatus = breaches.isEmpty() ? "Success" : "Warning";
        String ts = utcNowStr();
        List<String> lines = new ArrayList<>();
        lines.add("[" + ts + "] PROVENANCE: REAL WINDOWS DATA");
        lines.add(String.format(Locale.ROOT, "[%s] CPU: %.1f%% | Per-core: %s", ts, cpu.currentPercent(), cpu.perCorePercent()));
        lines.add(String.format(Locale.ROOT, "[%s] RAM: %.2f GB used / %.2f GB total (%.1f%%, %.2f GB available)",
                ts, mem.usedGb(), mem.totalGb(), mem.percent(), mem.availableGb()));
        lines.add(String.format(Locale.ROOT, "[%s] THRESHOLDS: CPU=%d%%, RAM=%d%%, Disk=%d%%",
                ts, cfg.getCpuWarnThreshold(), cfg.getRamWarnThreshold(), cfg.getDiskWarnThreshold()));
        for (DiskVolumeItem d : disks) {
            lines.add(String.format(Locale.ROOT, "[%s] VOLUME %s: %.1f%% used (%.1f GB free)", ts, d.mount(), d.percent(), d.freeGb()));
        }
        lines.add("[" + ts + "] RESULT: " + breaches.size() + " threshold breach(es)"
                + (breaches.isEmpty() ? " (all normal)" : " -> " + String.join(", ", breaches)));

        String summary = String.format(Locale.ROOT, "CPU %.1f%%, RAM %.1f%%, %d disk(s) checked; %d threshold breach(es).",
                cpu.currentPercent(), mem.percent(), disks.size(), breaches.size());

        Map<String, Object> thresholds = new LinkedHashMap<>();
        thresholds.put("cpu_warn_threshold", cfg.getCpuWarnThreshold());
        thresholds.put("ram_warn_threshold", cfg.getRamWarnThreshold());
        thresholds.put("disk_warn_threshold", cfg.getDiskWarnThreshold());

        Map<String, Object> resultData = new LinkedHashMap<>();
        resultData.put("provenance", "REAL_WINDOWS_DATA");
        resultData.put("cpu", cpu);
        resultData.put("memory", mem);
        resultData.put("disks", disks);
        resultData.put("thresholds", thresholds);
        resultData.put("breaches", breaches);
        return new ScriptOutcome(execStatus, summary, String.join("\n", lines), resultData);
    }

    private ScriptOutcome runScr03ProcessAndServiceMonitoring() {
        ProcessListResponse procRes = windowsMonitorService.getRunningProcesses("", 15);
        WindowsServiceListResponse srvRes = windowsMonitorService.getWindowsServices("", "");

        List<WindowsServiceItem> services = srvRes.services();
        int runningSrvs = (int) services.stream().filter(s -> "Running".equals(s.status())).count();
        int stoppedSrvs = services.size() - runningSrvs;
        List<ProcessItem> topProcs = procRes.processes().stream().limit(5).toList();

        String ts = utcNowStr();
        List<String> lines = new ArrayList<>();
        lines.add("[" + ts + "] PROVENANCE: REAL WINDOWS DATA");
        lines.add("[" + ts + "] PROCESSES: Top " + procRes.processes().size() + " accessible running processes collected.");
        for (ProcessItem p : topProcs) {
            lines.add(String.format(Locale.ROOT, "[%s]   PID %d | %s | RAM: %.1f MB | Status: %s",
                    ts, p.pid(), p.name(), p.memoryMb(), p.status()));
        }

        if (!srvRes.supported()) {
            lines.add("[" + ts + "] SERVICES: Not supported on current OS (" + srvRes.note() + ").");
        } else {
            lines.add(String.format(Locale.ROOT, "[%s] SERVICES: %d total (%d Running, %d Stopped/Other)",
                    ts, srvRes.totalCount(), runningSrvs, stoppedSrvs));
            if (srvRes.note() != null && !srvRes.note().isBlank()) {
                lines.add("[" + ts + "] NOTE: " + srvRes.note());
            }
        }

        String execStatus = (srvRes.note() != null && !srvRes.note().isBlank()) ? "Warning" : "Success";
        String summary = String.format(Locale.ROOT, "Captured %d processes and %d services (%d Running, %d Stopped).",
                procRes.processes().size(), srvRes.totalCount(), runningSrvs, stoppedSrvs);

        Map<String, Object> resultData = new LinkedHashMap<>();
        resultData.put("provenance", "REAL_WINDOWS_DATA");
        resultData.put("process_count", procRes.totalCount());
        resultData.put("top_processes", topProcs);
        resultData.put("service_supported", srvRes.supported());
        resultData.put("service_total", srvRes.totalCount());
        resultData.put("services_running", runningSrvs);
        resultData.put("services_stopped", stoppedSrvs);
        resultData.put("service_note", srvRes.note());
        return new ScriptOutcome(execStatus, summary, String.join("\n", lines), resultData);
    }

    private ScriptOutcome runScr04SapLogAnalysis(String presetId) {
        String selectedPreset = (presetId == null || presetId.isBlank()) ? "dev_w0" : presetId.trim();
        if (!logAnalyzerService.hasPreset(selectedPreset)) {
            throw new AppException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PRESET_ID",
                    "Unknown built-in sample log preset '" + selectedPreset + "'."
            );
        }

        LogAnalysisResponse analysis = logAnalyzerService.analyzePreset(selectedPreset);
        var counts = analysis.counts();
        String ts = utcNowStr();
        List<String> lines = new ArrayList<>();
        lines.add("[" + ts + "] PROVENANCE: SIMULATED DATA (Built-in sample SAP log preset '" + selectedPreset + "')");
        lines.add("[" + ts + "] FILE: " + analysis.filename() + " (" + analysis.logCategory() + ")");
        lines.add("[" + ts + "] SUMMARY: " + analysis.summary());
        lines.add(String.format(Locale.ROOT, "[%s] SEVERITY COUNTS: CRITICAL=%d | ERROR=%d | WARNING=%d | INFO=%d",
                ts, counts.critical(), counts.error(), counts.warning(), counts.info()));
        for (DetectedIssueItem issue : analysis.mainIssues()) {
            lines.add(String.format(Locale.ROOT, "[%s] DETECTED ISSUE: [%s] %s (%s) x%d",
                    ts, issue.severity(), issue.patternCategory(), issue.errorCode(), issue.occurrences()));
        }
        lines.add("[" + ts + "] PERSISTED: Saved to SQLite log_analyses ID #" + analysis.id() + ".");

        String execStatus = (counts.critical() + counts.error()) > 0 ? "Warning" : "Success";
        String summary = String.format(Locale.ROOT, "[SIMULATED DATA] Analyzed %s: %d CRITICAL, %d ERROR, %d WARNING.",
                analysis.filename(), counts.critical(), counts.error(), counts.warning());

        Map<String, Object> resultData = new LinkedHashMap<>();
        resultData.put("provenance", "SIMULATED_DATA");
        resultData.put("analysis_id", analysis.id());
        resultData.put("filename", analysis.filename());
        resultData.put("counts", counts);
        resultData.put("main_issues", analysis.mainIssues());
        resultData.put("summary", analysis.summary());
        return new ScriptOutcome(execStatus, summary, String.join("\n", lines), resultData);
    }

    private void evalThreshold(String label, double val, int warnThresh, List<String> warnings, List<String> criticals) {
        int critThresh = Math.min(98, warnThresh + 12);
        if (val >= critThresh) {
            criticals.add(String.format(Locale.ROOT, "%s at %.1f%% (critical >= %d%%)", label, val, critThresh));
        } else if (val >= warnThresh) {
            warnings.add(String.format(Locale.ROOT, "%s at %.1f%% (warning >= %d%%)", label, val, warnThresh));
        }
    }

    private String utcNowStr() {
        return EXECUTED_AT_FORMATTER.format(Instant.now());
    }

    private static Map<String, ScriptMetadata> createRegistry() {
        Map<String, ScriptMetadata> map = new LinkedHashMap<>();
        map.put("SCR-01", new ScriptMetadata(
                "SCR-01",
                "Windows Infrastructure Health Check",
                "Local Windows 11 Host (Allowlisted)",
                "local",
                "REAL_WINDOWS_DATA",
                false,
                "Reads live CPU, RAM, and disk utilization via OSHI, checks ApplicationSettings thresholds, and flags warning/critical conditions."
        ));
        map.put("SCR-02", new ScriptMetadata(
                "SCR-02",
                "Windows Resource Monitoring",
                "Local Windows CPU, RAM & Disk (Allowlisted)",
                "local",
                "REAL_WINDOWS_DATA",
                false,
                "Collects live CPU, per-core load, memory, and volume capacity metrics and compares them against configured warning thresholds."
        ));
        map.put("SCR-03", new ScriptMetadata(
                "SCR-03",
                "Windows Process and Service Monitoring",
                "Windows OS Processes & Services (Allowlisted)",
                "local",
                "REAL_WINDOWS_DATA",
                false,
                "Collects top running processes and enumerates Windows OS service states while handling restricted OS access gracefully."
        ));
        map.put("SCR-04", new ScriptMetadata(
                "SCR-04",
                "SAP Log Analysis (Sample Preset)",
                "Bundled sample_logs/ (SIMULATED DATA)",
                "simulated",
                "SIMULATED_DATA",
                true,
                "Analyzes a built-in simulated SAP sample log preset using LogAnalyzerService and persists findings to SQLite."
        ));
        return Map.copyOf(map);
    }

    private record ScriptMetadata(
            String id,
            String name,
            String target,
            String sourceType,
            String provenance,
            boolean supportsPreset,
            String description
    ) {
    }

    public record ScriptOutcome(
            String status,
            String summary,
            String output,
            Map<String, Object> resultData
    ) {
    }
}
