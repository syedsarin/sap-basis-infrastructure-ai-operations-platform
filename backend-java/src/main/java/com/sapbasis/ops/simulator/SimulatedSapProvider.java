package com.sapbasis.ops.simulator;

import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.BackgroundJobHistoryEntity;
import com.sapbasis.ops.dto.BackgroundJobItem;
import com.sapbasis.ops.dto.BackgroundJobListResponse;
import com.sapbasis.ops.dto.RfcConnectionItem;
import com.sapbasis.ops.dto.RfcConnectionListResponse;
import com.sapbasis.ops.dto.RfcTestResponse;
import com.sapbasis.ops.dto.SapAlertItem;
import com.sapbasis.ops.dto.SapAlertListResponse;
import com.sapbasis.ops.dto.SapInstanceInfo;
import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import com.sapbasis.ops.dto.WorkProcessItem;
import com.sapbasis.ops.dto.WorkProcessListResponse;
import com.sapbasis.ops.dto.WorkProcessSummaryItem;
import com.sapbasis.ops.exception.AppException;
import com.sapbasis.ops.repository.AlertRepository;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.BackgroundJobHistoryRepository;
import com.sapbasis.ops.service.SapProvider;
import com.sapbasis.ops.simulator.SapScenarioCatalog.ScenarioAlertTemplate;
import com.sapbasis.ops.simulator.SapScenarioCatalog.ScenarioDefinition;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Isolated SAP S/4HANA 2023 environment simulator implementing {@link SapProvider}.
 * Backed by SQLite persistence for scenario selection, SM37 jobs, and operational alerts.
 */
@Component
public class SimulatedSapProvider implements SapProvider {

    private static final DateTimeFormatter ALERT_TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final ApplicationSettingsRepository settingsRepository;
    private final BackgroundJobHistoryRepository jobHistoryRepository;
    private final AlertRepository alertRepository;
    private final Map<String, List<RfcConnectionItem>> rfcCache = new ConcurrentHashMap<>();
    private volatile String fallbackScenarioId = SapScenarioCatalog.DEFAULT_SCENARIO;

    public SimulatedSapProvider(
            ApplicationSettingsRepository settingsRepository,
            BackgroundJobHistoryRepository jobHistoryRepository,
            AlertRepository alertRepository
    ) {
        this.settingsRepository = settingsRepository;
        this.jobHistoryRepository = jobHistoryRepository;
        this.alertRepository = alertRepository;
    }

    @Override
    public boolean isSimulated() {
        return true;
    }

    @Override
    @Transactional
    public SapSimulatorOverviewResponse getOverview() {
        String scenarioId = resolveActiveScenarioId();
        ScenarioDefinition sc = SapScenarioCatalog.SCENARIOS.get(scenarioId);
        List<WorkProcessItem> wps = SapScenarioCatalog.buildScenarioWorkProcesses(scenarioId);
        List<BackgroundJobItem> jobs = syncScenarioJobs(scenarioId);
        List<RfcConnectionItem> rfcs = rfcCache.computeIfAbsent(
                scenarioId,
                k -> new ArrayList<>(SapScenarioCatalog.buildScenarioRfcs(k))
        );

        int activeWpCount = (int) wps.stream().filter(w -> !"Waiting".equals(w.status())).count();
        int cancelledJobsCount = (int) jobs.stream().filter(j -> "Cancelled".equals(j.status())).count();
        int connectedRfcs = (int) rfcs.stream().filter(r -> "Connected".equals(r.status())).count();

        return new SapSimulatorOverviewResponse(
                SapScenarioCatalog.DATA_SOURCE,
                true,
                scenarioId,
                sc.name(),
                sc.description(),
                "S4H",
                "00",
                "100",
                "Development / Operations Lab",
                "s4h-app01_S4H_00",
                "SAP HANA 2.0 SPS07 (HDB)",
                "793 Patch Level 100",
                sc.systemStatus(),
                sc.systemUptime(),
                "SAP S/4HANA 2023 FPS01",
                sc.instanceStatus(),
                activeWpCount + " / " + wps.size(),
                cancelledJobsCount,
                connectedRfcs + " / " + rfcs.size() + " OK",
                sc.dbStatus(),
                sc.dialogResponseMs(),
                sc.hanaMemUsedGB(),
                sc.hanaMemTotalGB(),
                List.of(
                        new SapInstanceInfo(
                                "ASCS00",
                                "Message Server + Enqueue Server",
                                "s4h-ascs.sim.local",
                                sc.ascsStatus()
                        ),
                        new SapInstanceInfo(
                                "PAS D00",
                                "Dispatcher + " + wps.size() + " Work Processes + ICM",
                                "s4h-app01.sim.local",
                                sc.pasStatus()
                        )
                ),
                SapScenarioCatalog.SOFTWARE_COMPONENTS,
                SapScenarioCatalog.availableScenarioOptions()
        );
    }

