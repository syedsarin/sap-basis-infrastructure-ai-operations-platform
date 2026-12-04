package com.sapbasis.ops.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Overview telemetry returned by the SAP Simulator ({@code SIMULATED_DATA}).
 */
public record SapSimulatorOverviewResponse(
        @JsonProperty("data_source") String dataSource,
        @JsonProperty("is_simulated") boolean isSimulated,
        @JsonProperty("scenario_id") String scenarioId,
        @JsonProperty("name") String name,
        @JsonProperty("description") String description,
        @JsonProperty("sid") String sid,
        @JsonProperty("instance_number") String instanceNumber,
        @JsonProperty("client") String client,
        @JsonProperty("system_role") String systemRole,
        @JsonProperty("application_server") String applicationServer,
        @JsonProperty("database_type") String databaseType,
        @JsonProperty("sap_kernel_version") String sapKernelVersion,
        @JsonProperty("system_status") String systemStatus,
        @JsonProperty("system_uptime") String systemUptime,
        @JsonProperty("product_version") String productVersion,
        @JsonProperty("instanceStatus") String instanceStatus,
        @JsonProperty("activeWPs") String activeWPs,
        @JsonProperty("failedJobs") int failedJobs,
        @JsonProperty("rfcStatus") String rfcStatus,
        @JsonProperty("dbStatus") String dbStatus,
        @JsonProperty("dialogResponseMs") int dialogResponseMs,
        @JsonProperty("hanaMemUsedGB") double hanaMemUsedGB,
        @JsonProperty("hanaMemTotalGB") double hanaMemTotalGB,
        @JsonProperty("instances") List<SapInstanceInfo> instances,
        @JsonProperty("software_components") List<SapSoftwareComponent> softwareComponents,
        @JsonProperty("available_scenarios") List<SapScenarioOption> availableScenarios
) {
}
