package com.sapbasis.ops.service;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.SystemMetricEntity;
import com.sapbasis.ops.dto.CpuMetricsResponse;
import com.sapbasis.ops.dto.DiskListResponse;
import com.sapbasis.ops.dto.InfrastructureOverviewResponse;
import com.sapbasis.ops.dto.MemoryMetricsResponse;
import com.sapbasis.ops.dto.ProcessListResponse;
import com.sapbasis.ops.dto.WindowsServiceListResponse;
import com.sapbasis.ops.repository.AlertRepository;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.SystemMetricRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.FileSystem;
import oshi.software.os.NetworkParams;
import oshi.software.os.OSFileStore;
import oshi.software.os.OSProcess;
import oshi.software.os.OSService;
import oshi.software.os.OperatingSystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link WindowsMonitorService} using mocked OSHI hardware/OS abstractions.
 */
@ExtendWith(MockitoExtension.class)
class WindowsMonitorServiceTest {

    private static final long GB = 1024L * 1024L * 1024L;
    private static final long MB = 1024L * 1024L;

    @Mock
    private SystemInfo systemInfo;
    @Mock
    private HardwareAbstractionLayer hardware;
    @Mock
    private CentralProcessor processor;
    @Mock
    private GlobalMemory memory;
    @Mock
    private OperatingSystem operatingSystem;
    @Mock
    private NetworkParams networkParams;
    @Mock
    private FileSystem fileSystem;
    @Mock
    private SystemMetricRepository systemMetricRepository;
    @Mock
    private AlertRepository alertRepository;
    @Mock
    private ApplicationSettingsRepository settingsRepository;

    private AppProperties appProperties;
    private WindowsMonitorService service;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getMonitoring().setPersistSnapshots(false);
        appProperties.getMonitoring().setMinPersistIntervalSeconds(10L);

        lenient().when(systemInfo.getHardware()).thenReturn(hardware);
        lenient().when(systemInfo.getOperatingSystem()).thenReturn(operatingSystem);
        lenient().when(hardware.getProcessor()).thenReturn(processor);
        lenient().when(hardware.getMemory()).thenReturn(memory);
        lenient().when(operatingSystem.getFileSystem()).thenReturn(fileSystem);
        lenient().when(operatingSystem.getNetworkParams()).thenReturn(networkParams);

