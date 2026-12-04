package com.sapbasis.ops.service;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.SystemMetricEntity;
import com.sapbasis.ops.dto.CpuMetricsResponse;
import com.sapbasis.ops.dto.DiskListResponse;
import com.sapbasis.ops.dto.DiskVolumeItem;
import com.sapbasis.ops.dto.InfrastructureOverviewResponse;
import com.sapbasis.ops.dto.MemoryMetricsResponse;
import com.sapbasis.ops.dto.MetricHistoryPoint;
import com.sapbasis.ops.dto.ProcessItem;
import com.sapbasis.ops.dto.ProcessListResponse;
import com.sapbasis.ops.dto.WindowsServiceItem;
import com.sapbasis.ops.dto.WindowsServiceListResponse;
import com.sapbasis.ops.repository.AlertRepository;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.SystemMetricRepository;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.FileSystem;
import oshi.software.os.OSFileStore;
import oshi.software.os.OSProcess;
import oshi.software.os.OSService;
import oshi.software.os.OperatingSystem;

/**
 * Collects real local Windows infrastructure telemetry using OSHI ({@code REAL_WINDOWS_DATA}).
 * Never returns fabricated metrics and never mixes with simulated SAP data.
 */
@Service
public class WindowsMonitorService {

    public static final String DATA_SOURCE = "REAL_WINDOWS_DATA";
    private static final double BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0;
    private static final double BYTES_PER_MB = 1024.0 * 1024.0;
    private static final int MAX_HISTORY_POINTS = 120;
    private static final long INITIAL_CPU_SAMPLE_MS = 250L;

    private static final DateTimeFormatter BOOT_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter HISTORY_LABEL_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final SystemInfo systemInfo;
    private final AppProperties appProperties;
    private final SystemMetricRepository systemMetricRepository;
    private final AlertRepository alertRepository;
    private final ApplicationSettingsRepository settingsRepository;

    private final Object cpuTickLock = new Object();
    private long[] previousSystemTicks;
    private long[][] previousProcessorTicks;
    private final Map<Integer, OSProcess> priorProcessSnapshots = new ConcurrentHashMap<>();

    public WindowsMonitorService(
            SystemInfo systemInfo,
            AppProperties appProperties,
            SystemMetricRepository systemMetricRepository,
            AlertRepository alertRepository,
            ApplicationSettingsRepository settingsRepository
    ) {
        this.systemInfo = systemInfo;
        this.appProperties = appProperties;
        this.systemMetricRepository = systemMetricRepository;
        this.alertRepository = alertRepository;
        this.settingsRepository = settingsRepository;
    }

    /**
     * Collect live Windows overview metrics via OSHI and optionally persist a throttled snapshot.
     */
    @Transactional
    public InfrastructureOverviewResponse getOverview() {
        Instant now = Instant.now();
        HardwareAbstractionLayer hardware = systemInfo.getHardware();
        OperatingSystem os = systemInfo.getOperatingSystem();
        CentralProcessor processor = hardware.getProcessor();
        GlobalMemory memory = hardware.getMemory();

        double cpuPercent = sampleSystemCpuPercent(processor);
        int coresPhysical = Math.max(0, processor.getPhysicalProcessorCount());
        int coresLogical = Math.max(coresPhysical, processor.getLogicalProcessorCount());

        MemorySnapshot mem = readMemorySnapshot(memory);
        List<DiskVolumeItem> disks = collectDisks(os);
        DiskVolumeItem primaryDisk = selectPrimaryDisk(disks);

        String hostname = resolveHostname(os);
        String osName = resolveOsName(os);
        String architecture = resolveArchitecture();
        long uptimeSeconds = Math.max(0L, os.getSystemUptime());
        String uptimeFormatted = formatUptime(uptimeSeconds);
        String bootTimeFormatted = resolveBootTime(os, now, uptimeSeconds);
        int processCount = safeProcessCount(os);

        if (appProperties.getMonitoring().isPersistSnapshots()) {
            persistSnapshotIfDue(now, hostname, cpuPercent, mem, primaryDisk, uptimeSeconds);
        }

        int activeInfraAlerts = alertRepository
                .findBySourceTypeAndResolvedFalseOrderByCreatedAtDesc(DATA_SOURCE)
                .size();

        return new InfrastructureOverviewResponse(
                DATA_SOURCE,
                false,
                hostname,
                osName,
                architecture,
                cpuPercent,
                coresPhysical,
                coresLogical,
                mem.totalGb(),
                mem.usedGb(),
                mem.availableGb(),
                mem.percent(),
                primaryDisk,
                uptimeSeconds,
                uptimeFormatted,
                bootTimeFormatted,
                processCount,
                activeInfraAlerts,
                now.toString()
        );
    }

