// Simulated SAP preview datasets (strictly SIMULATED DATA / AI ADVISORY — never Windows host telemetry).

export const SIMULATION_SCENARIOS = {
  healthy: {
    id: "healthy",
    name: "Healthy System",
    description:
      "Balanced dialog load, healthy HANA memory footprint, all RFC destinations and batch jobs healthy.",
    system_status: "ACTIVE",
    instanceStatus: "ACTIVE",
    activeWPs: "9 / 14",
    failedJobs: 0,
    rfcStatus: "6 / 6 OK",
    dbStatus: "ONLINE (61.3% Mem)",
    dialogResponseMs: 245,
    hanaMemUsedGB: 78.4,
    hanaMemTotalGB: 128.0,
    system_uptime: "18d 14h 22m",
  },
  high_wp_load: {
    id: "high_wp_load",
    name: "High Work Process Load",
    description:
      "Heavy FI/CO user concurrency; DIA work processes saturated with WP 3 in PRIV heap allocation.",
    system_status: "DEGRADED",
    instanceStatus: "DEGRADED",
    activeWPs: "13 / 14",
    failedJobs: 1,
    rfcStatus: "5 / 6 OK",
    dbStatus: "ONLINE (80.0% Mem)",
    dialogResponseMs: 1620,
    hanaMemUsedGB: 102.4,
    hanaMemTotalGB: 128.0,
    system_uptime: "18d 14h 22m",
  },
  db_performance: {
    id: "db_performance",
    name: "Database Performance Issue",
    description:
      "HANA statement memory contention and exclusive table lock on BKPF delaying UPD and DIA processes.",
    system_status: "WARNING",
    instanceStatus: "WARNING",
    activeWPs: "9 / 14",
    failedJobs: 1,
    rfcStatus: "5 / 6 OK",
    dbStatus: "LOCK WAIT (90.8% Mem)",
    dialogResponseMs: 2380,
    hanaMemUsedGB: 116.2,
    hanaMemTotalGB: 128.0,
    system_uptime: "18d 14h 22m",
  },
  app_server_issue: {
    id: "app_server_issue",
    name: "Application Server Issue",
    description:
      "Primary Application Server PAS D00 (s4h-app01) experiencing dispatcher stalls and cancelled batch jobs.",
    system_status: "CRITICAL",
    instanceStatus: "DEGRADED",
    activeWPs: "10 / 14",
    failedJobs: 2,
    rfcStatus: "5 / 6 OK",
    dbStatus: "ONLINE (65.6% Mem)",
    dialogResponseMs: 2890,
    hanaMemUsedGB: 84.0,
    hanaMemTotalGB: 128.0,
    system_uptime: "0d 00h 19m",
  },
  rfc_failure: {
    id: "rfc_failure",
    name: "RFC Connection Failure",
    description:
      "External tax and SAP BW RFC destinations experiencing gateway socket timeouts (CPIC 020).",
    system_status: "WARNING",
    instanceStatus: "WARNING",
    activeWPs: "10 / 14",
    failedJobs: 1,
    rfcStatus: "4 / 6 OK",
    dbStatus: "ONLINE (64.1% Mem)",
    dialogResponseMs: 590,
    hanaMemUsedGB: 82.0,
    hanaMemTotalGB: 128.0,
    system_uptime: "18d 14h 22m",
  },
};

export const SOFTWARE_COMPONENTS = [
  {
    component: "SAP_BASIS",
    release: "758",
    spLevel: "0001",
    supportPackage: "SAPK-75801INSAPBASIS",
    description: "SAP Basis Component",
  },
  {
    component: "SAP_ABA",
    release: "75I",
    spLevel: "0001",
    supportPackage: "SAPK-75I01INSAPABA",
    description: "Cross-Application Component",
  },
  {
    component: "S4CORE",
    release: "108",
    spLevel: "0001",
    supportPackage: "SAPK-10801INS4CORE",
    description: "S/4HANA Core Enterprise",
  },
  {
    component: "SAP_GWFND",
    release: "758",
    spLevel: "0001",
    supportPackage: "SAPK-75801INSAPGWFND",
    description: "SAP Gateway Foundation (Fiori OData)",
  },
];