        service = new WindowsMonitorService(
                systemInfo,
                appProperties,
                systemMetricRepository,
                alertRepository,
                settingsRepository
        );
    }

    @Test
    void mapsCpuRamDiskAndOsTelemetryDynamicallyWithoutHardcodedValues() {
        when(processor.getSystemCpuLoadTicks()).thenReturn(new long[] {1, 2, 3, 4});
        when(processor.getSystemCpuLoadBetweenTicks(any())).thenReturn(0.376, 0.642);
        when(processor.getPhysicalProcessorCount()).thenReturn(4);
        when(processor.getLogicalProcessorCount()).thenReturn(8);

        when(memory.getTotal()).thenReturn(16L * GB);
        when(memory.getAvailable()).thenReturn(4L * GB);

        OSFileStore dStore = mock(OSFileStore.class);
        when(dStore.getMount()).thenReturn("D:\\");
        when(dStore.getType()).thenReturn("NTFS");
        when(dStore.getTotalSpace()).thenReturn(200L * GB);
        when(dStore.getUsableSpace()).thenReturn(150L * GB);
        when(dStore.getVolume()).thenReturn("DataDrive");

        OSFileStore cStore = mock(OSFileStore.class);
        when(cStore.getMount()).thenReturn("C:\\");
        when(cStore.getType()).thenReturn("NTFS");
        when(cStore.getTotalSpace()).thenReturn(100L * GB);
        when(cStore.getUsableSpace()).thenReturn(25L * GB);
        when(cStore.getVolume()).thenReturn("SystemDrive");

        OSFileStore cdRom = mock(OSFileStore.class);
        when(cdRom.getMount()).thenReturn("E:\\");
        when(cdRom.getType()).thenReturn("cdrom");

        when(fileSystem.getFileStores()).thenReturn(List.of(dStore, cStore, cdRom));

        OperatingSystem.OSVersionInfo ver = mock(OperatingSystem.OSVersionInfo.class);
        when(ver.getBuildNumber()).thenReturn("22631");
        when(operatingSystem.getVersionInfo()).thenReturn(ver);
        when(networkParams.getHostName()).thenReturn("WIN11-NODE-A");
        when(operatingSystem.getSystemUptime()).thenReturn(3665L);
        when(operatingSystem.getSystemBootTime()).thenReturn(1_700_000_000L);
        when(operatingSystem.getProcessCount()).thenReturn(142);
        when(alertRepository.findBySourceTypeAndResolvedFalseOrderByCreatedAtDesc("REAL_WINDOWS_DATA"))
                .thenReturn(List.of());

        InfrastructureOverviewResponse first = service.getOverview();
        assertThat(first.dataSource()).isEqualTo("REAL_WINDOWS_DATA");
        assertThat(first.isSimulated()).isFalse();
        assertThat(first.hostname()).isEqualTo("WIN11-NODE-A");
        assertThat(first.osName()).contains("22631");
        assertThat(first.cpuPercent()).isEqualTo(37.6);
        assertThat(first.cpuCoresPhysical()).isEqualTo(4);
        assertThat(first.cpuCoresLogical()).isEqualTo(8);
        assertThat(first.memoryTotalGb()).isEqualTo(16.0);
        assertThat(first.memoryUsedGb()).isEqualTo(12.0);
        assertThat(first.memoryAvailableGb()).isEqualTo(4.0);
        assertThat(first.memoryPercent()).isEqualTo(75.0);
        assertThat(first.diskPrimary()).isNotNull();
        assertThat(first.diskPrimary().mount()).isEqualTo("C:\\");
        assertThat(first.diskPrimary().percent()).isEqualTo(75.0);
        assertThat(first.uptimeFormatted()).isEqualTo("0d 01h 01m");
        assertThat(first.processCount()).isEqualTo(142);

        // Second call verifies dynamic change (not hardcoded) and skips DB write when disabled
        InfrastructureOverviewResponse second = service.getOverview();
        assertThat(second.cpuPercent()).isEqualTo(64.2);
        verify(systemMetricRepository, never()).save(any());

        DiskListResponse disks = service.getDiskMetrics();
        assertThat(disks.totalCount()).isEqualTo(2);
    }

    @Test
    void throttlesPersistenceAndSyncsAlertsWhenEnabled() {
        appProperties.getMonitoring().setPersistSnapshots(true);
        appProperties.getMonitoring().setMinPersistIntervalSeconds(10L);

        when(processor.getSystemCpuLoadTicks()).thenReturn(new long[] {1, 2, 3, 4});
        when(processor.getSystemCpuLoadBetweenTicks(any())).thenReturn(0.88);
        when(processor.getPhysicalProcessorCount()).thenReturn(2);
        when(processor.getLogicalProcessorCount()).thenReturn(4);
        when(memory.getTotal()).thenReturn(8L * GB);
        when(memory.getAvailable()).thenReturn(1L * GB);
        when(fileSystem.getFileStores()).thenReturn(List.of());
        when(networkParams.getHostName()).thenReturn("WIN11-NODE-B");
        when(operatingSystem.getSystemUptime()).thenReturn(120L);
        when(operatingSystem.getSystemBootTime()).thenReturn(1_700_000_000L);
        when(operatingSystem.getProcessCount()).thenReturn(50);

        ApplicationSettingsEntity settings = new ApplicationSettingsEntity();
        settings.setCpuWarnThreshold(75);
        settings.setRamWarnThreshold(80);
        settings.setDiskWarnThreshold(85);
        when(settingsRepository.findById(1)).thenReturn(Optional.of(settings));
        when(systemMetricRepository.findTopByOrderByRecordedAtDesc()).thenReturn(Optional.empty());
        when(alertRepository.findBySourceTypeAndResolvedFalseOrderByCreatedAtDesc("REAL_WINDOWS_DATA"))
                .thenReturn(List.of());

        service.getOverview();
        verify(systemMetricRepository).save(any(SystemMetricEntity.class));
        verify(alertRepository, org.mockito.Mockito.times(2)).save(any(AlertEntity.class));

        // Immediate retry within minPersistIntervalSeconds skips duplicate DB write
        SystemMetricEntity recent = new SystemMetricEntity();
        recent.setRecordedAt(Instant.now());
        when(systemMetricRepository.findTopByOrderByRecordedAtDesc()).thenReturn(Optional.of(recent));

        service.getOverview();
        verify(systemMetricRepository, org.mockito.Mockito.times(1)).save(any(SystemMetricEntity.class));
    }

    @Test
    void handlesCpuMemoryHistoryAndUnavailableServicesOrProcessesSafely() {
        when(processor.getSystemCpuLoadTicks()).thenReturn(new long[] {1, 2});
        when(processor.getSystemCpuLoadBetweenTicks(any())).thenReturn(0.25);
        when(processor.getProcessorCpuLoadTicks()).thenReturn(new long[][] {{1}, {2}});
        when(processor.getProcessorCpuLoadBetweenTicks(any())).thenReturn(new double[] {0.10, Double.NaN});
        when(processor.getPhysicalProcessorCount()).thenReturn(2);
        when(processor.getLogicalProcessorCount()).thenReturn(2);
        when(systemMetricRepository.findByRecordedAtGreaterThanEqualOrderByRecordedAtAsc(any()))
                .thenReturn(List.of());

        CpuMetricsResponse cpu = service.getCpuMetrics("1H");
        assertThat(cpu.currentPercent()).isEqualTo(25.0);
        assertThat(cpu.perCorePercent()).containsExactly(10.0, 0.0);
        assertThat(cpu.history()).hasSize(1);

        when(memory.getTotal()).thenReturn(0L);
        when(memory.getAvailable()).thenReturn(0L);
        MemoryMetricsResponse mem = service.getMemoryMetrics("6H");
        assertThat(mem.totalGb()).isEqualTo(0.0);
        assertThat(mem.percent()).isEqualTo(0.0);

        OSProcess p1 = mock(OSProcess.class);
        when(p1.getProcessID()).thenReturn(101);
        when(p1.getName()).thenReturn("java.exe");
        when(p1.getResidentSetSize()).thenReturn(256L * MB);
        when(p1.getProcessCpuLoadCumulative()).thenReturn(0.05);
        when(p1.getState()).thenReturn(OSProcess.State.RUNNING);
        when(p1.getUser()).thenReturn("SYSTEM");

        when(operatingSystem.getProcesses(any(), any(), anyInt())).thenReturn(List.of(p1));
        ProcessListResponse processes = service.getRunningProcesses("java", 10);
        assertThat(processes.totalCount()).isEqualTo(1);
        assertThat(processes.processes().get(0).memoryMb()).isEqualTo(256.0);

        when(operatingSystem.getServices()).thenThrow(new UnsupportedOperationException("Not available"));
        WindowsServiceListResponse unsupportedServices = service.getWindowsServices("", "");
        assertThat(unsupportedServices.supported()).isFalse();
        assertThat(unsupportedServices.services()).isEmpty();
        assertThat(unsupportedServices.note()).contains("not supported");
    }
}
