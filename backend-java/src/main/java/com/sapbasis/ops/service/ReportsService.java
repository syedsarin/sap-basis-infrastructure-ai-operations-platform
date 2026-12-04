package com.sapbasis.ops.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.AutomationHistoryEntity;
import com.sapbasis.ops.domain.BackgroundJobHistoryEntity;
import com.sapbasis.ops.domain.LogAnalysisEntity;
import com.sapbasis.ops.domain.SystemMetricEntity;
import com.sapbasis.ops.dto.ReportItem;
import com.sapbasis.ops.dto.ReportListResponse;
import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import com.sapbasis.ops.exception.AppException;
import com.sapbasis.ops.repository.AlertRepository;
import com.sapbasis.ops.repository.AutomationHistoryRepository;
import com.sapbasis.ops.repository.BackgroundJobHistoryRepository;
import com.sapbasis.ops.repository.LogAnalysisRepository;
import com.sapbasis.ops.repository.SystemMetricRepository;
import com.sapbasis.ops.service.LogAnalyzerService.ExportPayload;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consolidated Reports service aggregating SQLite telemetry, SAP simulation, log analysis,
 * AI advisory digests, alerts, and automation audit trails into JSON and CSV exports.
 */
@Service
public class ReportsService {

    public static final List<String> REPORT_CATEGORIES = List.of(
            "Windows Infrastructure Report",
            "SAP Environment Report",
            "SAP Log Analysis Report",
            "AI Troubleshooting Report",
            "Alerts Report",
            "Automation Execution Report"
    );

    private static final DateTimeFormatter REPORT_TS_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter ID_STAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final SystemMetricRepository systemMetricRepository;
    private final BackgroundJobHistoryRepository backgroundJobHistoryRepository;
    private final LogAnalysisRepository logAnalysisRepository;
    private final AlertRepository alertRepository;
    private final AutomationHistoryRepository automationHistoryRepository;
    private final SapProvider sapProvider;
    private final AiTroubleshooterService aiTroubleshooterService;
    private final ObjectMapper objectMapper;
    private final Map<String, String> customReportIds = new ConcurrentHashMap<>();

    public ReportsService(
            SystemMetricRepository systemMetricRepository,
            BackgroundJobHistoryRepository backgroundJobHistoryRepository,
            LogAnalysisRepository logAnalysisRepository,
            AlertRepository alertRepository,
            AutomationHistoryRepository automationHistoryRepository,
            SapProvider sapProvider,
            AiTroubleshooterService aiTroubleshooterService,
            ObjectMapper objectMapper
    ) {
        this.systemMetricRepository = systemMetricRepository;
        this.backgroundJobHistoryRepository = backgroundJobHistoryRepository;
        this.logAnalysisRepository = logAnalysisRepository;
        this.alertRepository = alertRepository;
        this.automationHistoryRepository = automationHistoryRepository;
        this.sapProvider = sapProvider;
        this.aiTroubleshooterService = aiTroubleshooterService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ReportListResponse listReports(String category) {
        List<ReportItem> reports = new ArrayList<>();
        for (Map.Entry<String, String> custom : customReportIds.entrySet()) {
            reports.add(0, buildReport(custom.getValue(), custom.getKey()));
        }
        for (String cat : REPORT_CATEGORIES) {
            reports.add(buildReport(cat, null));
        }

        if (category == null || category.isBlank() || "ALL".equalsIgnoreCase(category.trim())) {
            return new ReportListResponse(List.copyOf(reports));
        }
        String target = category.trim();
        return new ReportListResponse(reports.stream().filter(r -> target.equals(r.category())).toList());
    }

    @Transactional
    public ReportItem generateReport(String category) {
        if (!REPORT_CATEGORIES.contains(category)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "UNKNOWN_REPORT_CATEGORY", "Unsupported report category '" + category + "'.");
        }
        String firstWord = category.split("\\s+")[0].toUpperCase(Locale.ROOT);
        String prefix = firstWord.length() > 4 ? firstWord.substring(0, 4) : firstWord;
        String reportId = "RPT-" + prefix + "-" + ID_STAMP_FORMATTER.format(Instant.now());
        customReportIds.put(reportId, category);
        return buildReport(category, reportId);
    }