    @Override
    @Transactional
    public SapSimulatorOverviewResponse setScenario(String scenarioId) {
        if (!SapScenarioCatalog.isValidScenario(scenarioId)) {
            throw new AppException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SCENARIO",
                    "Unknown simulation scenario '" + scenarioId + "'."
            );
        }

        fallbackScenarioId = scenarioId;
        rfcCache.put(scenarioId, new ArrayList<>(SapScenarioCatalog.buildScenarioRfcs(scenarioId)));

        ApplicationSettingsEntity settings = getOrCreateSettings();
        settings.setDefaultSapScenario(scenarioId);
        settings.setUpdatedAt(Instant.now());
        settingsRepository.save(settings);

        syncScenarioJobs(scenarioId);
        syncScenarioAlerts(scenarioId);
        return getOverview();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkProcessListResponse getWorkProcesses(String wpType, String status) {
        String scenarioId = resolveActiveScenarioId();
        List<WorkProcessItem> allWps = SapScenarioCatalog.buildScenarioWorkProcesses(scenarioId);

        String typeFilter = wpType == null ? "ALL" : wpType.trim().toUpperCase(Locale.ROOT);
        String statusFilter = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);

        List<WorkProcessItem> filtered = allWps.stream()
                .filter(w -> "ALL".equals(typeFilter) || w.type().equalsIgnoreCase(typeFilter))
                .filter(w -> "ALL".equals(statusFilter) || w.status().equalsIgnoreCase(statusFilter))
                .toList();

        List<WorkProcessSummaryItem> summary = List.of(
                buildSummaryRow(allWps, "DIA", "Dialog Processes"),
                buildSummaryRow(allWps, "BTC", "Background Processes"),
                buildSummaryRow(allWps, "UPD", "Update Processes"),
                buildSummaryRow(allWps, "SPO", "Spool Processes"),
                buildSummaryRow(allWps, "ENQ", "Enqueue Processes")
        );

