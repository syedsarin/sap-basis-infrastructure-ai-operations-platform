package com.sapbasis.ops.simulator;

import com.sapbasis.ops.dto.BackgroundJobItem;
import com.sapbasis.ops.dto.RfcConnectionItem;
import com.sapbasis.ops.dto.SapScenarioOption;
import com.sapbasis.ops.dto.SapSoftwareComponent;
import com.sapbasis.ops.dto.WorkProcessItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Structured simulated SAP S/4HANA datasets and 5 consistent operational scenarios ({@code SIMULATED_DATA}).
 */
public final class SapScenarioCatalog {

    public static final String DATA_SOURCE = "SIMULATED_DATA";
    public static final String DEFAULT_SCENARIO = "healthy";

    public static final List<SapSoftwareComponent> SOFTWARE_COMPONENTS = List.of(
            new SapSoftwareComponent("SAP_BASIS", "758", "0001", "SAPK-75801INSAPBASIS", "SAP Basis Component"),
            new SapSoftwareComponent("SAP_ABA", "75I", "0001", "SAPK-75I01INSAPABA", "Cross-Application Component"),
            new SapSoftwareComponent("S4CORE", "108", "0001", "SAPK-10801INS4CORE", "S/4HANA Core Enterprise"),
            new SapSoftwareComponent("SAP_GWFND", "758", "0001", "SAPK-75801INSAPGWFND", "SAP Gateway Foundation (Fiori OData)")
    );

    public static final Map<String, ScenarioDefinition> SCENARIOS = createScenarios();

    private SapScenarioCatalog() {
    }

    public static boolean isValidScenario(String scenarioId) {
        return scenarioId != null && SCENARIOS.containsKey(scenarioId);
    }

    public static List<SapScenarioOption> availableScenarioOptions() {
        return SCENARIOS.values().stream()
                .map(sc -> new SapScenarioOption(sc.scenarioId(), sc.name(), sc.description()))
                .toList();
    }

