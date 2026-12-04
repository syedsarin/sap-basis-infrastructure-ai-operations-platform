package com.sapbasis.ops.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.domain.LogAnalysisEntity;
import com.sapbasis.ops.domain.LogEntryEntity;
import com.sapbasis.ops.dto.DetectedIssueItem;
import com.sapbasis.ops.dto.LogAnalysisResponse;
import com.sapbasis.ops.dto.LogAnalyzeRequest;
import com.sapbasis.ops.dto.LogEntryItem;
import com.sapbasis.ops.dto.LogHistoryItem;
import com.sapbasis.ops.dto.LogHistoryListResponse;
import com.sapbasis.ops.dto.LogPresetItem;
import com.sapbasis.ops.dto.LogPresetsResponse;
import com.sapbasis.ops.dto.LogSeverityCounts;
import com.sapbasis.ops.exception.AppException;
import com.sapbasis.ops.repository.LogAnalysisRepository;
import com.sapbasis.ops.security.UploadValidator;
import com.sapbasis.ops.security.UploadValidator.ValidatedUpload;
import com.sapbasis.ops.service.AiTroubleshooterService.LogIssueSummary;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parses CSV/LOG/TXT SAP traces, classifies severity and fault signatures, persists analyses in SQLite,
 * and exports downloadable CSV/JSON reports.
 */
@Service
public class LogAnalyzerService {

    private static final DateTimeFormatter ANALYZED_AT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static final Pattern TIMESTAMP_REGEX =
            Pattern.compile("\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}");

    private static final Map<String, LogPresetItem> PRESETS = createPresets();
    private static final List<ErrorPattern> ERROR_PATTERNS = List.of(
            new ErrorPattern("Memory & Resource Issue", "TSV_TNEW_PAGE_ALLOC_FAILED",
                    List.of("TSV_TNEW", "EXTENDED MEMORY", "HEAP MEMORY", "PRIV MODE", "ALLOC_FAILED"), false),
            new ErrorPattern("Database Connection Failure", "SQLDBC_-10709",
                    List.of("SQLDBC", "-10709", "DATABASE CONNECTION FAILURE", "CONNECTION FAILED TO HANA"), false),
            new ErrorPattern("HANA SQL Resource Error", "SQL_ERROR_129",
                    List.of("SQL ERROR 129", "STATEMENT MEMORY LIMIT"), false),
            new ErrorPattern("RFC Communication Failure", "CPIC_020_RFC_FAIL",
                    List.of("RFC_COMMUNICATION_FAILURE", "CPIC RETURN CODE 020", "NIECONN_REFUSED", "NIBUFICONNECT"), false),
            new ErrorPattern("Work Process Termination / Timeout", "WP_STOP_OR_TIMEOUT",
                    List.of("STOP WORKPROCESS", "WORK PROCESS WP", "TIME_OUT", "MAX_WPRUN_TIME"), false),
            new ErrorPattern("Background Job Cancellation", "SM37_JOB_CANCELLED",
                    List.of("JOB ", "CANCELLED"), true),
            new ErrorPattern("Authorization Failure", "AUTH_CHECK_FAILED",
                    List.of("AUTHORIZATION", "S_RFC", "S_TABU_DIS", "SU53", "NO_AUTH"), false),
            new ErrorPattern("DB & Enqueue Lock Contention", "LOCK_WAIT_BKPF",
                    List.of("LOCK WAIT", "ENQUEUE", "SM12"), false),
            new ErrorPattern("System Startup / Shutdown Error", "SYS_STARTUP_SHUTDOWN",
                    List.of("STARTUP ERROR", "SHUTDOWN ERROR", "DISPATCHER FAILED", "MESSAGE SERVER DOWN"), false)
    );

    private final AppProperties appProperties;
    private final LogAnalysisRepository logAnalysisRepository;
    private final UploadValidator uploadValidator;
    private final AiTroubleshooterService aiTroubleshooterService;
    private final ObjectMapper objectMapper;

