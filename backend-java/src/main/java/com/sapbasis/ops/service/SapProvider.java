package com.sapbasis.ops.service;

import com.sapbasis.ops.dto.BackgroundJobListResponse;
import com.sapbasis.ops.dto.RfcConnectionListResponse;
import com.sapbasis.ops.dto.RfcTestResponse;
import com.sapbasis.ops.dto.SapAlertListResponse;
import com.sapbasis.ops.dto.SapSimulatorOverviewResponse;
import com.sapbasis.ops.dto.WorkProcessListResponse;

/**
 * Abstraction decoupling simulated SAP datasets from future authorized live SAP connectors.
 */
public interface SapProvider {

    /**
     * Return {@code true} when backed by simulated telemetry, {@code false} for live SAP systems.
     */
    boolean isSimulated();

    /**
     * Return SAP system, instance, software component, and database overview metrics.
     */
    SapSimulatorOverviewResponse getOverview();

    /**
     * Switch active simulation scenario (or reject if unsupported by the active provider).
     */
    SapSimulatorOverviewResponse setScenario(String scenarioId);

    /**
     * Return SM50-style work process entries and per-type summary.
     */
    WorkProcessListResponse getWorkProcesses(String wpType, String status);

    /**
     * Return SM37-style background job list and status counts.
     */
    BackgroundJobListResponse getBackgroundJobs(String status);

    /**
     * Return SM59-style RFC destination list.
     */
    RfcConnectionListResponse getRfcConnections();

    /**
     * Execute a connection check against a target RFC destination.
     */
    RfcTestResponse testRfcConnection(String destinationName);

    /**
     * Return SAP operational alerts.
     */
    SapAlertListResponse getAlerts(boolean includeResolved);
}