    public static List<WorkProcessItem> buildScenarioWorkProcesses(String scenarioId) {
        List<WorkProcessItem> wps = new ArrayList<>(List.of(
                new WorkProcessItem(0, "DIA", 10412, "Running", "", "4s", "1.2%", "22:55:10", "100", "FI_ANALYST01", "SAPLF040", "Read BKPF"),
                new WorkProcessItem(1, "DIA", 10416, "Running", "", "2s", "0.7%", "22:56:04", "100", "MM_BUYER04", "RM06EM00", "Read EKKO"),
                new WorkProcessItem(2, "DIA", 10420, "Waiting", "", "0s", "0.0%", "—", "", "", "", ""),
                new WorkProcessItem(3, "DIA", 10424, "Waiting", "", "0s", "0.0%", "—", "", "", "", ""),
                new WorkProcessItem(4, "DIA", 10428, "Waiting", "", "0s", "0.0%", "—", "", "", "", ""),
                new WorkProcessItem(5, "DIA", 10432, "Running", "", "1s", "0.4%", "22:58:22", "000", "DDIC", "SAPMSSY1", "RFC Processing"),
                new WorkProcessItem(6, "BTC", 10440, "Running", "", "112s", "4.3%", "22:45:00", "100", "BATCH_SCHED", "Z_FI_DAILY_SETTLEMENT", "Update ACDOCA"),
                new WorkProcessItem(7, "BTC", 10444, "Running", "", "27s", "1.9%", "22:52:10", "100", "BATCH_SCHED", "RSBTCDEL2", "Delete TBTCO"),
                new WorkProcessItem(8, "BTC", 10448, "Waiting", "", "0s", "0.0%", "—", "", "", "", ""),
                new WorkProcessItem(9, "UPD", 10452, "Running", "", "2s", "1.1%", "22:58:40", "100", "SD_CLERK02", "SAPMV45A", "Commit V1 Update"),
                new WorkProcessItem(10, "UPD", 10456, "Waiting", "", "0s", "0.0%", "—", "", "", "", ""),
                new WorkProcessItem(11, "SPO", 10460, "Running", "", "5s", "0.5%", "22:57:50", "100", "LOGISTICS_01", "RSPO0041", "Format PDF Spool #8821"),
                new WorkProcessItem(12, "ENQ", 10464, "Running", "", "1s", "0.3%", "21:00:00", "100", "SAPSYS", "SAPLSENA", "Enqueue Lock Table Monitor"),
                new WorkProcessItem(13, "ENQ", 10468, "Waiting", "", "0s", "0.0%", "—", "", "", "", "")
        ));

        switch (scenarioId) {
            case "high_wp_load" -> {
                wps.set(2, new WorkProcessItem(2, "DIA", 10420, "Running", "", "41s", "5.4%", "22:57:11", "100", "CO_CTRL02", "SAPLKEAK", "CO-PA Allocation"));
                wps.set(3, new WorkProcessItem(3, "DIA", 10424, "Priv", "PRIV", "184s", "14.6%", "22:54:50", "100", "Z_REP_USER", "ZFI_GL_EXTRACT_ALL", "Heap Memory Allocated"));
                wps.set(4, new WorkProcessItem(4, "DIA", 10428, "Running", "", "29s", "4.8%", "22:57:40", "100", "FI_USER09", "FAGLL03", "Sequential Read FAGLFLEXA"));
                wps.set(8, new WorkProcessItem(8, "BTC", 10448, "Running", "", "88s", "6.1%", "22:56:15", "100", "MRP_BATCH", "RMMRP000", "MRP Run Material Explosion"));
            }
            case "db_performance" -> {
                wps.set(0, withStateAndAction(wps.get(0), "On Hold", "DB_LOCK", "142s", "0.6%", "Waiting on BKPF Exclusive Lock"));
                wps.set(6, withStateAndAction(wps.get(6), "On Hold", "HANA_MEM", "612s", "1.2%", "ACDOCA SQL Statement Wait"));
                wps.set(9, withStateAndAction(wps.get(9), "On Hold", "DB_LOCK", "95s", "0.4%", "V1 Update Blocked by Lock"));
                wps.set(12, withStateAndAction(wps.get(12), "Running", "", "95s", "3.8%", "High Enqueue Lock Contention (BKPF)"));
            }
            case "app_server_issue" -> {
                wps.set(1, withStateAndAction(wps.get(1), "On Hold", "RESTART", "0s", "0.0%", "Dispatcher Reconnecting"));
                wps.set(3, new WorkProcessItem(3, "DIA", 10424, "Priv", "PRIV", "310s", "18.2%", "22:52:00", "100", "Z_REP_USER", "ZFI_GL_EXTRACT_ALL", "Memory Exhaustion"));
                wps.set(6, withStateAndAction(wps.get(6), "On Hold", "DP_WAIT", "520s", "0.2%", "PAS D00 Dispatcher Stall"));
                wps.set(10, withStateAndAction(wps.get(10), "On Hold", "DP_WAIT", "44s", "0.1%", "Update Queue Stalled"));
            }
            case "rfc_failure" -> {
                wps.set(5, withStateAndAction(wps.get(5), "On Hold", "RFC", "240s", "0.3%", "Waiting on RFC Gateway sapgw01"));
                wps.set(8, new WorkProcessItem(8, "BTC", 10448, "Running", "", "195s", "0.9%", "22:55:00", "100", "ALEREMOTE", "Z_BW_DELTA_EXTRACTION_FI", "RFC Timeout S4H_TO_BW_PROD"));
            }
            default -> {
                // healthy baseline
            }
        }
        return List.copyOf(wps);
    }