    public LogAnalyzerService(
            AppProperties appProperties,
            LogAnalysisRepository logAnalysisRepository,
            UploadValidator uploadValidator,
            AiTroubleshooterService aiTroubleshooterService,
            ObjectMapper objectMapper
    ) {
        this.appProperties = appProperties;
        this.logAnalysisRepository = logAnalysisRepository;
        this.uploadValidator = uploadValidator;
        this.aiTroubleshooterService = aiTroubleshooterService;
        this.objectMapper = objectMapper;
    }

    public LogPresetsResponse getPresets() {
        return new LogPresetsResponse(List.copyOf(PRESETS.values()));
    }

    public boolean hasPreset(String presetId) {
        return presetId != null && PRESETS.containsKey(presetId);
    }

    @Transactional
    public LogAnalysisResponse handleLogUpload(String filename, byte[] contentBytes) {
        ValidatedUpload validated = uploadValidator.validateLogUpload(filename, contentBytes);
        return persistParsedLog(validated.safeFilename(), "upload", validated.decodedText(), null);
    }

    @Transactional
    public LogAnalysisResponse analyze(LogAnalyzeRequest request) {
        String sourceType = request.sourceType() == null || request.sourceType().isBlank()
                ? "preset"
                : request.sourceType();
        if ("preset".equals(sourceType)) {
            String presetId = (request.presetId() == null || request.presetId().isBlank())
                    ? "dev_w0"
                    : request.presetId();
            return analyzePreset(presetId);
        }
        String safeName = uploadValidator.sanitizeFilename(
                (request.filename() == null || request.filename().isBlank()) ? "manual_input.log" : request.filename()
        );
        return analyzeRawContent(safeName, request.rawContent());
    }

    @Transactional
    public LogAnalysisResponse analyzePreset(String presetId) {
        LogPresetItem preset = PRESETS.get(presetId);
        if (preset == null) {
            throw new AppException(HttpStatus.NOT_FOUND, "PRESET_NOT_FOUND", "Unknown log preset '" + presetId + "'.");
        }
        String content = readSampleLogText(preset.filename());
        return persistParsedLog(preset.filename(), "preset", content, preset.category());
    }