    /**
     * Collect live CPU utilization and read historical CPU snapshots from SQLite.
     */
    @Transactional(readOnly = true)
    public CpuMetricsResponse getCpuMetrics(String rangeStr) {
        String normalizedRange = normalizeRange(rangeStr);
        CentralProcessor processor = systemInfo.getHardware().getProcessor();
        double currentPercent = sampleSystemCpuPercent(processor);
        List<Double> perCore = samplePerCoreCpuPercent(processor);
        int coresPhysical = Math.max(0, processor.getPhysicalProcessorCount());
        int coresLogical = Math.max(coresPhysical, processor.getLogicalProcessorCount());

        List<MetricHistoryPoint> history = queryHistory(normalizedRange, SystemMetricEntity::getCpuPercent);
        if (history.isEmpty()) {
            Instant now = Instant.now();
            history = List.of(new MetricHistoryPoint(
                    HISTORY_LABEL_FORMATTER.format(now),
                    currentPercent,
                    now.toString()
            ));
        }

        return new CpuMetricsResponse(
                DATA_SOURCE,
                false,
                normalizedRange,
                currentPercent,
                perCore,
                coresPhysical,
                coresLogical,
                history
        );
    }

    /**
     * Collect live RAM utilization and read historical RAM snapshots from SQLite.
     */
    @Transactional(readOnly = true)
    public MemoryMetricsResponse getMemoryMetrics(String rangeStr) {
        String normalizedRange = normalizeRange(rangeStr);
        MemorySnapshot mem = readMemorySnapshot(systemInfo.getHardware().getMemory());

        List<MetricHistoryPoint> history = queryHistory(normalizedRange, SystemMetricEntity::getMemoryPercent);
        if (history.isEmpty()) {
            Instant now = Instant.now();
            history = List.of(new MetricHistoryPoint(
                    HISTORY_LABEL_FORMATTER.format(now),
                    mem.percent(),
                    now.toString()
            ));
        }

        return new MemoryMetricsResponse(
                DATA_SOURCE,
                false,
                normalizedRange,
                mem.totalGb(),
                mem.usedGb(),
                mem.availableGb(),
                mem.percent(),
                history
        );
    }

    /**
     * Collect all accessible Windows logical disk partitions without fabricating missing drives.
     */
    public DiskListResponse getDiskMetrics() {
        List<DiskVolumeItem> disks = collectDisks(systemInfo.getOperatingSystem());
        return new DiskListResponse(DATA_SOURCE, false, disks.size(), disks);
    }

    /**
     * Return running Windows OS processes sorted by memory and CPU usage.
     */
    public ProcessListResponse getRunningProcesses(String search, int limit) {
        String searchLower = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        int effectiveLimit = Math.max(1, Math.min(200, limit));
        OperatingSystem os = systemInfo.getOperatingSystem();

        List<OSProcess> rawProcesses;
        try {
            rawProcesses = os.getProcesses(null, OperatingSystem.ProcessSorting.RSS_DESC, 0);
        } catch (RuntimeException ex) {
            return new ProcessListResponse(DATA_SOURCE, false, 0, List.of());
        }

        if (rawProcesses == null || rawProcesses.isEmpty()) {
            return new ProcessListResponse(DATA_SOURCE, false, 0, List.of());
        }

        Set<Integer> livePids = new HashSet<>(rawProcesses.size());
        List<ProcessItem> items = new ArrayList<>();

        for (OSProcess proc : rawProcesses) {
            if (proc == null) {
                continue;
            }
            int pid = proc.getProcessID();
            livePids.add(pid);

            String rawName = proc.getName();
            String name = (rawName == null || rawName.isBlank()) ? "pid-" + pid : rawName;
            if (!searchLower.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(searchLower)) {
                priorProcessSnapshots.put(pid, proc);
                continue;
            }

            OSProcess prior = priorProcessSnapshots.put(pid, proc);
            double cpuPct = computeProcessCpuPercent(proc, prior);
            double memoryMb = round1(Math.max(0L, proc.getResidentSetSize()) / BYTES_PER_MB);
            String status = formatProcessState(proc.getState());
            String username = normalizeOptionalString(proc.getUser());

            items.add(new ProcessItem(pid, name, status, cpuPct, memoryMb, username));
        }

        priorProcessSnapshots.keySet().retainAll(livePids);

        items.sort(
                Comparator.comparingDouble(ProcessItem::memoryMb).reversed()
                        .thenComparing(Comparator.comparingDouble(ProcessItem::cpuPercent).reversed())
        );

        List<ProcessItem> limited = items.size() > effectiveLimit ? items.subList(0, effectiveLimit) : items;
        return new ProcessListResponse(DATA_SOURCE, false, limited.size(), List.copyOf(limited));
    }