        return new WorkProcessListResponse(
                SapScenarioCatalog.DATA_SOURCE,
                true,
                scenarioId,
                filtered.size(),
                summary,
                filtered
        );
    }

    @Override
    @Transactional
    public BackgroundJobListResponse getBackgroundJobs(String status) {
        String scenarioId = resolveActiveScenarioId();
        List<BackgroundJobItem> allJobs = syncScenarioJobs(scenarioId);

        String statusFilter = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        List<BackgroundJobItem> filtered = allJobs.stream()
                .filter(j -> "ALL".equals(statusFilter) || j.status().equalsIgnoreCase(statusFilter))
                .toList();

        Map<String, Integer> statusCounts = new LinkedHashMap<>();
        for (String st : List.of("Scheduled", "Released", "Active", "Finished", "Cancelled")) {
            int count = (int) allJobs.stream().filter(j -> st.equals(j.status())).count();
            statusCounts.put(st, count);
        }

        return new BackgroundJobListResponse(
                SapScenarioCatalog.DATA_SOURCE,
                true,
                scenarioId,
                filtered.size(),
                statusCounts,
                filtered
        );
    }

    @Override
    @Transactional(readOnly = true)
    public RfcConnectionListResponse getRfcConnections() {
        String scenarioId = resolveActiveScenarioId();
        List<RfcConnectionItem> conns = rfcCache.computeIfAbsent(
                scenarioId,
                k -> new ArrayList<>(SapScenarioCatalog.buildScenarioRfcs(k))
        );
        List<RfcConnectionItem> snapshot = List.copyOf(conns);
        return new RfcConnectionListResponse(
                SapScenarioCatalog.DATA_SOURCE,
                true,
                scenarioId,
                snapshot.size(),
                snapshot
        );
    }

    @Override
    @Transactional(readOnly = true)
    public RfcTestResponse testRfcConnection(String destinationName) {
        String scenarioId = resolveActiveScenarioId();
        List<RfcConnectionItem> conns = rfcCache.computeIfAbsent(
                scenarioId,
                k -> new ArrayList<>(SapScenarioCatalog.buildScenarioRfcs(k))
        );

        synchronized (conns) {
            for (int i = 0; i < conns.size(); i++) {
                RfcConnectionItem item = conns.get(i);
                if (item.name().equals(destinationName)) {
                    boolean failed = "Failed".equals(item.status());
                    String latency;
                    String lastTestResult;
                    if (failed) {
                        latency = "Timeout (5000ms)";
                        lastTestResult = "FAILED: NIECONN_REFUSED / Gateway timeout on " + item.targetHost();
                    } else {
                        int ms = ThreadLocalRandom.current().nextInt(8, 53);
                        latency = ms + " ms";
                        lastTestResult = "SUCCESS: Simulated SM59 RFC ping OK (" + ms + " ms)";
                    }
                    RfcConnectionItem updated = new RfcConnectionItem(
                            item.name(),
                            item.type(),
                            item.destination(),
                            item.targetHost(),
                            item.sysNr(),
                            item.client(),
                            item.status(),
                            latency,
                            "Just now",
                            lastTestResult,
                            item.details()
                    );
                    conns.set(i, updated);
                    return new RfcTestResponse(
                            SapScenarioCatalog.DATA_SOURCE,
                            true,
                            updated,
                            "Simulated SM59 connection test executed for " + destinationName
                                    + " (no real SAP connection attempted)."
                    );
                }
            }
        }

        throw new AppException(
                HttpStatus.NOT_FOUND,
                "RFC_DESTINATION_NOT_FOUND",
                "Simulated RFC destination '" + destinationName + "' was not found."
        );
    }

    @Override
    @Transactional
    public SapAlertListResponse getAlerts(boolean includeResolved) {
        String scenarioId = resolveActiveScenarioId();
        syncScenarioAlerts(scenarioId);

        PageRequest limit50 = PageRequest.of(0, 50);
        List<AlertEntity> rows = includeResolved
                ? alertRepository.findBySourceTypeOrderByCreatedAtDescIdDesc(SapScenarioCatalog.DATA_SOURCE, limit50)
                : alertRepository.findBySourceTypeAndResolvedFalseOrderByCreatedAtDescIdDesc(
                        SapScenarioCatalog.DATA_SOURCE,
                        limit50
                );

        List<SapAlertItem> items = rows.stream()
                .map(row -> new SapAlertItem(
                        "ALT-" + row.getId(),
                        SapScenarioCatalog.DATA_SOURCE,
                        "simulated",
                        row.getCategory(),
                        row.getSeverity(),
                        row.getTitle(),
                        row.getMessage(),
                        row.getMessage(),
                        ALERT_TIMESTAMP_FORMATTER.format(row.getCreatedAt()),
                        Boolean.TRUE.equals(row.getResolved()),
                        row.getErrorCode()
                ))
                .toList();

        return new SapAlertListResponse(
                SapScenarioCatalog.DATA_SOURCE,
                true,
                scenarioId,
                items
        );
    }

    private String resolveActiveScenarioId() {
        ApplicationSettingsEntity settings = getOrCreateSettings();
        String configured = settings.getDefaultSapScenario();
        if (SapScenarioCatalog.isValidScenario(configured)) {
            fallbackScenarioId = configured;
            return configured;
        }
        return fallbackScenarioId;
    }

    private ApplicationSettingsEntity getOrCreateSettings() {
        return settingsRepository.findById(1).orElseGet(() -> {
            ApplicationSettingsEntity created = new ApplicationSettingsEntity();
            created.setId(1);
            created.setHostLabel("Local Windows 11");
            created.setPollingIntervalSeconds(10);
            created.setCpuWarnThreshold(75);
            created.setRamWarnThreshold(80);
            created.setDiskWarnThreshold(85);
            created.setDefaultSapScenario(fallbackScenarioId);
            created.setUpdatedAt(Instant.now());
            return settingsRepository.save(created);
        });
    }

    private List<BackgroundJobItem> syncScenarioJobs(String scenarioId) {
        List<BackgroundJobItem> targetJobs = SapScenarioCatalog.buildScenarioJobs(scenarioId);
        Map<String, BackgroundJobItem> targetById = new LinkedHashMap<>();
        for (BackgroundJobItem job : targetJobs) {
            targetById.put(job.id(), job);
        }

        List<BackgroundJobHistoryEntity> existingRows = jobHistoryRepository.findBySimulatedTrueOrderByIdAsc();
        Map<String, BackgroundJobHistoryEntity> existingByJobId = new HashMap<>();
        List<BackgroundJobHistoryEntity> dirtyRows = new ArrayList<>();

        for (BackgroundJobHistoryEntity row : existingRows) {
            existingByJobId.put(row.getJobId(), row);
            BackgroundJobItem src = targetById.get(row.getJobId());
            if (src != null && applyJobChangesIfNeeded(row, src)) {
                dirtyRows.add(row);
            }
        }

        Instant now = Instant.now();
        for (BackgroundJobItem src : targetJobs) {
            if (!existingByJobId.containsKey(src.id())) {
                BackgroundJobHistoryEntity created = new BackgroundJobHistoryEntity();
                created.setJobId(src.id());
                created.setSimulated(true);
                created.setRecordedAt(now);
                applyJobChangesIfNeeded(created, src);
                dirtyRows.add(created);
            }
        }

        if (!dirtyRows.isEmpty()) {
            jobHistoryRepository.saveAll(dirtyRows);
        }
        return targetJobs;
    }

    private boolean applyJobChangesIfNeeded(BackgroundJobHistoryEntity row, BackgroundJobItem src) {
        String desiredError = (src.errorSnippet() == null || src.errorSnippet().isEmpty()) ? null : src.errorSnippet();
        boolean changed = !Objects.equals(row.getJobName(), src.name())
                || !Objects.equals(row.getStartCondition(), src.startCondition())
                || !Objects.equals(row.getScheduledStart(), src.scheduledStart())
                || !Objects.equals(row.getStartTime(), src.startTime())
                || !Objects.equals(row.getEndTime(), src.endTime())
                || !Objects.equals(row.getDuration(), src.duration())
                || !Objects.equals(row.getStatus(), src.status())
                || !Objects.equals(row.getInitiator(), src.user())
                || !Objects.equals(row.getWpId(), src.wp())
                || !Objects.equals(row.getErrorDetails(), desiredError);

        if (changed) {
            row.setJobName(src.name());
            row.setStartCondition(src.startCondition());
            row.setScheduledStart(src.scheduledStart());
            row.setStartTime(src.startTime());
            row.setEndTime(src.endTime());
            row.setDuration(src.duration());
            row.setStatus(src.status());
            row.setInitiator(src.user());
            row.setWpId(src.wp());
            row.setErrorDetails(desiredError);
        }
        return changed;
    }

    private void syncScenarioAlerts(String scenarioId) {
        ScenarioDefinition sc = SapScenarioCatalog.SCENARIOS.get(scenarioId);
        List<ScenarioAlertTemplate> desiredAlerts = sc.alerts();
        Set<AlertKey> desiredKeys = new HashSet<>();
        for (ScenarioAlertTemplate tpl : desiredAlerts) {
            desiredKeys.add(new AlertKey(tpl.category(), tpl.title()));
        }

        List<AlertEntity> existingSimAlerts = alertRepository.findBySourceType(SapScenarioCatalog.DATA_SOURCE);
        List<AlertEntity> changedRows = new ArrayList<>();
        Set<AlertKey> unresolvedKeys = new HashSet<>();

        for (AlertEntity row : existingSimAlerts) {
            if (!Boolean.TRUE.equals(row.getResolved())) {
                AlertKey key = new AlertKey(row.getCategory(), row.getTitle());
                if (!desiredKeys.contains(key)) {
                    row.setResolved(true);
                    changedRows.add(row);
                } else {
                    unresolvedKeys.add(key);
                }
            }
        }

        Instant now = Instant.now();
        for (ScenarioAlertTemplate tpl : desiredAlerts) {
            AlertKey key = new AlertKey(tpl.category(), tpl.title());
            if (!unresolvedKeys.contains(key)) {
                AlertEntity alert = new AlertEntity();
                alert.setSourceType(SapScenarioCatalog.DATA_SOURCE);
                alert.setSeverity(tpl.severity());
                alert.setCategory(tpl.category());
                alert.setTitle(tpl.title());
                alert.setMessage(tpl.message());
                alert.setErrorCode(tpl.errorCode());
                alert.setResolved(false);
                alert.setCreatedAt(now);
                changedRows.add(alert);
            }
        }

        if (!changedRows.isEmpty()) {
            alertRepository.saveAll(changedRows);
        }
    }

    private WorkProcessSummaryItem buildSummaryRow(List<WorkProcessItem> allWps, String wpType, String label) {
        List<WorkProcessItem> subset = allWps.stream().filter(w -> wpType.equals(w.type())).toList();
        int active = (int) subset.stream().filter(w -> !"Waiting".equals(w.status())).count();
        int privCount = (int) subset.stream().filter(w -> "Priv".equals(w.status())).count();
        int holdCount = (int) subset.stream().filter(w -> "On Hold".equals(w.status())).count();
        String note = privCount > 0
                ? privCount + " in PRIV mode"
                : holdCount > 0 ? holdCount + " On Hold" : "Normal";
        return new WorkProcessSummaryItem(wpType, label, active, subset.size(), note);
    }

    private record AlertKey(String category, String title) {
    }
}