    public static List<BackgroundJobItem> buildScenarioJobs(String scenarioId) {
        List<BackgroundJobItem> jobs = new ArrayList<>(List.of(
                new BackgroundJobItem("14220100", "Z_FI_DAILY_SETTLEMENT", "BATCH_SCHED", "Immediate", "2026-12-03 21:45:00", "2026-12-03 21:45:00", "—", "25m 14s", "Active", "BTC-06", ""),
                new BackgroundJobItem("14215802", "SAP_COLLECTOR_FOR_PERFMONITOR", "DDIC", "Date/Time (Hourly)", "2026-12-03 21:00:00", "2026-12-03 21:00:02", "2026-12-03 21:02:18", "2m 16s", "Finished", "BTC-07", ""),
                new BackgroundJobItem("14213011", "Z_BW_DELTA_EXTRACTION_FI", "ALEREMOTE", "After Event", "2026-12-03 20:30:00", "2026-12-03 20:30:01", "2026-12-03 20:33:12", "3m 11s", "Finished", "BTC-08", ""),
                new BackgroundJobItem("14201500", "SAP_REORG_ABAPDUMPS", "BASIS_ADMIN", "Date/Time (Daily)", "2026-12-03 20:00:00", "2026-12-03 20:00:01", "2026-12-03 20:00:49", "0m 48s", "Finished", "BTC-06", ""),
                new BackgroundJobItem("14231001", "Z_SD_BILLING_DUE_LIST", "SD_BATCH", "Date/Time", "2026-12-03 23:30:00", "2026-12-03 23:30:00", "—", "0m 00s", "Released", "BTC-08", ""),
                new BackgroundJobItem("14235008", "SAP_REORG_SPOOL_NIGHTLY", "DDIC", "Date/Time", "2026-12-04 01:00:00", "2026-12-04 01:00:00", "—", "0m 00s", "Scheduled", "BTC-07", "")
        ));

        switch (scenarioId) {
            case "high_wp_load" -> {
                BackgroundJobItem j2 = jobs.get(2);
                jobs.set(2, new BackgroundJobItem(j2.id(), j2.name(), j2.user(), j2.startCondition(), j2.scheduledStart(), j2.startTime(), "—", "12m 40s", "Active", j2.wp(), ""));
                BackgroundJobItem j4 = jobs.get(4);
                jobs.set(4, new BackgroundJobItem("14194509", "Z_MM_MRP_LIVE_RUN", "MRP_BATCH", j4.startCondition(), j4.scheduledStart(), j4.startTime(), "2026-12-03 22:14:12", "14m 12s", "Cancelled", j4.wp(),
                        "TSV_TNEW_PAGE_ALLOC_FAILED: Extended and heap memory exhausted in RMMRP000."));
            }
            case "db_performance" -> {
                BackgroundJobItem j0 = jobs.get(0);
                jobs.set(0, new BackgroundJobItem(j0.id(), j0.name(), j0.user(), j0.startCondition(), j0.scheduledStart(), j0.startTime(), "2026-12-03 22:11:05", "26m 05s", "Cancelled", j0.wp(),
                        "SQL error 129: HANA statement memory limit exceeded / lock wait timeout on BKPF."));
            }
            case "app_server_issue" -> {
                BackgroundJobItem j0 = jobs.get(0);
                jobs.set(0, new BackgroundJobItem(j0.id(), j0.name(), j0.user(), j0.startCondition(), j0.scheduledStart(), j0.startTime(), "2026-12-03 22:09:40", "24m 40s", "Cancelled", j0.wp(),
                        "ABAP dispatcher shutdown/stall on s4h-app01_S4H_00 during step 1."));
                BackgroundJobItem j2 = jobs.get(2);
                jobs.set(2, new BackgroundJobItem(j2.id(), j2.name(), j2.user(), j2.startCondition(), j2.scheduledStart(), j2.startTime(), "2026-12-03 22:10:02", "5m 10s", "Cancelled", j2.wp(),
                        "Process aborted on application server s4h-app01."));
            }
            case "rfc_failure" -> {
                BackgroundJobItem j2 = jobs.get(2);
                jobs.set(2, new BackgroundJobItem(j2.id(), j2.name(), j2.user(), j2.startCondition(), j2.scheduledStart(), j2.startTime(), "2026-12-03 20:34:41", "4m 41s", "Cancelled", j2.wp(),
                        "RFC_COMMUNICATION_FAILURE: Connection to destination S4H_TO_BW_PROD timed out after 240s."));
            }
            default -> {
                // healthy baseline
            }
        }
        return List.copyOf(jobs);
    }