export const WORK_PROCESSES_DATA = [
  { wpNo: 0, type: "DIA", pid: 10412, status: "Running", reason: "", runtime: "14s", cpu: "2.1%", client: "100", user: "FI_ANALYST01", program: "SAPLF040", action: "Sequential Read BKPF" },
  { wpNo: 1, type: "DIA", pid: 10416, status: "Running", reason: "", runtime: "3s", cpu: "0.8%", client: "100", user: "MM_BUYER04", program: "RM06EM00", action: "Direct Read EKKO" },
  { wpNo: 2, type: "DIA", pid: 10420, status: "Waiting", reason: "", runtime: "0s", cpu: "0.0%", client: "", user: "", program: "", action: "" },
  { wpNo: 3, type: "DIA", pid: 10424, status: "Priv", reason: "PRIV", runtime: "184s", cpu: "14.6%", client: "100", user: "Z_REP_USER", program: "ZFI_GL_EXTRACT_ALL", action: "Heap Memory Allocated" },
  { wpNo: 4, type: "DIA", pid: 10428, status: "Waiting", reason: "", runtime: "0s", cpu: "0.0%", client: "", user: "", program: "", action: "" },
  { wpNo: 5, type: "DIA", pid: 10432, status: "Running", reason: "", runtime: "1s", cpu: "0.4%", client: "000", user: "DDIC", program: "SAPMSSY1", action: "RFC Call Processing" },
  { wpNo: 6, type: "BTC", pid: 10440, status: "Running", reason: "", runtime: "412s", cpu: "8.3%", client: "100", user: "BATCH_SCHED", program: "Z_FI_DAILY_SETTLEMENT", action: "Update ACDOCA" },
  { wpNo: 7, type: "BTC", pid: 10444, status: "Running", reason: "", runtime: "67s", cpu: "3.2%", client: "100", user: "BATCH_SCHED", program: "RSBTCDEL2", action: "Delete TBTCO" },
  { wpNo: 8, type: "BTC", pid: 10448, status: "Waiting", reason: "", runtime: "0s", cpu: "0.0%", client: "", user: "", program: "", action: "" },
  { wpNo: 9, type: "UPD", pid: 10452, status: "Running", reason: "", runtime: "2s", cpu: "1.1%", client: "100", user: "SD_CLERK02", program: "SAPMV45A", action: "Commit V1 Update" },
  { wpNo: 10, type: "UPD", pid: 10456, status: "Waiting", reason: "", runtime: "0s", cpu: "0.0%", client: "", user: "", program: "", action: "" },
  { wpNo: 11, type: "SPO", pid: 10460, status: "Running", reason: "", runtime: "5s", cpu: "0.5%", client: "100", user: "LOGISTICS_01", program: "RSPO0041", action: "Format PDF Spool #8821" },
];

export const BACKGROUND_JOBS_DATA = [
  { id: "14220100", name: "Z_FI_DAILY_SETTLEMENT", startTime: "2026-12-03 21:45:00", endTime: "—", duration: "25m 14s", status: "Running", user: "BATCH_SCHED", wp: "BTC-06", errorSnippet: "" },
  { id: "14215802", name: "SAP_COLLECTOR_FOR_PERFMONITOR", startTime: "2026-12-03 21:00:02", endTime: "2026-12-03 21:02:18", duration: "2m 16s", status: "Successful", user: "DDIC", wp: "BTC-07", errorSnippet: "" },
  { id: "14213011", name: "Z_BW_DELTA_EXTRACTION_FI", startTime: "2026-12-03 20:30:00", endTime: "2026-12-03 20:34:41", duration: "4m 41s", status: "Failed", user: "ALEREMOTE", wp: "BTC-08", errorSnippet: "RFC_COMMUNICATION_FAILURE: Connection to destination S4H_TO_BW_PROD timed out after 240s." },
  { id: "14201500", name: "SAP_REORG_ABAPDUMPS", startTime: "2026-12-03 20:00:01", endTime: "2026-12-03 20:00:49", duration: "0m 48s", status: "Successful", user: "BASIS_ADMIN", wp: "BTC-06", errorSnippet: "" },
  { id: "14194509", name: "Z_MM_MRP_LIVE_RUN", startTime: "2026-12-03 19:15:00", endTime: "2026-12-03 19:29:12", duration: "14m 12s", status: "Failed", user: "MRP_BATCH", wp: "BTC-07", errorSnippet: "TSV_TNEW_PAGE_ALLOC_FAILED: No more memory available to add rows to an internal table in program RMMRP000." },
  { id: "14180005", name: "SAP_REORG_JOBS", startTime: "2026-12-03 18:00:00", endTime: "2026-12-03 18:01:05", duration: "1m 05s", status: "Successful", user: "DDIC", wp: "BTC-08", errorSnippet: "" },
];