    @Transactional
    public ExportPayload exportReport(String reportId, String format) {
        ReportItem report = findReport(reportId);
        String fmt = format == null ? "csv" : format.trim().toLowerCase(Locale.ROOT);

        if ("json".equals(fmt)) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("report_id", report.id());
            payload.put("report_name", report.title());
            payload.put("category", report.category());
            payload.put("data_source", report.provenance());
            payload.put("generated_at", report.date());
            payload.put("record_count", report.recordCount());
            payload.put("summary", report.summary());
            payload.put("records", report.records());
            try {
                byte[] bytes = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(payload);
                return new ExportPayload(bytes, "application/json", reportId + ".json");
            } catch (JsonProcessingException ex) {
                throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "EXPORT_FAILED", "Failed to serialize report JSON.");
            }
        }

        if ("csv".equals(fmt)) {
            StringWriter sw = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT)) {
                printer.printRecord("Report ID", "Report Name", "Category", "Data Source / Provenance", "Generated At", "Record Count", "Summary");
                printer.printRecord(
                        report.id(),
                        report.title(),
                        report.category(),
                        report.provenance(),
                        report.date(),
                        report.recordCount(),
                        report.summary()
                );
                printer.println();
                List<Map<String, Object>> records = report.records();
                if (!records.isEmpty()) {
                    List<String> headers = new ArrayList<>(records.get(0).keySet());
                    printer.printRecord(headers);
                    for (Map<String, Object> row : records) {
                        List<Object> values = new ArrayList<>(headers.size());
                        for (String h : headers) {
                            Object val = row.get(h);
                            values.add(val != null ? val : "");
                        }
                        printer.printRecord(values);
                    }
                } else {
                    printer.printRecord("Notice");
                    printer.printRecord("No persisted records exist in SQLite yet for this category.");
                }
            } catch (IOException ex) {
                throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "EXPORT_FAILED", "Failed to generate report CSV.");
            }
            return new ExportPayload(sw.toString().getBytes(StandardCharsets.UTF_8), "text/csv", reportId + ".csv");
        }

        throw new AppException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_EXPORT_FORMAT", "Format must be 'csv' or 'json'.");
    }

    private ReportItem findReport(String reportId) {
        if (customReportIds.containsKey(reportId)) {
            return buildReport(customReportIds.get(reportId), reportId);
        }
        for (String cat : REPORT_CATEGORIES) {
            ReportItem rep = buildReport(cat, null);
            if (rep.id().equals(reportId)) {
                return rep;
            }
        }
        throw new AppException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", "Report '" + reportId + "' not found.");
    }

    private ReportItem buildReport(String category, String overrideId) {
        String ts = REPORT_TS_FORMATTER.format(Instant.now());
        return switch (category) {
            case "Windows Infrastructure Report" -> buildWindowsReport(category, overrideId, ts);
            case "SAP Environment Report" -> buildSapEnvironmentReport(category, overrideId, ts);
            case "SAP Log Analysis Report" -> buildSapLogReport(category, overrideId, ts);
            case "AI Troubleshooting Report" -> buildAiReport(category, overrideId, ts);
            case "Alerts Report" -> buildAlertsReport(category, overrideId, ts);
            case "Automation Execution Report" -> buildAutomationReport(category, overrideId, ts);
            default -> throw new AppException(HttpStatus.BAD_REQUEST, "UNKNOWN_REPORT_CATEGORY", "Unsupported report category '" + category + "'.");
        };
    }

    private ReportItem buildWindowsReport(String category, String overrideId, String ts) {
        List<SystemMetricEntity> metrics = systemMetricRepository.findAllByOrderByRecordedAtDesc(PageRequest.of(0, 50));
        List<Map<String, Object>> records = new ArrayList<>(metrics.size());
        double cpuSum = 0.0;
        double ramSum = 0.0;

        for (SystemMetricEntity m : metrics) {
            cpuSum += m.getCpuPercent();
            ramSum += m.getMemoryPercent();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("hostname", m.getHostname());
            row.put("cpu_percent", m.getCpuPercent());
            row.put("memory_percent", m.getMemoryPercent());
            row.put("memory_used_gb", m.getMemoryUsedGb());
            row.put("memory_total_gb", m.getMemoryTotalGb());
            row.put("disk_percent", m.getDiskPercent());
            row.put("disk_free_gb", m.getDiskFreeGb());
            row.put("uptime_seconds", m.getUptimeSeconds());
            row.put("recorded_at", REPORT_TS_FORMATTER.format(m.getRecordedAt()));
            records.add(row);
        }

        String summary = !records.isEmpty()
                ? String.format(Locale.ROOT, "%d persisted Windows telemetry snapshot(s); Avg CPU %.1f%%, Avg RAM %.1f%%.",
                records.size(), cpuSum / records.size(), ramSum / records.size())
                : "0 persisted Windows telemetry snapshots yet. Visit Infrastructure Monitoring or run SCR-01 to record metrics.";

        return new ReportItem(
                overrideId != null ? overrideId : "RPT-WIN-INFRA",
                "Windows Infrastructure Utilization Report",
                category,
                "local",
                "REAL_WINDOWS_DATA",
                ts,
                records.size(),
                summary,
                records,
                "Ready"
        );
    }

    private ReportItem buildSapEnvironmentReport(String category, String overrideId, String ts) {
        SapSimulatorOverviewResponse ov = sapProvider.getOverview();
        List<BackgroundJobHistoryEntity> jobs = backgroundJobHistoryRepository.findAllByOrderByIdAsc();
        List<Map<String, Object>> records = new ArrayList<>(jobs.size());
        for (BackgroundJobHistoryEntity j : jobs) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("job_id", j.getJobId());
            row.put("job_name", j.getJobName());
            row.put("status", j.getStatus());
            row.put("start_condition", j.getStartCondition());
            row.put("scheduled_start", j.getScheduledStart() != null ? j.getScheduledStart() : j.getStartTime());
            row.put("duration", j.getDuration());
            row.put("initiator", j.getInitiator());
            row.put("is_simulated", Boolean.TRUE.equals(j.getSimulated()));
            records.add(row);
        }

        String summary = String.format(
                Locale.ROOT,
                "[SIMULATED DATA] Scenario '%s' (SID %s): Status=%s, Active WPs=%s, RFC=%s, %d job record(s).",
                ov.name(), ov.sid(), ov.systemStatus(), ov.activeWPs(), ov.rfcStatus(), records.size()
        );

        return new ReportItem(
                overrideId != null ? overrideId : "RPT-SAP-ENV",
                "SAP S/4HANA Simulated Environment & SM37 Report",
                category,
                "simulated",
                "SIMULATED_DATA",
                ts,
                records.size(),
                summary,
                records,
                "Ready"
        );
    }

    private ReportItem buildSapLogReport(String category, String overrideId, String ts) {
        List<LogAnalysisEntity> analyses = logAnalysisRepository.findAllByOrderByAnalyzedAtDescIdDesc(PageRequest.of(0, 50));
        List<Map<String, Object>> records = new ArrayList<>(analyses.size());
        int totalCrit = 0;
        int totalErr = 0;
        for (LogAnalysisEntity a : analyses) {
            totalCrit += a.getCriticalCount();
            totalErr += a.getErrorCount();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", a.getId());
            row.put("filename", a.getFilename());
            row.put("log_category", a.getLogCategory());
            row.put("provenance", a.getProvenance());
            row.put("total_lines", a.getTotalLines());
            row.put("critical", a.getCriticalCount());
            row.put("error", a.getErrorCount());
            row.put("warning", a.getWarningCount());
            row.put("info", a.getInfoCount());
            row.put("summary", a.getSummary());
            row.put("analyzed_at", REPORT_TS_FORMATTER.format(a.getAnalyzedAt()));
            records.add(row);
        }

        String summary = String.format(
                Locale.ROOT,
                "%d persisted log analysis run(s); %d CRITICAL, %d ERROR events total.",
                records.size(), totalCrit, totalErr
        );

        return new ReportItem(
                overrideId != null ? overrideId : "RPT-SAP-LOGS",
                "SAP Log & Trace Analysis History Report",
                category,
                "simulated",
                "SIMULATED_DATA",
                ts,
                records.size(),
                summary,
                records,
                "Ready"
        );
    }

    private ReportItem buildAiReport(String category, String overrideId, String ts) {
        List<LogAnalysisEntity> analyses = logAnalysisRepository.findAllByOrderByAnalyzedAtDescIdDesc(PageRequest.of(0, 25));
        List<Map<String, Object>> records = new ArrayList<>(analyses.size());
        for (LogAnalysisEntity a : analyses) {
            List<Map<String, Object>> causes = parseJsonList(a.getRootCauseSuggestionsJson());
            List<String> actions = parseJsonStrings(a.getRecommendedActionsJson());
            String topCause = !causes.isEmpty() && causes.get(0).get("cause") != null
                    ? String.valueOf(causes.get(0).get("cause"))
                    : "No fault causes flagged";
            String topAction = !actions.isEmpty() ? actions.get(0) : "Continue routine monitoring";

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("analysis_id", a.getId());
            row.put("filename", a.getFilename());
            row.put("ai_source", a.getAiSource());
            row.put("top_root_cause", topCause);
            row.put("top_action", topAction);
            row.put("analyzed_at", REPORT_TS_FORMATTER.format(a.getAnalyzedAt()));
            records.add(row);
        }

        int kbCount = aiTroubleshooterService.listSampleCases().cases().size();
        String summary = String.format(
                Locale.ROOT,
                "[AI ADVISORY] %d log diagnostic digest(s) persisted; %d SAP Basis knowledge base signatures active (verification required).",
                records.size(), kbCount
        );

        return new ReportItem(
                overrideId != null ? overrideId : "RPT-AI-ADVISORY",
                "AI Troubleshooting & Root Cause Digest",
                category,
                "ai",
                "AI_ADVISORY",
                ts,
                records.size(),
                summary,
                records,
                "Ready"
        );
    }

    private ReportItem buildAlertsReport(String category, String overrideId, String ts) {
        List<AlertEntity> alerts = alertRepository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(0, 100));
        List<Map<String, Object>> records = new ArrayList<>(alerts.size());
        int unresolved = 0;
        for (AlertEntity a : alerts) {
            boolean isResolved = Boolean.TRUE.equals(a.getResolved());
            if (!isResolved) {
                unresolved++;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", a.getId());
            row.put("source_type", a.getSourceType());
            row.put("severity", a.getSeverity());
            row.put("category", a.getCategory());
            row.put("title", a.getTitle());
            row.put("message", a.getMessage());
            row.put("is_resolved", isResolved);
            row.put("created_at", REPORT_TS_FORMATTER.format(a.getCreatedAt()));
            records.add(row);
        }

        String summary = String.format(
                Locale.ROOT,
                "%d persisted alert(s) across Real Windows & Simulated SAP (%d unresolved).",
                records.size(), unresolved
        );

        return new ReportItem(
                overrideId != null ? overrideId : "RPT-ALERTS",
                "Unified Infrastructure & SAP Alerts Report",
                category,
                "hybrid",
                "HYBRID",
                ts,
                records.size(),
                summary,
                records,
                "Ready"
        );
    }

    private ReportItem buildAutomationReport(String category, String overrideId, String ts) {
        List<AutomationHistoryEntity> runs = automationHistoryRepository.findAllByOrderByExecutedAtDescIdDesc(PageRequest.of(0, 100));
        List<Map<String, Object>> records = new ArrayList<>(runs.size());
        for (AutomationHistoryEntity r : runs) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", r.getId());
            row.put("script_id", r.getScriptId());
            row.put("script_name", r.getScriptName());
            row.put("source_type", r.getSourceType());
            row.put("status", r.getStatus());
            row.put("duration_seconds", r.getDurationSeconds());
            row.put("error_message", r.getErrorMessage() != null ? r.getErrorMessage() : "");
            row.put("executed_at", REPORT_TS_FORMATTER.format(r.getExecutedAt()));
            records.add(row);
        }

        String summary = records.size() + " allowlisted automation script execution(s) recorded in SQLite.";
        return new ReportItem(
                overrideId != null ? overrideId : "RPT-AUTOMATION",
                "Automation Center Execution Audit Report",
                category,
                "hybrid",
                "HYBRID",
                ts,
                records.size(),
                summary,
                records,
                "Ready"
        );
    }

    private List<Map<String, Object>> parseJsonList(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (IOException ex) {
            return List.of();
        }
    }

    private List<String> parseJsonStrings(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (IOException ex) {
            return List.of();
        }
    }
}