    public static List<RfcConnectionItem> buildScenarioRfcs(String scenarioId) {
        List<RfcConnectionItem> rfcs = new ArrayList<>(List.of(
                new RfcConnectionItem("S4H_TO_BW_PROD", "3 (ABAP)", "bw-app01.sim.local (SysNr 01)", "bw-app01.sim.local", "01", "100", "Connected", "24 ms", "2 mins ago", "RFC Ping OK (24 ms)", "SAP BW Prod ABAP RFC"),
                new RfcConnectionItem("SAPOSS", "3 (ABAP)", "oss001.wdf.sap.corp (Simulated)", "oss001.wdf.sap.corp", "00", "001", "Connected", "42 ms", "5 mins ago", "SAProuter handshake OK (42 ms)", "SAP Support Backbone simulated route"),
                new RfcConnectionItem("VERTEX_TAX_EXT", "T (TCP/IP)", "tax-engine.sim.local:8443", "tax-engine.sim.local", "N/A", "N/A", "Connected", "38 ms", "1 min ago", "Registered server VERTEX_RFC responded (38 ms)", "External tax calculation TCP/IP destination"),
                new RfcConnectionItem("TMSADM@S4H.DOMAIN_S4H", "3 (ABAP)", "s4h-ascs.sim.local (SysNr 00)", "s4h-ascs.sim.local", "00", "000", "Connected", "4 ms", "Just now", "TMS internal RFC OK (4 ms)", "Transport Management System internal RFC"),
                new RfcConnectionItem("SAP_CPI_IFLOW_HTTPS", "G (HTTP)", "cpi-tenant.cfapps.sim.local:443", "cpi-tenant.cfapps.sim.local", "443", "N/A", "Connected", "68 ms", "4 mins ago", "HTTP 200 OK (TLS 1.3)", "SAP Integration Suite HTTPS destination"),
                new RfcConnectionItem("ADS_PDF_RENDER", "G (HTTP)", "ads-java.sim.local:50000", "ads-java.sim.local", "50000", "N/A", "Connected", "29 ms", "8 mins ago", "HTTP 200 OK (Adobe Forms)", "Adobe Document Services operational")
        ));

        switch (scenarioId) {
            case "high_wp_load" -> {
                RfcConnectionItem r2 = rfcs.get(2);
                rfcs.set(2, new RfcConnectionItem(r2.name(), r2.type(), r2.destination(), r2.targetHost(), r2.sysNr(), r2.client(), "Latency Warning", "485 ms", r2.lastChecked(), "Slow response (485 ms)", r2.details()));
            }
            case "db_performance" -> {
                RfcConnectionItem r0 = rfcs.get(0);
                rfcs.set(0, new RfcConnectionItem(r0.name(), r0.type(), r0.destination(), r0.targetHost(), r0.sysNr(), r0.client(), "Latency Warning", "390 ms", r0.lastChecked(), "BW extraction delayed (390 ms)", r0.details()));
            }
            case "app_server_issue" -> {
                RfcConnectionItem r3 = rfcs.get(3);
                rfcs.set(3, new RfcConnectionItem(r3.name(), r3.type(), r3.destination(), r3.targetHost(), r3.sysNr(), r3.client(), "Latency Warning", "610 ms", r3.lastChecked(), "High dispatcher response on s4h-app01 (610 ms)", r3.details()));
            }
            case "rfc_failure" -> {
                RfcConnectionItem r0 = rfcs.get(0);
                rfcs.set(0, new RfcConnectionItem(r0.name(), r0.type(), r0.destination(), r0.targetHost(), r0.sysNr(), r0.client(), "Failed", "Timeout", "1 min ago", "NIECONN_REFUSED / Timeout on sapgw01", "Target gateway bw-app01.sim.local:3301 unreachable"));
                RfcConnectionItem r2 = rfcs.get(2);
                rfcs.set(2, new RfcConnectionItem(r2.name(), r2.type(), r2.destination(), r2.targetHost(), r2.sysNr(), r2.client(), "Failed", "Timeout", "2 mins ago", "TCP/IP socket timeout (5000ms)", "Registered server VERTEX_RFC not responding"));
            }
            default -> {
                // healthy baseline
            }
        }
        return rfcs;
    }

    private static WorkProcessItem withStateAndAction(
            WorkProcessItem base,
            String status,
            String reason,
            String runtime,
            String cpu,
            String action
    ) {
        return new WorkProcessItem(
                base.wpNo(),
                base.type(),
                base.pid(),
                status,
                reason,
                runtime,
                cpu,
                base.startTime(),
                base.client(),
                base.user(),
                base.program(),
                action
        );
    }