export const RFC_CONNECTIONS_DATA = [
  { name: "S4H_TO_BW_PROD", type: "3 (ABAP)", destination: "bw-app01.sim.local (SysNr 01)", status: "Failed", latency: "Timeout", lastChecked: "2 mins ago", details: "NIECONN_REFUSED / Timeout on sapgw01" },
  { name: "SAPOSS", type: "3 (ABAP)", destination: "oss001.wdf.sap.corp (Simulated)", status: "Connected", latency: "42 ms", lastChecked: "5 mins ago", details: "SAProuter string verified" },
  { name: "VERTEX_TAX_EXT", type: "T (TCP/IP)", destination: "tax-engine.sim.local:8443", status: "Latency Warning", latency: "485 ms", lastChecked: "1 min ago", details: "Registered server program VERTEX_RFC active" },
  { name: "TMSADM@S4H.DOMAIN_S4H", type: "3 (ABAP)", destination: "s4h-ascs.sim.local (SysNr 00)", status: "Connected", latency: "4 ms", lastChecked: "Just now", details: "Transport Management System internal RFC" },
  { name: "SAP_CPI_IFLOW_HTTPS", type: "G (HTTP)", destination: "cpi-tenant.cfapps.sim.local:443", status: "Connected", latency: "68 ms", lastChecked: "4 mins ago", details: "TLS 1.3 handshake OK (HTTP 200)" },
  { name: "ADS_PDF_RENDER", type: "G (HTTP)", destination: "ads-java.sim.local:50000", status: "Connected", latency: "29 ms", lastChecked: "8 mins ago", details: "Adobe Document Services operational" },
];

export const SIMULATED_ALERTS = [
  {
    id: "SIM-ALT-1",
    sourceType: "simulated",
    severity: "Critical",
    title: "TSV_TNEW_PAGE_ALLOC_FAILED",
    message: "Work process W3 entered PRIV mode during ZFI_GL_EXTRACT_ALL execution.",
    timestamp: "2026-12-03 22:01:19",
    errorCode: "TSV_TNEW_PAGE_ALLOC_FAILED",
  },
  {
    id: "SIM-ALT-2",
    sourceType: "simulated",
    severity: "Warning",
    title: "RFC Timeout: S4H_TO_BW_PROD",
    message: "Gateway connection attempt timed out after 5000ms (CPIC 020).",
    timestamp: "2026-12-03 20:34:41",
    errorCode: "RFC_COMMUNICATION_FAILURE",
  },
];

export const LOG_PRESETS = {
  dev_w0: {
    id: "dev_w0",
    filename: "dev_w0.log",
    label: "dev_w0 (Work Process Trace)",
    subtitle: "Contains TSV_TNEW dump & HANA SQL 129",
    entries: [
      { id: "L-101", time: "2026-12-03 21:58:12", component: "DYNPRO", severity: "INFO", message: "ThInit: work process W0 (PID 10412) initialized in dialog mode." },
      { id: "L-102", time: "2026-12-03 21:59:04", component: "ABAP/MEM", severity: "WARNING", message: "Roll/EM quota reaching 82% for user Z_REP_USER in report ZFI_GL_EXTRACT_ALL." },
      { id: "L-103", time: "2026-12-03 22:01:19", component: "ABAP/MEM", severity: "CRITICAL", message: "TSV_TNEW_PAGE_ALLOC_FAILED: Extended memory exhausted (EM=4096MB). Work process switching to PRIV mode." },
      { id: "L-104", time: "2026-12-03 22:02:45", component: "DB/HANA", severity: "ERROR", message: "SQL error 129: transaction rolled back by an internal error: Allocation failed $REASON$ in ACDOCA query." },
      { id: "L-105", time: "2026-12-03 22:04:10", component: "GATEWAY", severity: "WARNING", message: "NiBufIConnect: connection pending after 5000ms to host bw-app01.sim.local service sapgw01." },
      { id: "L-106", time: "2026-12-03 22:05:33", component: "TASKH", severity: "INFO", message: "ThCheckEmPriv: PRIV mode released for WP 3 after user session termination." },
    ],
  },
  sm21_sys: {
    id: "sm21_sys",
    filename: "SM21_System_Log_Export.log",
    label: "SM21_System_Log_Export.log",
    subtitle: "Contains CPIC 020 RFC timeout & BKPF lock",
    entries: [
      { id: "S-201", time: "2026-12-03 20:34:41", component: "R49", severity: "ERROR", message: "Communication error, CPIC return code 020, SAP return code 223 (Destination S4H_TO_BW_PROD)." },
      { id: "S-202", time: "2026-12-03 20:34:42", component: "Q02", severity: "CRITICAL", message: "Stop Workprocess 8, PID 10448, Reason: RFC communication timeout during batch job Z_BW_DELTA_EXTRACTION_FI." },
      { id: "S-203", time: "2026-12-03 20:40:00", component: "BY4", severity: "WARNING", message: "Database lock wait time exceeded 30s on table BKPF (Client 100)." },
      { id: "S-204", time: "2026-12-03 21:00:02", component: "A08", severity: "INFO", message: "Background job SAP_COLLECTOR_FOR_PERFMONITOR started on server s4h-app01_S4H_00." },
    ],
  },
};