    /**
     * Return available Windows OS services via OSHI, handling restricted/unsupported hosts safely.
     */
    public WindowsServiceListResponse getWindowsServices(String search, String status) {
        String searchLower = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String statusLower = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        OperatingSystem os = systemInfo.getOperatingSystem();

        List<OSService> rawServices;
        try {
            rawServices = os.getServices();
        } catch (UnsupportedOperationException ex) {
            return new WindowsServiceListResponse(
                    DATA_SOURCE,
                    false,
                    false,
                    "Windows service enumeration is not supported on this host.",
                    0,
                    List.of()
            );
        } catch (RuntimeException ex) {
            return new WindowsServiceListResponse(
                    DATA_SOURCE,
                    false,
                    true,
                    "Service access restricted by OS permissions: " + ex.getMessage(),
                    0,
                    List.of()
            );
        }

        if (rawServices == null) {
            return new WindowsServiceListResponse(
                    DATA_SOURCE,
                    false,
                    false,
                    "Service telemetry unavailable from OSHI.",
                    0,
                    List.of()
            );
        }

        List<WindowsServiceItem> items = new ArrayList<>();
        for (OSService srv : rawServices) {
            if (srv == null) {
                continue;
            }
            String name = normalizeOptionalString(srv.getName());
            if (name == null) {
                continue;
            }
            String displayName = name;
            String srvStatus = formatServiceState(srv.getState());
            Integer pid = srv.getProcessID() > 0 ? srv.getProcessID() : null;

            if (!searchLower.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(searchLower)) {
                continue;
            }
            if (!statusLower.isEmpty() && !srvStatus.toLowerCase(Locale.ROOT).equals(statusLower)) {
                continue;
            }

            items.add(new WindowsServiceItem(name, displayName, srvStatus, "N/A (OSHI)", pid));
        }

        items.sort(
                Comparator.comparing((WindowsServiceItem s) -> !"Running".equals(s.status()))
                        .thenComparing(s -> s.displayName().toLowerCase(Locale.ROOT))
        );

        String note = items.isEmpty() && rawServices.isEmpty()
                ? "No OS services reported by host (OSHI)."
                : null;
        return new WindowsServiceListResponse(DATA_SOURCE, false, true, note, items.size(), List.copyOf(items));
    }