    @Transactional
    public LogAnalysisResponse analyzeRawContent(String filename, String rawContent) {
        if (rawContent == null || rawContent.trim().isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "EMPTY_LOG", "raw_content must not be empty.");
        }
        String safeName = uploadValidator.sanitizeFilename(
                (filename == null || filename.isBlank()) ? "manual_input.log" : filename
        );
        return persistParsedLog(safeName, "raw", rawContent, null);
    }

    @Transactional(readOnly = true)
    public LogHistoryListResponse getHistory() {
        List<LogAnalysisEntity> rows = logAnalysisRepository.findAllByOrderByAnalyzedAtDescIdDesc(PageRequest.of(0, 50));
        List<LogHistoryItem> items = rows.stream()
                .map(row -> new LogHistoryItem(
                        String.valueOf(row.getId()),
                        row.getFilename(),
                        row.getSourceOrigin(),
                        row.getLogCategory(),
                        row.getProvenance(),
                        row.getAiSource(),
                        row.getTotalLines(),
                        row.getCriticalCount(),
                        row.getErrorCount(),
                        row.getWarningCount(),
                        row.getInfoCount(),
                        row.getSummary(),
                        ANALYZED_AT_FORMATTER.format(row.getAnalyzedAt())
                ))
                .toList();
        return new LogHistoryListResponse(items);
    }

    @Transactional(readOnly = true)
    public LogAnalysisResponse getAnalysisDetail(String analysisId, String severity, String search) {
        int id = parseAnalysisId(analysisId);
        LogAnalysisEntity record = logAnalysisRepository.findWithEntriesById(id)
                .orElseThrow(() -> new AppException(
                        HttpStatus.NOT_FOUND,
                        "LOG_ANALYSIS_NOT_FOUND",
                        "Log analysis '" + analysisId + "' not found."
                ));

        String sevUpper = severity == null ? "ALL" : severity.trim().toUpperCase(Locale.ROOT);
        String searchLower = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        List<LogEntryEntity> filtered = record.getEntries().stream()
                .filter(e -> "ALL".equals(sevUpper) || sevUpper.equals(e.getSeverity()))
                .filter(e -> searchLower.isEmpty()
                        || e.getMessage().toLowerCase(Locale.ROOT).contains(searchLower)
                        || e.getComponent().toLowerCase(Locale.ROOT).contains(searchLower)
                        || (e.getErrorCode() != null && e.getErrorCode().toLowerCase(Locale.ROOT).contains(searchLower)))
                .toList();

        return serializeAnalysis(record, filtered);
    }

    @Transactional(readOnly = true)
    public ExportPayload exportAnalysis(String analysisId, String format) {
        int id = parseAnalysisId(analysisId);
        LogAnalysisEntity record = logAnalysisRepository.findWithEntriesById(id)
                .orElseThrow(() -> new AppException(
                        HttpStatus.NOT_FOUND,
                        "LOG_ANALYSIS_NOT_FOUND",
                        "Log analysis '" + analysisId + "' not found."
                ));

        LogAnalysisResponse serialized = serializeAnalysis(record, record.getEntries());
        String fmt = format == null ? "csv" : format.trim().toLowerCase(Locale.ROOT);
        String baseName = stripExtension(record.getFilename());

        if ("json".equals(fmt)) {
            try {
                byte[] bytes = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(serialized);
                return new ExportPayload(bytes, "application/json", baseName + "-analysis.json");
            } catch (JsonProcessingException ex) {
                throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "EXPORT_FAILED", "Failed to serialize JSON export.");
            }
        }

        if ("csv".equals(fmt)) {
            StringWriter sw = new StringWriter();
            try (CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT)) {
                printer.printRecord("Analysis ID", "Filename", "Category", "Provenance", "AI Source", "Analyzed At", "Summary");
                printer.printRecord(
                        serialized.id(),
                        serialized.filename(),
                        serialized.logCategory(),
                        serialized.provenance(),
                        serialized.aiSource(),
                        serialized.analyzedAt(),
                        serialized.summary()
                );
                printer.println();
                printer.printRecord("Line", "Timestamp", "Component", "Severity", "Error Code", "Pattern Category", "Message");
                for (LogEntryItem entry : serialized.entries()) {
                    printer.printRecord(
                            entry.lineNumber(),
                            entry.time(),
                            entry.component(),
                            entry.severity(),
                            entry.errorCode() != null ? entry.errorCode() : "",
                            entry.patternCategory() != null ? entry.patternCategory() : "",
                            entry.message()
                    );
                }
            } catch (IOException ex) {
                throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "EXPORT_FAILED", "Failed to generate CSV export.");
            }
            return new ExportPayload(sw.toString().getBytes(StandardCharsets.UTF_8), "text/csv", baseName + "-analysis.csv");
        }

        throw new AppException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_EXPORT_FORMAT", "Format must be 'csv' or 'json'.");
    }

    List<ParsedLine> parseLogText(String rawText, String filename) {
        if (filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            return parseCsvLines(rawText);
        }
        List<ParsedLine> entries = new ArrayList<>();
        String[] rawLines = rawText.split("\\R");
        int lineNum = 0;
        for (String rawLine : rawLines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            lineNum++;
            String[] parts = line.split("\\|", 4);
            String timestampStr;
            String component;
            String message;
            String severity;

            if (parts.length == 4) {
                timestampStr = parts[0].trim();
                component = parts[1].trim();
                String sevStr = parts[2].trim();
                message = parts[3].trim();
                severity = classifySeverity(message, sevStr);
            } else {
                Matcher matcher = TIMESTAMP_REGEX.matcher(line);
                timestampStr = matcher.find() ? matcher.group() : "Parsed";
                component = "SAP_TRACE";
                message = line;
                severity = classifySeverity(line, null);
            }

            PatternMatch match = detectPattern(message);
            entries.add(new ParsedLine(lineNum, timestampStr, component, severity, match.errorCode(), match.patternCategory(), message));
        }
        return entries;
    }

    private List<ParsedLine> parseCsvLines(String rawText) {
        List<ParsedLine> entries = new ArrayList<>();
        try (CSVParser parser = CSVParser.parse(new StringReader(rawText), CSVFormat.DEFAULT)) {
            int rowIdx = 0;
            for (CSVRecord record : parser) {
                rowIdx++;
                List<String> cleaned = new ArrayList<>(record.size());
                boolean anyNonEmpty = false;
                for (String cell : record) {
                    String trimmed = cell == null ? "" : cell.trim();
                    if (!trimmed.isEmpty()) {
                        anyNonEmpty = true;
                    }
                    cleaned.add(trimmed);
                }
                if (!anyNonEmpty) {
                    continue;
                }
                String firstLower = cleaned.get(0).toLowerCase(Locale.ROOT);
                if (rowIdx == 1 && ("timestamp".equals(firstLower) || "time".equals(firstLower) || "date".equals(firstLower))) {
                    continue;
                }

                String timestampStr;
                String component;
                String message;
                String severity;
                if (cleaned.size() >= 4) {
                    timestampStr = cleaned.get(0).isEmpty() ? "Parsed" : cleaned.get(0);
                    component = cleaned.get(1).isEmpty() ? "CSV" : cleaned.get(1);
                    String sevStr = cleaned.get(2);
                    message = String.join(", ", cleaned.subList(3, cleaned.size()));
                    severity = classifySeverity(message, sevStr);
                } else if (cleaned.size() >= 2) {
                    timestampStr = cleaned.get(0).isEmpty() ? "Parsed" : cleaned.get(0);
                    component = "CSV";
                    message = String.join(" | ", cleaned.subList(1, cleaned.size()));
                    severity = classifySeverity(message, null);
                } else {
                    timestampStr = "Parsed";
                    component = "CSV";
                    message = cleaned.get(0);
                    severity = classifySeverity(message, null);
                }

                PatternMatch match = detectPattern(message);
                entries.add(new ParsedLine(rowIdx, timestampStr, component, severity, match.errorCode(), match.patternCategory(), message));
            }
        } catch (IOException ex) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_CSV", "Unable to parse CSV log content.");
        }
        return entries;
    }

    private LogAnalysisResponse persistParsedLog(
            String filename,
            String sourceOrigin,
            String rawText,
            String explicitCategory
    ) {
        List<ParsedLine> parsedLines = parseLogText(rawText, filename);
        if (parsedLines.isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "EMPTY_LOG", "Log content contains no parseable lines.");
        }

        int info = 0;
        int warning = 0;
        int error = 0;
        int critical = 0;
        for (ParsedLine line : parsedLines) {
            switch (line.severity()) {
                case "CRITICAL" -> critical++;
                case "ERROR" -> error++;
                case "WARNING" -> warning++;
                default -> info++;
            }
        }

        List<DetectedIssueItem> mainIssues = buildMainIssues(parsedLines);
        LogIssueSummary aiSummary = aiTroubleshooterService.summarizeIssuesForLog(mainIssues);
        String provenance = "upload".equals(sourceOrigin) ? "USER_UPLOADED_LOG" : "SIMULATED_DATA";
        String resolvedCategory = explicitCategory != null ? explicitCategory : inferLogCategory(filename, parsedLines);

        String summary = String.format(
                Locale.ROOT,
                "Parsed %d lines (%s): %d CRITICAL, %d ERROR, %d WARNING, %d INFO. Detected %d main SAP issue pattern(s).",
                parsedLines.size(),
                resolvedCategory,
                critical,
                error,
                warning,
                info,
                mainIssues.size()
        );

        LogAnalysisEntity entity = new LogAnalysisEntity();
        entity.setFilename(filename);
        entity.setSourceOrigin(sourceOrigin);
        entity.setLogCategory(resolvedCategory);
        entity.setProvenance(provenance);
        entity.setAiSource(aiSummary.aiSource());
        entity.setTotalLines(parsedLines.size());
        entity.setInfoCount(info);
        entity.setWarningCount(warning);
        entity.setErrorCount(error);
        entity.setCriticalCount(critical);
        entity.setSummary(summary);
        entity.setDetectedIssuesJson(toJson(mainIssues));
        entity.setRootCauseSuggestionsJson(toJson(aiSummary.rootCauseSuggestions()));
        entity.setRecommendedActionsJson(toJson(aiSummary.recommendedActions()));
        entity.setAnalyzedAt(Instant.now());

        for (ParsedLine line : parsedLines) {
            LogEntryEntity child = new LogEntryEntity();
            child.setLineNumber(line.lineNumber());
            child.setEntryTimestamp(line.time());
            child.setComponent(line.component());
            child.setSeverity(line.severity());
            child.setErrorCode(line.errorCode());
            child.setPatternCategory(line.patternCategory());
            child.setMessage(line.message());
            entity.addEntry(child);
        }

        LogAnalysisEntity saved = logAnalysisRepository.save(entity);
        return serializeAnalysis(saved, saved.getEntries());
    }

    private List<DetectedIssueItem> buildMainIssues(List<ParsedLine> entries) {
        Map<String, IssueAccumulator> grouped = new LinkedHashMap<>();
        for (ParsedLine entry : entries) {
            if ("INFO".equals(entry.severity())) {
                continue;
            }
            if (entry.patternCategory() == null || entry.errorCode() == null) {
                continue;
            }
            String key = entry.patternCategory() + "::" + entry.errorCode();
            IssueAccumulator acc = grouped.computeIfAbsent(key, k -> new IssueAccumulator(
                    entry.patternCategory(),
                    entry.errorCode(),
                    entry.severity(),
                    entry.message()
            ));
            acc.occurrences++;
            if ("CRITICAL".equals(entry.severity())) {
                acc.severity = "CRITICAL";
            }
        }

        return grouped.values().stream()
                .map(acc -> new DetectedIssueItem(acc.patternCategory, acc.errorCode, acc.severity, acc.occurrences, acc.sampleMessage))
                .sorted(Comparator.comparingInt((DetectedIssueItem item) -> severityRank(item.severity()))
                        .thenComparing(Comparator.comparingInt(DetectedIssueItem::occurrences).reversed()))
                .toList();
    }

    private int severityRank(String severity) {
        return switch (severity) {
            case "CRITICAL" -> 0;
            case "ERROR" -> 1;
            default -> 2;
        };
    }

    private String classifySeverity(String line, String explicitSeverity) {
        if (explicitSeverity != null && !explicitSeverity.isBlank()) {
            String sev = explicitSeverity.trim().toUpperCase(Locale.ROOT);
            if ("INFO".equals(sev) || "WARNING".equals(sev) || "ERROR".equals(sev) || "CRITICAL".equals(sev)) {
                return sev;
            }
            if ("WARN".equals(sev)) {
                return "WARNING";
            }
        }

        String upper = line.toUpperCase(Locale.ROOT);
        if (containsAny(upper, "CRITICAL", "TSV_TNEW", "STOP WORKPROCESS", "FATAL", "-10709")) {
            return "CRITICAL";
        }
        if (containsAny(upper, "ERROR", "SQL ERROR", "RFC_COMMUNICATION_FAILURE", "CANCELLED", "RETURN CODE 020", "FAILED")) {
            return "ERROR";
        }
        if (containsAny(upper, "WARNING", "WARN", "TIMEOUT", "TIME_OUT", "LOCK WAIT", "REACHING", "MISSING AUTHORIZATION", "LATENCY")) {
            return "WARNING";
        }
        return "INFO";
    }

    private PatternMatch detectPattern(String message) {
        String upper = message.toUpperCase(Locale.ROOT);
        for (ErrorPattern pat : ERROR_PATTERNS) {
            boolean matched = pat.requireAll()
                    ? pat.keywords().stream().allMatch(upper::contains)
                    : pat.keywords().stream().anyMatch(upper::contains);
            if (matched) {
                return new PatternMatch(pat.errorCode(), pat.category());
            }
        }
        return new PatternMatch(null, null);
    }

    private String inferLogCategory(String filename, List<ParsedLine> entries) {
        String upper = filename == null ? "" : filename.toUpperCase(Locale.ROOT);
        if (upper.contains("SM21")) return "System Log (SM21)";
        if (upper.contains("ST22")) return "Short Dump (ST22)";
        if (upper.contains("SM37")) return "Background Job (SM37)";
        if (upper.contains("SM59") || upper.contains("RFC")) return "RFC Errors (SM59)";
        if (upper.contains("HANA") || upper.contains("DB")) return "HANA / Database";
        if (upper.contains("DEV_W")) return "Work Process (dev_w*)";

        Set<String> cats = new HashSet<>();
        for (ParsedLine entry : entries) {
            if (entry.patternCategory() != null) {
                cats.add(entry.patternCategory());
            }
        }
        if (cats.contains("RFC Communication Failure")) return "RFC Errors (SM59)";
        if (cats.contains("Database Connection Failure") || cats.contains("HANA SQL Resource Error")) return "HANA / Database";
        return "SAP Log / Trace";
    }

    private LogAnalysisResponse serializeAnalysis(LogAnalysisEntity record, List<LogEntryEntity> entriesList) {
        List<String> previewLines = record.getEntries().stream()
                .limit(12)
                .map(e -> "[" + (e.getEntryTimestamp() != null ? e.getEntryTimestamp() : "Parsed") + "] "
                        + e.getComponent() + " | " + e.getSeverity() + " | " + e.getMessage())
                .toList();

        List<LogEntryItem> serializedEntries = entriesList.stream()
                .map(e -> new LogEntryItem(
                        "E-" + e.getId(),
                        e.getLineNumber(),
                        e.getEntryTimestamp() != null ? e.getEntryTimestamp() : "Parsed",
                        e.getComponent(),
                        e.getSeverity(),
                        e.getErrorCode(),
                        e.getPatternCategory(),
                        e.getMessage()
                ))
                .toList();

        return new LogAnalysisResponse(
                String.valueOf(record.getId()),
                record.getFilename(),
                "upload".equals(record.getSourceOrigin()) ? "user" : "simulated",
                record.getSourceOrigin(),
                record.getLogCategory(),
                record.getProvenance(),
                record.getAiSource(),
                record.getTotalLines(),
                new LogSeverityCounts(
                        record.getInfoCount(),
                        record.getWarningCount(),
                        record.getErrorCount(),
                        record.getCriticalCount()
                ),
                record.getSummary(),
                fromJson(record.getDetectedIssuesJson(), new TypeReference<>() {}, List.of()),
                fromJson(record.getRootCauseSuggestionsJson(), new TypeReference<>() {}, List.of()),
                fromJson(record.getRecommendedActionsJson(), new TypeReference<>() {}, List.of()),
                previewLines,
                ANALYZED_AT_FORMATTER.format(record.getAnalyzedAt()),
                serializedEntries
        );
    }

    private String readSampleLogText(String filename) {
        String configuredDir = appProperties.getSampleLogsDir();
        if (configuredDir != null && !configuredDir.isBlank()) {
            Path fsPath = Path.of(configuredDir).resolve(filename);
            if (Files.isRegularFile(fsPath)) {
                try {
                    return Files.readString(fsPath, StandardCharsets.UTF_8);
                } catch (IOException ex) {
                    throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "SAMPLE_LOG_READ_ERROR", "Unable to read sample log file.");
                }
            }
        }
        ClassPathResource resource = new ClassPathResource("sample_logs/" + filename);
        if (resource.exists()) {
            try (InputStream is = resource.getInputStream()) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "SAMPLE_LOG_READ_ERROR", "Unable to read bundled sample log.");
            }
        }
        throw new AppException(HttpStatus.NOT_FOUND, "SAMPLE_LOG_MISSING", "Sample log file '" + filename + "' not found on disk.");
    }

    private int parseAnalysisId(String analysisId) {
        try {
            return Integer.parseInt(analysisId);
        } catch (NumberFormatException ex) {
            throw new AppException(HttpStatus.NOT_FOUND, "LOG_ANALYSIS_NOT_FOUND", "Log analysis '" + analysisId + "' not found.");
        }
    }

    private String stripExtension(String filename) {
        if (filename == null || filename.isBlank()) return "log";
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) return true;
        }
        return false;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private <T> T fromJson(String raw, TypeReference<T> typeRef, T fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return objectMapper.readValue(raw, typeRef);
        } catch (IOException ex) {
            return fallback;
        }
    }

    private static Map<String, LogPresetItem> createPresets() {
        Map<String, LogPresetItem> map = new LinkedHashMap<>();
        map.put("dev_w0", new LogPresetItem("dev_w0", "dev_w0.log", "dev_w0 (Work Process Trace)", "Work Process (dev_w*)", "Simulated WP trace with TSV_TNEW dump & HANA SQL 129"));
        map.put("sm21_sys", new LogPresetItem("sm21_sys", "SM21_System_Log_Export.log", "SM21 System Log Export", "System Log (SM21)", "Simulated SM21 export with CPIC 020 timeout & BKPF lock"));
        map.put("st22_dump", new LogPresetItem("st22_dump", "ST22_Short_Dump_Sample.txt", "ST22 Short Dump Sample", "Short Dump (ST22)", "Simulated ABAP dumps (TSV_TNEW & TIME_OUT)"));
        map.put("sm37_jobs", new LogPresetItem("sm37_jobs", "SM37_Background_Job_Log.log", "SM37 Background Job Log", "Background Job (SM37)", "Simulated cancelled batch jobs & SU53 auth warning"));
        map.put("hana_db", new LogPresetItem("hana_db", "HANA_DB_Trace_Sample.log", "HANA Database Trace", "HANA / Database", "Simulated SQLDBC -10709 DB failure & SQL 129"));
        map.put("sm59_rfc", new LogPresetItem("sm59_rfc", "SM59_RFC_Gateway_Trace.csv", "SM59 RFC Trace (.csv)", "RFC Errors (SM59)", "Simulated CSV trace with CPIC 020 & S_RFC warning"));
        return Map.copyOf(map);
    }

    private record ErrorPattern(String category, String errorCode, List<String> keywords, boolean requireAll) {
    }

    private record PatternMatch(String errorCode, String patternCategory) {
    }

    record ParsedLine(int lineNumber, String time, String component, String severity, String errorCode, String patternCategory, String message) {
    }

    private static final class IssueAccumulator {
        final String patternCategory;
        final String errorCode;
        String severity;
        int occurrences = 0;
        final String sampleMessage;

        IssueAccumulator(String patternCategory, String errorCode, String severity, String sampleMessage) {
            this.patternCategory = patternCategory;
            this.errorCode = errorCode;
            this.severity = severity;
            this.sampleMessage = sampleMessage;
        }
    }

    public record ExportPayload(byte[] bytes, String mediaType, String filename) {
    }
}