export const AI_KNOWLEDGE_BASE = [
  {
    key: "TSV_TNEW_PAGE_ALLOC_FAILED",
    title: "TSV_TNEW_PAGE_ALLOC_FAILED — Extended & Heap Memory Exhaustion",
    summary:
      "An ABAP program attempted to expand an internal table beyond the available Extended Memory (EM) and Heap Memory limits allocated to a single work process, forcing the process into PRIV mode or terminating with a short dump.",
    rootCauses: [
      { cause: "Unbounded SELECT statement without WHERE clause restrictions on large tables (e.g., ACDOCA, BKPF, MSEG).", confidence: "94%" },
      { cause: "Profile parameter ztta/roll_extension or abap/heap_area_dia sized too small for analytical custom Z-reports.", confidence: "81%" },
      { cause: "Concurrent execution of memory-intensive background jobs and foreground extracts.", confidence: "67%" },
    ],
    steps: [
      'Inspect the full ST22 dump header and "Active Calls/Events" to identify the exact ABAP program and internal table name.',
      "Check SM50 / SM66 to see if other work processes are stuck in PRIV mode consuming host RAM.",
      "Review current memory buffers and heap utilization in ST02 (Tune Summary) and ST03N.",
      "Engage the ABAP developer to optimize the query (use PACKAGE SIZE, selective indexes, or CDS views).",
      "If system-wide RAM permits, evaluate increasing em/initial_size_MB and abap/heap_area_total via RZ10.",
    ],
    tcodes: [
      { code: "ST22", desc: "ABAP Dump Analysis" },
      { code: "ST02", desc: "Setups/Tune Buffers" },
      { code: "SM50", desc: "Work Process Overview", route: "/work-processes" },
      { code: "RZ10", desc: "Edit Profile Parameters" },
    ],
    checklist: [
      "Confirm no DIA work processes remain stuck in PRIV mode in SM50.",
      "Verify host free physical RAM before proposing RZ10 parameter increases.",
      "Capture ST22 program name & user ID for ABAP remediation ticket.",
    ],
  },
  {
    key: "RFC_COMMUNICATION_FAILURE",
    title: "RFC_COMMUNICATION_FAILURE / CPIC Return Code 020 (Gateway Timeout)",
    summary:
      "The SAP Gateway (sapgwXX) could not establish or maintain a TCP/IP socket connection with the target RFC destination within the configured timeout threshold.",
    rootCauses: [
      { cause: "Target system gateway service down, overloaded, or max connections (gw/max_conn) reached.", confidence: "91%" },
      { cause: "Network firewall or host socket drop between application server and target port 3301.", confidence: "78%" },
      { cause: "Incorrect gateway host/service entry in SM59 destination configuration.", confidence: "62%" },
    ],
    steps: [
      'Open SM59, locate the failing destination, and run "Connection Test" followed by "Authorization Test".',
      "Inspect SAP Gateway monitor (SMGW) -> Goto -> Logged on Clients and check active connection count.",
      "Examine dev_rd (Gateway trace) and dev_rfc* trace files in AL11 / ST11 for NIPING or socket error codes.",
      "Verify network reachability and port availability from the OS level using niping -c -H <target_host> -S sapgw01.",
    ],
    tcodes: [
      { code: "SM59", desc: "RFC Destinations", route: "/rfc-connections" },
      { code: "SMGW", desc: "Gateway Monitor" },
      { code: "ST11", desc: "Error Log Files" },
      { code: "SM21", desc: "Online System Log" },
    ],
    checklist: [
      "Confirm target SAP instance and Gateway service are running.",
      "Verify SM59 connection test returns < 100 ms latency after remediation.",
      "Re-run failed SM37 background job if business-critical.",
    ],
  },
  {
    key: "SQL_ERROR_129_HANA_ALLOC",
    title: "HANA SQL Error 129 — Statement Memory Limit / Allocation Failed",
    summary:
      "SAP HANA aborted a database query because the statement exceeded its per-statement memory limit or global allocation limit.",
    rootCauses: [
      { cause: "Expensive SQL execution plan performing large intermediate column store joins on ACDOCA.", confidence: "92%" },
      { cause: "Outdated table statistics causing suboptimal HANA optimizer plan selection.", confidence: "74%" },
    ],
    steps: [
      "Open DBACOCKPIT or ST04 -> SQL Plan Cache to capture the expensive SQL statement hash.",
      "Run SQL Plan Visualizer (PlanViz) in HANA Studio / Cockpit to pinpoint memory-heavy operators.",
      "Check statement_memory_limit parameter in HANA global.ini configuration.",
    ],
    tcodes: [
      { code: "DBACOCKPIT", desc: "DB Performance Monitor" },
      { code: "ST04", desc: "DB Performance Analysis" },
      { code: "DB02", desc: "Tables and Indexes Monitor" },
    ],
    checklist: [
      "Identify SQL statement hash and calling ABAP report.",
      "Confirm HANA host memory headroom before altering statement_memory_limit.",
      "Validate table statistics freshness in DBACOCKPIT.",
    ],
  },
];