    private void persistSnapshotIfDue(
            Instant now,
            String hostname,
            double cpuPercent,
            MemorySnapshot mem,
            DiskVolumeItem primaryDisk,
            long uptimeSeconds
    ) {
        long minInterval = Math.max(0L, appProperties.getMonitoring().getMinPersistIntervalSeconds());
        Optional<SystemMetricEntity> latestOpt = systemMetricRepository.findTopByOrderByRecordedAtDesc();
        if (latestOpt.isPresent() && minInterval > 0) {
            long elapsedSeconds = Math.abs(Duration.between(latestOpt.get().getRecordedAt(), now).getSeconds());
            if (elapsedSeconds < minInterval) {
                return;
            }
        }

        SystemMetricEntity entity = new SystemMetricEntity();
        entity.setHostname(hostname);
        entity.setCpuPercent(cpuPercent);
        entity.setMemoryPercent(mem.percent());
        entity.setMemoryUsedGb(mem.usedGb());
        entity.setMemoryTotalGb(mem.totalGb());
        entity.setDiskPercent(primaryDisk != null ? primaryDisk.percent() : 0.0);
        entity.setDiskUsedGb(primaryDisk != null ? primaryDisk.usedGb() : 0.0);
        entity.setDiskFreeGb(primaryDisk != null ? primaryDisk.freeGb() : 0.0);
        entity.setUptimeSeconds(uptimeSeconds);
        entity.setRecordedAt(now);
        systemMetricRepository.save(entity);

        ApplicationSettingsEntity settings = settingsRepository.findById(1).orElseGet(ApplicationSettingsEntity::new);
        syncThresholdAlert(
                "CPU",
                cpuPercent,
                settings.getCpuWarnThreshold(),
                String.format(Locale.ROOT, "High Windows CPU Utilization (%.1f%%)", cpuPercent),
                String.format(Locale.ROOT, "Local Windows CPU usage %.1f%% exceeded threshold %d%% on %s.",
                        cpuPercent, settings.getCpuWarnThreshold(), hostname),
                now
        );
        syncThresholdAlert(
                "MEMORY",
                mem.percent(),
                settings.getRamWarnThreshold(),
                String.format(Locale.ROOT, "High Windows Memory Utilization (%.1f%%)", mem.percent()),
                String.format(Locale.ROOT, "Local Windows RAM usage %.1f%% (%.2f/%.2f GB) exceeded threshold %d%%.",
                        mem.percent(), mem.usedGb(), mem.totalGb(), settings.getRamWarnThreshold()),
                now
        );
        if (primaryDisk != null) {
            syncThresholdAlert(
                    "DISK",
                    primaryDisk.percent(),
                    settings.getDiskWarnThreshold(),
                    String.format(Locale.ROOT, "High Disk Utilization on %s (%.1f%%)", primaryDisk.mount(), primaryDisk.percent()),
                    String.format(Locale.ROOT, "Volume %s usage %.1f%% (%.1f GB free) exceeded threshold %d%%.",
                            primaryDisk.mount(), primaryDisk.percent(), primaryDisk.freeGb(), settings.getDiskWarnThreshold()),
                    now
            );
        }
    }

    private void syncThresholdAlert(
            String category,
            double currentValue,
            int threshold,
            String title,
            String message,
            Instant now
    ) {
        List<AlertEntity> unresolved = alertRepository.findBySourceTypeAndResolvedFalseOrderByCreatedAtDesc(DATA_SOURCE);
        AlertEntity existing = unresolved.stream()
                .filter(a -> category.equals(a.getCategory()))
                .findFirst()
                .orElse(null);

        if (currentValue >= threshold) {
            String severity = currentValue >= Math.min(98, threshold + 12) ? "Critical" : "Warning";
            if (existing == null) {
                AlertEntity alert = new AlertEntity();
                alert.setSourceType(DATA_SOURCE);
                alert.setSeverity(severity);
                alert.setCategory(category);
                alert.setTitle(title);
                alert.setMessage(message);
                alert.setErrorCode(null);
                alert.setResolved(false);
                alert.setCreatedAt(now);
                alertRepository.save(alert);
            } else {
                existing.setSeverity(severity);
                existing.setTitle(title);
                existing.setMessage(message);
                alertRepository.save(existing);
            }
        } else if (existing != null) {
            existing.setResolved(true);
            alertRepository.save(existing);
        }
    }

    private double sampleSystemCpuPercent(CentralProcessor processor) {
        synchronized (cpuTickLock) {
            if (previousSystemTicks == null) {
                long[] startTicks = processor.getSystemCpuLoadTicks();
                if (previousProcessorTicks == null) {
                    previousProcessorTicks = processor.getProcessorCpuLoadTicks();
                }
                sleepBriefly(INITIAL_CPU_SAMPLE_MS);
                double load = processor.getSystemCpuLoadBetweenTicks(startTicks);
                previousSystemTicks = processor.getSystemCpuLoadTicks();
                return clampAndRoundPercent(load * 100.0);
            }
            double load = processor.getSystemCpuLoadBetweenTicks(previousSystemTicks);
            previousSystemTicks = processor.getSystemCpuLoadTicks();
            return clampAndRoundPercent(load * 100.0);
        }
    }

    private List<Double> samplePerCoreCpuPercent(CentralProcessor processor) {
        synchronized (cpuTickLock) {
            if (previousProcessorTicks == null) {
                long[][] startTicks = processor.getProcessorCpuLoadTicks();
                sleepBriefly(INITIAL_CPU_SAMPLE_MS);
                double[] loads = processor.getProcessorCpuLoadBetweenTicks(startTicks);
                previousProcessorTicks = processor.getProcessorCpuLoadTicks();
                return mapCoreLoads(loads);
            }
            double[] loads = processor.getProcessorCpuLoadBetweenTicks(previousProcessorTicks);
            previousProcessorTicks = processor.getProcessorCpuLoadTicks();
            return mapCoreLoads(loads);
        }
    }