    private static Map<String, ScenarioDefinition> createScenarios() {
        Map<String, ScenarioDefinition> map = new LinkedHashMap<>();
        map.put("healthy", new ScenarioDefinition(
                "healthy",
                "Healthy System",
                "Balanced dialog load, healthy HANA memory footprint, all RFC destinations and batch jobs healthy.",
                "ACTIVE",
                "ACTIVE",
                "Running",
                "Running",
                "18d 14h 22m",
                245,
                78.4,
                128.0,
                "ONLINE (61.3% Mem)",
                List.of()
        ));
        map.put("high_wp_load", new ScenarioDefinition(
                "high_wp_load",
                "High Work Process Load",
                "Heavy FI/CO user concurrency; DIA work processes saturated with WP 3 in PRIV heap allocation.",
                "DEGRADED",
                "DEGRADED",
                "Running",
                "Degraded",
                "18d 14h 22m",
                1620,
                102.4,
                128.0,
                "ONLINE (80.0% Mem)",
                List.of(new ScenarioAlertTemplate(
                        "SAP_WP_LOAD",
                        "Critical",
                        "TSV_TNEW_PAGE_ALLOC_FAILED — Work Process Saturation",
                        "DIA work process WP 3 entered PRIV mode during ZFI_GL_EXTRACT_ALL; dispatcher dialog queue elevated.",
                        "TSV_TNEW_PAGE_ALLOC_FAILED"
                ))
        ));
        map.put("db_performance", new ScenarioDefinition(
                "db_performance",
                "Database Performance Issue",
                "HANA statement memory contention and exclusive table lock on BKPF delaying UPD and DIA processes.",
                "WARNING",
                "WARNING",
                "Running",
                "Warning",
                "18d 14h 22m",
                2380,
                116.2,
                128.0,
                "LOCK WAIT (90.8% Mem)",
                List.of(new ScenarioAlertTemplate(
                        "SAP_DB_PERF",
                        "Critical",
                        "HANA SQL Error 129 & BKPF Lock Contention",
                        "SAP HANA memory allocation reached 90.8% (116.2/128 GB) with prolonged lock wait on BKPF.",
                        "SQL_ERROR_129_HANA_ALLOC"
                ))
        ));
        map.put("app_server_issue", new ScenarioDefinition(
                "app_server_issue",
                "Application Server Issue",
                "Primary Application Server PAS D00 (s4h-app01) experiencing dispatcher stalls and cancelled batch jobs.",
                "CRITICAL",
                "DEGRADED",
                "Running",
                "Degraded",
                "0d 00h 19m",
                2890,
                84.0,
                128.0,
                "ONLINE (65.6% Mem)",
                List.of(new ScenarioAlertTemplate(
                        "SAP_APP_SERVER",
                        "Critical",
                        "PAS D00 Application Server Instability (s4h-app01)",
                        "Dispatcher queue stalls detected on s4h-app01_S4H_00; work processes placed On Hold and 2 jobs cancelled.",
                        "TSV_TNEW_PAGE_ALLOC_FAILED"
                ))
        ));
        map.put("rfc_failure", new ScenarioDefinition(
                "rfc_failure",
                "RFC Connection Failure",
                "External tax and SAP BW RFC destinations experiencing gateway socket timeouts (CPIC 020).",
                "WARNING",
                "WARNING",
                "Running",
                "Running",
                "18d 14h 22m",
                590,
                82.0,
                128.0,
                "ONLINE (64.1% Mem)",
                List.of(new ScenarioAlertTemplate(
                        "SAP_RFC_CONN",
                        "Warning",
                        "RFC Timeout: S4H_TO_BW_PROD & VERTEX_TAX_EXT",
                        "Gateway connection attempts timed out (CPIC return code 020 / NIECONN_REFUSED on sapgw01).",
                        "RFC_COMMUNICATION_FAILURE"
                ))
        ));
        return Map.copyOf(map);
    }

    public record ScenarioDefinition(
            String scenarioId,
            String name,
            String description,
            String systemStatus,
            String instanceStatus,
            String ascsStatus,
            String pasStatus,
            String systemUptime,
            int dialogResponseMs,
            double hanaMemUsedGB,
            double hanaMemTotalGB,
            String dbStatus,
            List<ScenarioAlertTemplate> alerts
    ) {
    }

    public record ScenarioAlertTemplate(
            String category,
            String severity,
            String title,
            String message,
            String errorCode
    ) {
    }
}
