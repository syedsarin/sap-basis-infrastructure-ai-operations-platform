package com.sapbasis.ops.service;

import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests verifying {@link SapSimulatorService} delegates cleanly to {@link SapProvider}.
 */
@ExtendWith(MockitoExtension.class)
class SapSimulatorServiceTest {

    @Mock
    private SapProvider sapProvider;

    @Test
    void delegatesAllOperationsToConfiguredSapProvider() {
        SapSimulatorService service = new SapSimulatorService(sapProvider);
        SapSimulatorOverviewResponse expected = mock(SapSimulatorOverviewResponse.class);
        when(sapProvider.getOverview()).thenReturn(expected);
        when(sapProvider.setScenario("rfc_failure")).thenReturn(expected);

        assertThat(service.getOverview()).isSameAs(expected);
        assertThat(service.switchScenario("rfc_failure")).isSameAs(expected);

        service.getWorkProcesses("ENQ", "ALL");
        service.getBackgroundJobs("CANCELLED");
        service.getRfcConnections();
        service.testRfcConnection("SAPOSS");
        service.getAlerts(true);

        verify(sapProvider).getWorkProcesses("ENQ", "ALL");
        verify(sapProvider).getBackgroundJobs("CANCELLED");
        verify(sapProvider).getRfcConnections();
        verify(sapProvider).testRfcConnection("SAPOSS");
        verify(sapProvider).getAlerts(true);
    }
}