    private List<Double> mapCoreLoads(double[] loads) {
        if (loads == null) {
            return List.of();
        }
        List<Double> result = new ArrayList<>(loads.length);
        for (double load : loads) {
            result.add(clampAndRoundPercent(load * 100.0));
        }
        return List.copyOf(result);
    }

    private MemorySnapshot readMemorySnapshot(GlobalMemory memory) {
        long totalBytes = Math.max(0L, memory.getTotal());
        long availBytes = Math.max(0L, Math.min(totalBytes, memory.getAvailable()));
        long usedBytes = Math.max(0L, totalBytes - availBytes);
        double totalGb = round2(totalBytes / BYTES_PER_GB);
        double usedGb = round2(usedBytes / BYTES_PER_GB);
        double availGb = round2(availBytes / BYTES_PER_GB);
        double percent = totalBytes > 0 ? clampAndRoundPercent((usedBytes * 100.0) / totalBytes) : 0.0;
        return new MemorySnapshot(totalGb, usedGb, availGb, percent);
    }

    private List<DiskVolumeItem> collectDisks(OperatingSystem os) {
        FileSystem fileSystem = os.getFileSystem();
        if (fileSystem == null) {
            return List.of();
        }
        List<OSFileStore> stores;
        try {
            stores = fileSystem.getFileStores();
        } catch (RuntimeException ex) {
            return List.of();
        }
        if (stores == null) {
            return List.of();
        }

        List<DiskVolumeItem> disks = new ArrayList<>();
        Set<String> seenMounts = new HashSet<>();

        for (OSFileStore store : stores) {
            if (store == null) {
                continue;
            }
            try {
                String mount = normalizeOptionalString(store.getMount());
                if (mount == null) {
                    continue;
                }
                String mountKey = mount.toUpperCase(Locale.ROOT);
                if (!seenMounts.add(mountKey)) {
                    continue;
                }

                String fsType = normalizeOptionalString(store.getType());
                if (fsType != null) {
                    String lowerType = fsType.toLowerCase(Locale.ROOT);
                    if (lowerType.contains("cdrom") || lowerType.contains("iso9660") || lowerType.contains("udf")) {
                        continue;
                    }
                }

                long total = store.getTotalSpace();
                if (total <= 0L) {
                    continue;
                }
                long free = Math.max(0L, Math.min(total, store.getUsableSpace()));
                long used = Math.max(0L, total - free);
                double percent = clampAndRoundPercent((used * 100.0) / total);

                String device = Optional.ofNullable(normalizeOptionalString(store.getVolume()))
                        .or(() -> Optional.ofNullable(normalizeOptionalString(store.getName())))
                        .orElse(mount);

                disks.add(new DiskVolumeItem(
                        mount,
                        device,
                        fsType != null ? fsType : "Unknown",
                        round2(total / BYTES_PER_GB),
                        round2(used / BYTES_PER_GB),
                        round2(free / BYTES_PER_GB),
                        percent
                ));
            } catch (RuntimeException ignored) {
                // Skip inaccessible or unmounted volumes cleanly
            }
        }
        return List.copyOf(disks);
    }

    private DiskVolumeItem selectPrimaryDisk(List<DiskVolumeItem> disks) {
        if (disks.isEmpty()) {
            return null;
        }
        String sysDrive = System.getenv("SystemDrive");
        String targetMount = ((sysDrive == null || sysDrive.isBlank()) ? "C:" : sysDrive.trim()) + "\\";
        for (DiskVolumeItem disk : disks) {
            if (disk.mount().equalsIgnoreCase(targetMount)) {
                return disk;
            }
        }
        return disks.get(0);
    }