export const AUTOMATION_SCRIPTS_PREVIEW = [
  {
    id: "SCR-01",
    name: "Windows System Health & Service Check",
    target: "Local Windows Host (Allowlisted)",
    sourceType: "local",
    lastRun: "Not run yet",
    status: "Ready",
    description:
      "Runs a live OSHI system check for CPU, RAM, disk capacity, uptime, and Windows service status.",
    output: "Awaiting execution via Spring Boot backend (/api/automation/execute).",
  },
  {
    id: "SCR-02",
    name: "CPU & Memory Utilization Diagnostic",
    target: "Local Windows Host (Allowlisted)",
    sourceType: "local",
    lastRun: "Not run yet",
    status: "Ready",
    description:
      "Samples live Windows CPU & RAM usage against configured warning thresholds and lists top consumers.",
    output: "Awaiting execution via Spring Boot backend (/api/automation/execute).",
  },
  {
    id: "SCR-03",
    name: "Disk Space & Volume Capacity Check",
    target: "Local Windows Volumes (Allowlisted)",
    sourceType: "local",
    lastRun: "Not run yet",
    status: "Ready",
    description:
      "Inspects all mounted Windows partitions (C:\\, D:\\) and flags low free-space conditions.",
    output: "Awaiting execution via Spring Boot backend (/api/automation/execute).",
  },
  {
    id: "SCR-04",
    name: "Parse Sample SAP Traces for Dump & SQL Errors",
    target: "Bundled sample_logs/ (Allowlisted)",
    sourceType: "simulated",
    lastRun: "Not run yet",
    status: "Ready",
    description:
      "Scans simulated SAP trace files in sample_logs/ for TSV_TNEW, SQL error 129, and CPIC timeouts.",
    output: "Awaiting execution via Spring Boot backend (/api/automation/execute).",
  },
];

export const REPORTS_PREVIEW = [
  {
    id: "RPT-2026-1203-A",
    title: "Windows Local Host Utilization & Service Stability",
    category: "Infrastructure Health",
    source: "local",
    date: "2026-12-03 21:00",
    status: "Ready",
  },
  {
    id: "RPT-2026-1203-B",
    title: "SAP S4H Simulated EarlyWatch & Work Process Summary",
    category: "SAP Simulation",
    source: "simulated",
    date: "2026-12-03 20:00",
    status: "Ready",
  },
  {
    id: "RPT-2026-1203-C",
    title: "Critical Dump & dev_w0 Trace Root Cause Digest",
    category: "Log Analysis",
    source: "simulated",
    date: "2026-12-03 18:30",
    status: "Ready",
  },
  {
    id: "RPT-2026-1202-D",
    title: "RFC Latency & Background Job SLA Compliance",
    category: "SAP Simulation",
    source: "simulated",
    date: "2026-12-02 23:55",
    status: "Ready",
  },
];
