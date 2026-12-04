package com.sapbasis.ops.service;

import com.sapbasis.ops.dto.BackgroundJobListResponse;
import com.sapbasis.ops.dto.RfcConnectionListResponse;
import com.sapbasis.ops.dto.RfcTestResponse;
import com.sapbasis.ops.dto.SapAlertListResponse;
import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import com.sapbasis.ops.dto.WorkProcessListResponse;
import org.springframework.stereotype.Service;

/**
 * Service layer coordinating SAP operations through the configured {@link SapProvider}.
 */
@Service
public class SapSimulatorService {

    private final SapProvider sapProvider;

    public SapSimulatorService(SapProvider sapProvider) {
        this.sapProvider = sapProvider;
    }

    public SapSimulatorOverviewResponse getOverview() {
        return sapProvider.getOverview();
    }

    public SapSimulatorOverviewResponse switchScenario(String scenarioId) {
        return sapProvider.setScenario(scenarioId);
    }

    public WorkProcessListResponse getWorkProcesses(String type, String status) {
        return sapProvider.getWorkProcesses(type, status);
    }

    public BackgroundJobListResponse getBackgroundJobs(String status) {
        return sapProvider.getBackgroundJobs(status);
    }

    public RfcConnectionListResponse getRfcConnections() {
        return sapProvider.getRfcConnections();
    }

    public RfcTestResponse testRfcConnection(String name) {
        return sapProvider.testRfcConnection(name);
    }

    public SapAlertListResponse getAlerts(boolean includeResolved) {
        return sapProvider.getAlerts(includeResolved);
    }
}