    private List<MetricHistoryPoint> queryHistory(String range, ToDoubleFunction<SystemMetricEntity> extractor) {
        int hours = switch (range) {
            case "6H" -> 6;
            case "24H" -> 24;
            default -> 1;
        };
        Instant cutoff = Instant.now().minus(hours, ChronoUnit.HOURS);
        List<SystemMetricEntity> rows = systemMetricRepository.findByRecordedAtGreaterThanEqualOrderByRecordedAtAsc(cutoff);
        if (rows.size() > MAX_HISTORY_POINTS) {
            rows = rows.subList(rows.size() - MAX_HISTORY_POINTS, rows.size());
        }
        List<MetricHistoryPoint> points = new ArrayList<>(rows.size());
        for (SystemMetricEntity row : rows) {
            points.add(new MetricHistoryPoint(
                    HISTORY_LABEL_FORMATTER.format(row.getRecordedAt()),
                    round1(extractor.applyAsDouble(row)),
                    row.getRecordedAt().toString()
            ));
        }
        return List.copyOf(points);
    }

    private String normalizeRange(String range) {
        if (range == null || range.isBlank()) {
            return "1H";
        }
        String upper = range.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("1H", "6H", "24H").contains(upper)) {
            throw new IllegalArgumentException("Invalid range '" + range + "'. Expected one of: 1H, 6H, 24H.");
        }
        return upper;
    }

    private String resolveHostname(OperatingSystem os) {
        try {
            if (os.getNetworkParams() != null) {
                String oshiHost = normalizeOptionalString(os.getNetworkParams().getHostName());
                if (oshiHost != null) {
                    return oshiHost;
                }
            }
        } catch (RuntimeException ignored) {
            // Fallback to JDK networking
        }
        try {
            String host = normalizeOptionalString(InetAddress.getLocalHost().getHostName());
            if (host != null) {
                return host;
            }
        } catch (UnknownHostException ignored) {
            // Return explicit unknown indicator
        }
        return "Unknown";
    }

    private String resolveOsName(OperatingSystem os) {
        String javaOs = System.getProperty("os.name", "");
        OperatingSystem.OSVersionInfo ver = null;
        try {
            ver = os.getVersionInfo();
        } catch (RuntimeException ignored) {
            // Safe fallback below
        }
        String build = ver != null ? normalizeOptionalString(ver.getBuildNumber()) : null;
        String baseName = !javaOs.isBlank() ? javaOs : normalizeOptionalString(os.getFamily());
        if (baseName == null) {
            baseName = "Windows";
        }
        return build != null ? baseName + " (Build " + build + ")" : baseName;
    }

    private String resolveArchitecture() {
        String arch = System.getProperty("os.arch", "Unknown");
        if ("amd64".equalsIgnoreCase(arch)) {
            return "AMD64";
        }
        return arch;
    }

    private String resolveBootTime(OperatingSystem os, Instant now, long uptimeSeconds) {
        long bootEpochSec = os.getSystemBootTime();
        if (bootEpochSec > 0L) {
            return BOOT_TIME_FORMATTER.format(Instant.ofEpochSecond(bootEpochSec));
        }
        if (uptimeSeconds > 0L) {
            return BOOT_TIME_FORMATTER.format(now.minusSeconds(uptimeSeconds));
        }
        return "Unavailable";
    }

    private int safeProcessCount(OperatingSystem os) {
        try {
            return Math.max(0, os.getProcessCount());
        } catch (RuntimeException ex) {
            return 0;
        }
    }

    private double computeProcessCpuPercent(OSProcess current, OSProcess prior) {
        double raw = prior != null
                ? current.getProcessCpuLoadBetweenTicks(prior)
                : current.getProcessCpuLoadCumulative();
        if (Double.isNaN(raw) || Double.isInfinite(raw) || raw < 0.0) {
            return 0.0;
        }
        return clampAndRoundPercent(raw * 100.0);
    }

    private String formatProcessState(OSProcess.State state) {
        if (state == null) {
            return "Unknown";
        }
        String lower = state.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private String formatServiceState(OSService.State state) {
        if (state == null) {
            return "Unknown";
        }
        return switch (state) {
            case RUNNING -> "Running";
            case STOPPED -> "Stopped";
            default -> "Unknown";
        };
    }

    private String formatUptime(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        long days = safe / 86400L;
        long rem = safe % 86400L;
        long hours = rem / 3600L;
        long minutes = (rem % 3600L) / 60L;
        return String.format(Locale.ROOT, "%dd %02dh %02dm", days, hours, minutes);
    }

    private String normalizeOptionalString(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private double clampAndRoundPercent(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        double clamped = Math.max(0.0, Math.min(100.0, value));
        return round1(clamped);
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void sleepBriefly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private record MemorySnapshot(double totalGb, double usedGb, double availableGb, double percent) {
    }
}
