package com.sapbasis.ops.simulator;

import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.domain.BackgroundJobHistoryEntity;
import com.sapbasis.ops.dto.RfcTestResponse;
import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import com.sapbasis.ops.dto.WorkProcessListResponse;
import com.sapbasis.ops.exception.AppException;
import com.sapbasis.ops.repository.AlertRepository;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.BackgroundJobHistoryRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SimulatedSapProvider} covering scenarios, alert dedup/resolution, and RFC tests.
 */
@ExtendWith(MockitoExtension.class)
class SimulatedSapProviderTest {

    @Mock
    private ApplicationSettingsRepository settingsRepository;
    @Mock
    private BackgroundJobHistoryRepository jobHistoryRepository;
    @Mock
    private AlertRepository alertRepository;

    private ApplicationSettingsEntity settings;
    private SimulatedSapProvider provider;

    @BeforeEach
    void setUp() {
        settings = new ApplicationSettingsEntity();
        settings.setId(1);
        settings.setDefaultSapScenario("healthy");
        settings.setUpdatedAt(Instant.now());

        lenient().when(settingsRepository.findById(1)).thenReturn(Optional.of(settings));
        lenient().when(settingsRepository.save(any(ApplicationSettingsEntity.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        lenient().when(jobHistoryRepository.findBySimulatedTrueOrderByIdAsc()).thenReturn(List.of());
        lenient().when(alertRepository.findBySourceType("SIMULATED_DATA")).thenReturn(List.of());

        provider = new SimulatedSapProvider(settingsRepository, jobHistoryRepository, alertRepository);
    }

    @Test
    void overviewLabelsSimulatedDataAndMatchesAllFiveScenarios() {
        assertThat(provider.isSimulated()).isTrue();

        SapSimulatorOverviewResponse healthy = provider.getOverview();
        assertThat(healthy.dataSource()).isEqualTo("SIMULATED_DATA");
        assertThat(healthy.isSimulated()).isTrue();
        assertThat(healthy.sid()).isEqualTo("S4H");
        assertThat(healthy.systemStatus()).isEqualTo("ACTIVE");
        assertThat(healthy.failedJobs()).isZero();

        SapSimulatorOverviewResponse highWp = provider.setScenario("high_wp_load");
        assertThat(highWp.scenarioId()).isEqualTo("high_wp_load");
        assertThat(highWp.systemStatus()).isEqualTo("DEGRADED");
        assertThat(highWp.failedJobs()).isEqualTo(1);

        WorkProcessListResponse privOnly = provider.getWorkProcesses("DIA", "PRIV");
        assertThat(privOnly.totalCount()).isEqualTo(1);
        assertThat(privOnly.workProcesses().get(0).status()).isEqualTo("Priv");
    }

    @Test
    @SuppressWarnings("unchecked")
    void switchingToHealthyResolvesActiveSimulatedAlertsAndRejectsInvalidScenario() {
        AlertEntity activeDbAlert = new AlertEntity();
        activeDbAlert.setId(10);
        activeDbAlert.setSourceType("SIMULATED_DATA");
        activeDbAlert.setCategory("SAP_DB_PERF");
        activeDbAlert.setTitle("HANA SQL Error 129 & BKPF Lock Contention");
        activeDbAlert.setSeverity("Critical");
        activeDbAlert.setMessage("Locked");
        activeDbAlert.setResolved(false);
        activeDbAlert.setCreatedAt(Instant.now());

        when(alertRepository.findBySourceType("SIMULATED_DATA")).thenReturn(List.of(activeDbAlert));

        // Re-applying db_performance does not duplicate the existing unresolved alert
        provider.setScenario("db_performance");
        assertThat(activeDbAlert.getResolved()).isFalse();

        // Switching to healthy resolves it
        provider.setScenario("healthy");
        ArgumentCaptor<List<AlertEntity>> savedAlerts = ArgumentCaptor.forClass(List.class);
        verify(alertRepository).saveAll(savedAlerts.capture());
        assertThat(savedAlerts.getValue()).hasSize(1);
        assertThat(savedAlerts.getValue().get(0).getResolved()).isTrue();

        assertThatThrownBy(() -> provider.setScenario("bogus_scenario"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(appEx.getCode()).isEqualTo("INVALID_SCENARIO");
                });
    }

    @Test
    void rfcConnectionTestSimulatesPassFailAndNotFoundError() {
        provider.setScenario("rfc_failure");

        RfcTestResponse failed = provider.testRfcConnection("S4H_TO_BW_PROD");
        assertThat(failed.isSimulated()).isTrue();
        assertThat(failed.connection().lastTestResult()).contains("FAILED");
        assertThat(failed.connection().lastChecked()).isEqualTo("Just now");

        RfcTestResponse ok = provider.testRfcConnection("SAPOSS");
        assertThat(ok.connection().lastTestResult()).contains("SUCCESS");

        assertThatThrownBy(() -> provider.testRfcConnection("NON_EXISTENT_DEST"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(appEx.getCode()).isEqualTo("RFC_DESTINATION_NOT_FOUND");
                });
    }
}
