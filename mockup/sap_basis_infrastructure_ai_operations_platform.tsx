import React, { useState, useMemo } from 'react';
import {
  LayoutDashboard,
  Server,
  Cpu,
  HardDrive,
  Activity,
  Layers,
  Clock,
  Network,
  FileText,
  Sparkles,
  Terminal,
  BarChart3,
  Settings,
  Bell,
  User,
  CheckCircle2,
  AlertTriangle,
  XCircle,
  Info,
  Search,
  Play,
  Download,
  Upload,
  RefreshCw,
  ChevronRight,
  ChevronDown,
  Database,
  ShieldAlert,
  Sliders,
  Eye,
  ArrowUpRight,
  BookOpen,
  X,
  Menu,
  Code2,
  FolderOpen,
  Wrench,
  Check
} from 'lucide-react';

// ============================================================================
// MOCK DATA & ARCHITECTURAL CONSTANTS (UI/UX WIREFRAME PROTOTYPE)
// ============================================================================

const NAV_ITEMS = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard, source: 'hybrid', group: 'OPERATIONS' },
  { id: 'infrastructure', label: 'Infrastructure Monitoring', icon: Server, source: 'local', group: 'OPERATIONS' },
  { id: 'simulator', label: 'SAP Environment Simulator', icon: Cpu, source: 'simulated', group: 'SAP LANDSCAPE (SIM)' },
  { id: 'work-processes', label: 'Work Process Monitor', icon: Activity, source: 'simulated', group: 'SAP LANDSCAPE (SIM)', tcode: 'SM50' },
  { id: 'background-jobs', label: 'Background Jobs', icon: Clock, source: 'simulated', group: 'SAP LANDSCAPE (SIM)', tcode: 'SM37' },
  { id: 'rfc-connections', label: 'RFC Connections', icon: Network, source: 'simulated', group: 'SAP LANDSCAPE (SIM)', tcode: 'SM59' },
  { id: 'log-analyzer', label: 'SAP Log Analyzer', icon: FileText, source: 'simulated', group: 'DIAGNOSTICS & AI' },
  { id: 'ai-troubleshooting', label: 'AI Troubleshooting', icon: Sparkles, source: 'simulated', group: 'DIAGNOSTICS & AI' },
  { id: 'automation', label: 'Automation Center', icon: Terminal, source: 'hybrid', group: 'ADMINISTRATION' },
  { id: 'reports', label: 'Reports', icon: BarChart3, source: 'hybrid', group: 'ADMINISTRATION' },
  { id: 'settings', label: 'Settings', icon: Settings, source: 'system', group: 'ADMINISTRATION' },
];

const SIMULATION_SCENARIOS = {
  normal: {
    id: 'normal',
    name: 'Normal Operations',
    description: 'Balanced dialog load, healthy HANA memory footprint, 1 minor RFC warning.',
    instanceStatus: 'ACTIVE',
    activeWPs: '18 / 24',
    failedJobs: 2,
    rfcStatus: '11 / 12 OK',
    dbStatus: 'ONLINE (64.2% Mem)',
    dialogResponseMs: 310,
    hanaMemUsedGB: 82.4,
    hanaMemTotalGB: 128.0,
    badgeColor: 'emerald'
  },
  high_dialog: {
    id: 'high_dialog',
    name: 'High Dialog Load (Month-End)',
    description: 'Heavy FI/CO user concurrency; DIA work processes saturated and queue growing.',
    instanceStatus: 'DEGRADED',
    activeWPs: '23 / 24',
    failedJobs: 4,
    rfcStatus: '11 / 12 OK',
    dbStatus: 'ONLINE (79.5% Mem)',
    dialogResponseMs: 1480,
    hanaMemUsedGB: 101.8,
    hanaMemTotalGB: 128.0,
    badgeColor: 'amber'
  },
  db_lock: {
    id: 'db_lock',
    name: 'DB Lock Contention & Update Halt',
    description: 'Exclusive table lock on BKPF blocking UPD work processes and batch settlements.',
    instanceStatus: 'WARNING',
    activeWPs: '21 / 24',
    failedJobs: 7,
    rfcStatus: '10 / 12 OK',
    dbStatus: 'LOCK WAIT (88.1% Mem)',
    dialogResponseMs: 2150,
    hanaMemUsedGB: 112.8,
    hanaMemTotalGB: 128.0,
    badgeColor: 'rose'
  },
  rfc_timeout: {
    id: 'rfc_timeout',
    name: 'RFC Gateway Timeout Incident',
    description: 'External tax & BW RFC destinations experiencing TCP/IP socket timeouts.',
    instanceStatus: 'WARNING',
    activeWPs: '16 / 24',
    failedJobs: 5,
    rfcStatus: '8 / 12 OK',
    dbStatus: 'ONLINE (66.0% Mem)',
    dialogResponseMs: 640,
    hanaMemUsedGB: 84.5,
    hanaMemTotalGB: 128.0,
    badgeColor: 'amber'
  }
};

const WINDOWS_SERVICES = [
  { name: 'SAPHostControl', displayName: 'SAP Host Agent (Local)', status: 'Running', startup: 'Automatic', pid: 4120, cpu: '0.4%', mem: '68 MB' },
  { name: 'EventLog', displayName: 'Windows Event Log', status: 'Running', startup: 'Automatic', pid: 1488, cpu: '0.1%', mem: '24 MB' },
  { name: 'wmiApSrv', displayName: 'WMI Performance Adapter', status: 'Running', startup: 'Manual', pid: 6892, cpu: '0.6%', mem: '42 MB' },
  { name: 'com.docker.service', displayName: 'Docker Desktop Service', status: 'Running', startup: 'Automatic', pid: 3290, cpu: '1.8%', mem: '410 MB' },
  { name: 'Spooler', displayName: 'Print Spooler', status: 'Stopped', startup: 'Manual', pid: null, cpu: '0.0%', mem: '0 MB' },
  { name: 'WinRM', displayName: 'Windows Remote Management', status: 'Running', startup: 'Automatic', pid: 2944, cpu: '0.1%', mem: '19 MB' },
];

const WORK_PROCESSES_DATA = [
  { wpNo: 0, type: 'DIA', pid: 10412, status: 'Running', reason: '', runtime: '14s', cpu: '2.1%', client: '100', user: 'FI_ANALYST01', program: 'SAPLF040', action: 'Sequential Read BKPF' },
  { wpNo: 1, type: 'DIA', pid: 10416, status: 'Running', reason: '', runtime: '3s', cpu: '0.8%', client: '100', user: 'MM_BUYER04', program: 'RM06EM00', action: 'Direct Read EKKO' },
  { wpNo: 2, type: 'DIA', pid: 10420, status: 'Waiting', reason: '', runtime: '0s', cpu: '0.0%', client: '', user: '', program: '', action: '' },
  { wpNo: 3, type: 'DIA', pid: 10424, status: 'Priv', reason: 'PRIV', runtime: '184s', cpu: '14.6%', client: '100', user: 'Z_REP_USER', program: 'ZFI_GL_EXTRACT_ALL', action: 'Heap Memory Allocated' },
  { wpNo: 4, type: 'DIA', pid: 10428, status: 'Waiting', reason: '', runtime: '0s', cpu: '0.0%', client: '', user: '', program: '', action: '' },
  { wpNo: 5, type: 'DIA', pid: 10432, status: 'Running', reason: '', runtime: '1s', cpu: '0.4%', client: '000', user: 'DDIC', program: 'SAPMSSY1', action: 'RFC Call Processing' },
  { wpNo: 6, type: 'BTC', pid: 10440, status: 'Running', reason: '', runtime: '412s', cpu: '8.3%', client: '100', user: 'BATCH_SCHED', program: 'Z_FI_DAILY_SETTLEMENT', action: 'Update ACDOCA' },
  { wpNo: 7, type: 'BTC', pid: 10444, status: 'Running', reason: '', runtime: '67s', cpu: '3.2%', client: '100', user: 'BATCH_SCHED', program: 'RSBTCDEL2', action: 'Delete TBTCO' },
  { wpNo: 8, type: 'BTC', pid: 10448, status: 'Waiting', reason: '', runtime: '0s', cpu: '0.0%', client: '', user: '', program: '', action: '' },
  { wpNo: 9, type: 'UPD', pid: 10452, status: 'Running', reason: '', runtime: '2s', cpu: '1.1%', client: '100', user: 'SD_CLERK02', program: 'SAPMV45A', action: 'Commit V1 Update' },
  { wpNo: 10, type: 'UPD', pid: 10456, status: 'Waiting', reason: '', runtime: '0s', cpu: '0.0%', client: '', user: '', program: '', action: '' },
  { wpNo: 11, type: 'SPO', pid: 10460, status: 'Running', reason: '', runtime: '5s', cpu: '0.5%', client: '100', user: 'LOGISTICS_01', program: 'RSPO0041', action: 'Format PDF Spool #8821' },
];

const BACKGROUND_JOBS_DATA = [
  { id: '14220100', name: 'Z_FI_DAILY_SETTLEMENT', startTime: '2026-12-03 21:45:00', endTime: '—', duration: '25m 14s', status: 'Running', user: 'BATCH_SCHED', wp: 'BTC-06', errorSnippet: '' },
  { id: '14215802', name: 'SAP_COLLECTOR_FOR_PERFMONITOR', startTime: '2026-12-03 21:00:02', endTime: '2026-12-03 21:02:18', duration: '2m 16s', status: 'Successful', user: 'DDIC', wp: 'BTC-07', errorSnippet: '' },
  { id: '14213011', name: 'Z_BW_DELTA_EXTRACTION_FI', startTime: '2026-12-03 20:30:00', endTime: '2026-12-03 20:34:41', duration: '4m 41s', status: 'Failed', user: 'ALEREMOTE', wp: 'BTC-08', errorSnippet: 'RFC_COMMUNICATION_FAILURE: Connection to destination S4H_TO_BW_PROD timed out after 240s.' },
  { id: '14201500', name: 'SAP_REORG_ABAPDUMPS', startTime: '2026-12-03 20:00:01', endTime: '2026-12-03 20:00:49', duration: '0m 48s', status: 'Successful', user: 'BASIS_ADMIN', wp: 'BTC-06', errorSnippet: '' },
  { id: '14194509', name: 'Z_MM_MRP_LIVE_RUN', startTime: '2026-12-03 19:15:00', endTime: '2026-12-03 19:29:12', duration: '14m 12s', status: 'Failed', user: 'MRP_BATCH', wp: 'BTC-07', errorSnippet: 'TSV_TNEW_PAGE_ALLOC_FAILED: No more memory available to add rows to an internal table in program RMMRP000.' },
  { id: '14180005', name: 'SAP_REORG_JOBS', startTime: '2026-12-03 18:00:00', endTime: '2026-12-03 18:01:05', duration: '1m 05s', status: 'Successful', user: 'DDIC', wp: 'BTC-08', errorSnippet: '' },
];

const RFC_CONNECTIONS_DATA = [
  { name: 'S4H_TO_BW_PROD', type: '3 (ABAP)', destination: 'bw-app01.sim.local (SysNr 01)', status: 'Failed', latency: 'Timeout', lastChecked: '2 mins ago', details: 'NIECONN_REFUSED / Timeout on sapgw01' },
  { name: 'SAPOSS', type: '3 (ABAP)', destination: 'oss001.wdf.sap.corp (Simulated)', status: 'Connected', latency: '42 ms', lastChecked: '5 mins ago', details: 'SAProuter string verified' },
  { name: 'VERTEX_TAX_EXT', type: 'T (TCP/IP)', destination: 'tax-engine.sim.local:8443', status: 'Latency Warning', latency: '485 ms', lastChecked: '1 min ago', details: 'Registered server program VERTEX_RFC active' },
  { name: 'TMSADM@S4H.DOMAIN_S4H', type: '3 (ABAP)', destination: 's4h-ascs.sim.local (SysNr 00)', status: 'Connected', latency: '4 ms', lastChecked: 'Just now', details: 'Transport Management System internal RFC' },
  { name: 'SAP_CPI_IFLOW_HTTPS', type: 'G (HTTP)', destination: 'cpi-tenant.cfapps.sim.local:443', status: 'Connected', latency: '68 ms', lastChecked: '4 mins ago', details: 'TLS 1.3 handshake OK (HTTP 200)' },
  { name: 'ADS_PDF_RENDER', type: 'G (HTTP)', destination: 'ads-java.sim.local:50000', status: 'Connected', latency: '29 ms', lastChecked: '8 mins ago', details: 'Adobe Document Services operational' },
];

const LOG_PRESETS = {
  dev_w0: {
    filename: 'dev_w0 (Work Process 0 Trace - Simulated)',
    entries: [
      { id: 'L-101', time: '2026-12-03 21:58:12', component: 'DYNPRO', severity: 'INFO', message: 'ThInit: work process W0 (PID 10412) initialized in dialog mode.' },
      { id: 'L-102', time: '2026-12-03 21:59:04', component: 'ABAP/MEM', severity: 'WARNING', message: 'Roll/EM quota reaching 82% for user Z_REP_USER in report ZFI_GL_EXTRACT_ALL.' },
      { id: 'L-103', time: '2026-12-03 22:01:19', component: 'ABAP/MEM', severity: 'CRITICAL', message: 'TSV_TNEW_PAGE_ALLOC_FAILED: Extended memory exhausted (EM=4096MB). Work process switching to PRIV mode.' },
      { id: 'L-104', time: '2026-12-03 22:02:45', component: 'DB/HANA', severity: 'ERROR', message: 'SQL error 129: transaction rolled back by an internal error: Allocation failed $REASON$ in ACDOCA query.' },
      { id: 'L-105', time: '2026-12-03 22:04:10', component: 'GATEWAY', severity: 'WARNING', message: 'NiBufIConnect: connection pending after 5000ms to host bw-app01.sim.local service sapgw01.' },
      { id: 'L-106', time: '2026-12-03 22:05:33', component: 'TASKH', severity: 'INFO', message: 'ThCheckEmPriv: PRIV mode released for WP 3 after user session termination.' },
    ]
  },
  sm21_sys: {
    filename: 'SM21_System_Log_Export.log (Simulated)',
    entries: [
      { id: 'S-201', time: '2026-12-03 20:34:41', component: 'R49', severity: 'ERROR', message: 'Communication error, CPIC return code 020, SAP return code 223 (Destination S4H_TO_BW_PROD).' },
      { id: 'S-202', time: '2026-12-03 20:34:42', component: 'Q02', severity: 'CRITICAL', message: 'Stop Workprocess 8, PID 10448, Reason: RFC communication timeout during batch job Z_BW_DELTA_EXTRACTION_FI.' },
      { id: 'S-203', time: '2026-12-03 20:40:00', component: 'BY4', severity: 'WARNING', message: 'Database lock wait time exceeded 30s on table BKPF (Client 100).' },
      { id: 'S-204', time: '2026-12-03 21:00:02', component: 'A08', severity: 'INFO', message: 'Background job SAP_COLLECTOR_FOR_PERFMONITOR started on server s4h-app01_S4H_00.' },
    ]
  }
};

const AI_KNOWLEDGE_BASE = [
  {
    key: 'TSV_TNEW_PAGE_ALLOC_FAILED',
    title: 'TSV_TNEW_PAGE_ALLOC_FAILED — Extended & Heap Memory Exhaustion',
    summary: 'An ABAP program attempted to expand an internal table beyond the available Extended Memory (EM) and Heap Memory limits allocated to a single work process, forcing the process into PRIV mode or terminating with a short dump.',
    rootCauses: [
      { cause: 'Unbounded SELECT statement without WHERE clause restrictions on large tables (e.g., ACDOCA, BKPF, MSEG).', confidence: '94%' },
      { cause: 'Profile parameter ztta/roll_extension or abap/heap_area_dia sized too small for analytical custom Z-reports.', confidence: '81%' },
      { cause: 'Concurrent execution of memory-intensive background jobs and foreground extracts.', confidence: '67%' }
    ],
    steps: [
      'Inspect the full ST22 dump header and "Active Calls/Events" to identify the exact ABAP program and internal table name.',
      'Check SM50 / SM66 to see if other work processes are stuck in PRIV mode consuming host RAM.',
      'Review current memory buffers and heap utilization in ST02 (Tune Summary) and ST03N.',
      'Engage the ABAP developer to optimize the query (use PACKAGE SIZE, selective indexes, or CDS views).',
      'If system-wide RAM permits, evaluate increasing em/initial_size_MB and abap/heap_area_total via RZ10.'
    ],
    tcodes: [
      { code: 'ST22', desc: 'ABAP Dump Analysis' },
      { code: 'ST02', desc: 'Setups/Tune Buffers' },
      { code: 'SM50', desc: 'Work Process Overview' },
      { code: 'RZ10', desc: 'Edit Profile Parameters' }
    ]
  },
  {
    key: 'RFC_COMMUNICATION_FAILURE',
    title: 'RFC_COMMUNICATION_FAILURE / CPIC Return Code 020 (Gateway Timeout)',
    summary: 'The SAP Gateway (sapgwXX) could not establish or maintain a TCP/IP socket connection with the target RFC destination within the configured timeout threshold.',
    rootCauses: [
      { cause: 'Target system (bw-app01.sim.local) gateway service down, overloaded, or max connections (gw/max_conn) reached.', confidence: '91%' },
      { cause: 'Network firewall or Windows host socket drop between application server and target port 3301.', confidence: '78%' },
      { cause: 'Incorrect gateway host/service entry in SM59 destination configuration.', confidence: '62%' }
    ],
    steps: [
      'Open SM59, locate the failing destination, and run "Connection Test" followed by "Authorization Test".',
      'Inspect SAP Gateway monitor (SMGW) -> Goto -> Logged on Clients and check active connection count.',
      'Examine dev_rd (Gateway trace) and dev_rfc* trace files in AL11 / ST11 for NIPING or socket error codes.',
      'Verify network reachability and port availability from the OS level using niping -c -H <target_host> -S sapgw01.'
    ],
    tcodes: [
      { code: 'SM59', desc: 'RFC Destinations' },
      { code: 'SMGW', desc: 'Gateway Monitor' },
      { code: 'ST11', desc: 'Error Log Files' },
      { code: 'SM21', desc: 'Online System Log' }
    ]
  },
  {
    key: 'SQL_ERROR_129_HANA_ALLOC',
    title: 'HANA SQL Error 129 — Statement Memory Limit / Allocation Failed',
    summary: 'SAP HANA aborted a database query because the statement exceeded its per-statement memory limit or global allocation limit.',
    rootCauses: [
      { cause: 'Expensive SQL execution plan performing large intermediate column store joins on ACDOCA.', confidence: '92%' },
      { cause: 'Outdated table statistics causing suboptimal HANA optimizer plan selection.', confidence: '74%' }
    ],
    steps: [
      'Open DBACOCKPIT or ST04 -> SQL Plan Cache to capture the expensive SQL statement hash.',
      'Run SQL Plan Visualizer (PlanViz) in HANA Studio / Cockpit to pinpoint memory-heavy operators.',
      'Check statement_memory_limit parameter in HANA global.ini configuration.'
    ],
    tcodes: [
      { code: 'DBACOCKPIT', desc: 'DB Performance Monitor' },
      { code: 'ST04', desc: 'DB Performance Analysis' },
      { code: 'DB02', desc: 'Tables and Indexes Monitor' }
    ]
  }
];

const AUTOMATION_SCRIPTS = [
  {
    id: 'SCR-01',
    name: 'Collect Windows PerfMon & Host Telemetry',
    target: 'Local Windows Host (WIN-LAB-NODE01)',
    sourceType: 'local',
    schedule: 'Every 5 mins',
    lastRun: '2026-12-03 22:05:00',
    status: 'Success',
    duration: '1.4s',
    description: 'Queries local WMI / Performance Counters for CPU, RAM, Disk IOPS, and SAPHostControl service state.',
    sampleOutput: `[2026-12-03 22:05:00] INFO: Connecting to local WMI namespace root\\cimv2...\n[2026-12-03 22:05:01] METRIC: CPU_Load=34.2% | Mem_Used=11.8GB/32.0GB | Disk_C=48.4%\n[2026-12-03 22:05:01] SERVICE: SAPHostControl=RUNNING (PID 4120)\n[2026-12-03 22:05:01] DONE: Telemetry snapshot persisted to local lab store.`
  },
  {
    id: 'SCR-02',
    name: 'Parse SAP dev_w* Traces for Dump & SQL Errors',
    target: 'Simulated SAP Work Directory (/usr/sap/S4H/D00/work)',
    sourceType: 'simulated',
    schedule: 'Every 15 mins',
    lastRun: '2026-12-03 22:00:00',
    status: 'Warning',
    duration: '2.8s',
    description: 'Scans simulated work process trace files for TSV_TNEW, ORA/SQL errors, and PRIV mode transitions.',
    sampleOutput: `[2026-12-03 22:00:00] INFO: Scanning 12 simulated trace files in /usr/sap/S4H/D00/work...\n[2026-12-03 22:00:01] MATCH: dev_w0 line 418 -> TSV_TNEW_PAGE_ALLOC_FAILED (Severity: CRITICAL)\n[2026-12-03 22:00:02] MATCH: dev_w0 line 432 -> SQL error 129 on ACDOCA (Severity: ERROR)\n[2026-12-03 22:00:02] ALERT: 2 anomalies queued for AI Troubleshooting engine.`
  },
  {
    id: 'SCR-03',
    name: 'RFC Destination Health & Latency Sweep',
    target: 'Simulated SAP RFC Table (RFCDES)',
    sourceType: 'simulated',
    schedule: 'Every 10 mins',
    lastRun: '2026-12-03 21:50:00',
    status: 'Failed',
    duration: '6.2s',
    description: 'Executes simulated RFC_PING across all configured ABAP, HTTP, and TCP/IP destinations.',
    sampleOutput: `[2026-12-03 21:50:00] INFO: Testing 12 simulated RFC destinations...\n[2026-12-03 21:50:01] OK: SAPOSS (42ms), TMSADM@S4H (4ms), SAP_CPI_IFLOW_HTTPS (68ms)\n[2026-12-03 21:50:06] ERROR: S4H_TO_BW_PROD timed out after 5000ms (NIECONN_REFUSED)\n[2026-12-03 21:50:06] SUMMARY: 11/12 Passed, 1 Failed.`
  },
  {
    id: 'SCR-04',
    name: 'SAP Kernel & Profile Parameter Compliance Audit',
    target: 'Simulated Instance Profile (S4H_D00_s4h-app01)',
    sourceType: 'simulated',
    schedule: 'Daily at 06:00',
    lastRun: '2026-12-03 06:00:00',
    status: 'Success',
    duration: '3.1s',
    description: 'Validates simulated RZ10 profile parameters against SAP EarlyWatch Alert baseline rules.',
    sampleOutput: `[2026-12-03 06:00:00] INFO: Auditing 48 Basis profile parameters...\n[2026-12-03 06:00:02] PASS: rdisp/wp_no_dia = 12 (Recommended >= 10)\n[2026-12-03 06:00:02] PASS: login/no_automatic_user_sapstar = 1\n[2026-12-03 06:00:03] DONE: Compliance score 96/100.`
  }
];

const REPORTS_LIST = [
  { id: 'RPT-2026-1203-A', title: 'Daily Windows Local Host Utilization & Service Stability', category: 'Infrastructure Health', source: 'local', date: '2026-12-03 21:00', size: '1.2 MB', status: 'Ready' },
  { id: 'RPT-2026-1203-B', title: 'SAP S4H Simulated EarlyWatch & Work Process Bottleneck Summary', category: 'SAP Simulation', source: 'simulated', date: '2026-12-03 20:00', size: '2.8 MB', status: 'Ready' },
  { id: 'RPT-2026-1203-C', title: 'Critical Dump & dev_w* Trace Root Cause Digest (AI Assisted)', category: 'Log Analysis', source: 'simulated', date: '2026-12-03 18:30', size: '840 KB', status: 'Ready' },
  { id: 'RPT-2026-1202-D', title: 'Weekly RFC Latency & Background Job SLA Compliance', category: 'SAP Simulation', source: 'simulated', date: '2026-12-02 23:55', size: '3.4 MB', status: 'Ready' },
];

// ============================================================================
// REUSABLE ENTERPRISE UI COMPONENTS (DESIGN SYSTEM TOKENS)
// ============================================================================

const DataSourceBadge = ({ type, compact = false }) => {
  if (type === 'local') {
    return (
      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-blue-50 text-blue-700 border border-blue-200">
        <span className="w-1.5 h-1.5 rounded-full bg-blue-600" />
        {compact ? 'LOCAL HOST' : 'LOCAL WINDOWS TELEMETRY'}
      </span>
    );
  }
  if (type === 'simulated') {
    return (
      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-amber-50 text-amber-800 border border-amber-300">
        <span className="w-1.5 h-1.5 rounded-full bg-amber-500" />
        {compact ? 'SIMULATED' : 'SIMULATED SAP DATA'}
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-slate-100 text-slate-700 border border-slate-300">
      HYBRID LAB VIEW
    </span>
  );
};

const StatusPill = ({ status }) => {
  const normalized = (status || '').toLowerCase();
  let styles = 'bg-slate-100 text-slate-700 border-slate-200';
  let dot = 'bg-slate-500';

  if (['running', 'active', 'online', 'connected', 'successful', 'success', 'ready', 'ok'].includes(normalized)) {
    styles = 'bg-emerald-50 text-emerald-700 border-emerald-200';
    dot = 'bg-emerald-500';
  } else if (['warning', 'latency warning', 'priv', 'degraded'].includes(normalized)) {
    styles = 'bg-amber-50 text-amber-800 border-amber-200';
    dot = 'bg-amber-500';
  } else if (['failed', 'critical', 'error', 'stopped', 'timeout'].includes(normalized)) {
    styles = 'bg-rose-50 text-rose-700 border-rose-200';
    dot = 'bg-rose-600';
  } else if (['waiting', 'info'].includes(normalized)) {
    styles = 'bg-sky-50 text-sky-700 border-sky-200';
    dot = 'bg-sky-500';
  }

  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border ${styles}`}>
      <span className={`w-1.5 h-1.5 rounded-full ${dot}`} />
      {status}
    </span>
  );
};

const SectionHeader = ({ title, subtitle, sourceType, rightSlot }) => (
  <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 pb-4 border-b border-slate-200">
    <div>
      <div className="flex flex-wrap items-center gap-2.5">
        <h1 className="text-xl font-bold text-slate-900 tracking-tight">{title}</h1>
        {sourceType && <DataSourceBadge type={sourceType} />}
      </div>
      {subtitle && <p className="text-sm text-slate-500 mt-1">{subtitle}</p>}
    </div>
    {rightSlot && <div className="flex items-center gap-2 shrink-0">{rightSlot}</div>}
  </div>
);

const SparkAreaChart = ({ data, color = '#2563EB', height = 96, unit = '%', labels = [] }) => {
  const max = Math.max(...data, 100);
  const min = 0;
  const width = 360;
  const points = data.map((val, i) => {
    const x = (i / (data.length - 1)) * width;
    const y = height - ((val - min) / (max - min)) * (height - 16) - 8;
    return `${x},${y}`;
  });
  const linePath = `M ${points.join(' L ')}`;
  const areaPath = `${linePath} L ${width},${height} L 0,${height} Z`;

  return (
    <div className="w-full">
      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-24 overflow-visible">
        <defs>
          <linearGradient id={`grad-${color.replace('#', '')}`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={color} stopOpacity="0.18" />
            <stop offset="100%" stopColor={color} stopOpacity="0.01" />
          </linearGradient>
        </defs>
        {[0.25, 0.5, 0.75].map((ratio, idx) => (
          <line
            key={idx}
            x1="0"
            y1={height * ratio}
            x2={width}
            y2={height * ratio}
            stroke="#E2E8F0"
            strokeDasharray="3 3"
            strokeWidth="1"
          />
        ))}
        <path d={areaPath} fill={`url(#grad-${color.replace('#', '')})`} />
        <path d={linePath} fill="none" stroke={color} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
        {data.map((val, i) => {
          if (i !== data.length - 1 && i !== Math.floor(data.length / 2)) return null;
          const x = (i / (data.length - 1)) * width;
          const y = height - ((val - min) / (max - min)) * (height - 16) - 8;
          return (
            <g key={i}>
              <circle cx={x} cy={y} r="3.5" fill="#FFFFFF" stroke={color} strokeWidth="2" />
            </g>
          );
        })}
      </svg>
      {labels.length > 0 && (
        <div className="flex justify-between text-[11px] font-mono text-slate-400 mt-1">
          {labels.map((lbl, idx) => (
            <span key={idx}>{lbl}</span>
          ))}
        </div>
      )}
    </div>
  );
};

// ============================================================================
// MAIN APPLICATION SHELL & 11 INTERACTIVE WIREFRAME PAGES
// ============================================================================

export default function App() {
  const [activePage, setActivePage] = useState('overview');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [showDesignSpecs, setShowDesignSpecs] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);

  // Interactive Prototype States across Views
  const [simScenarioKey, setSimScenarioKey] = useState('normal');
  const simScenario = SIMULATION_SCENARIOS[simScenarioKey];

  const [infraTimeframe, setInfraTimeframe] = useState('1H');
  const [serviceFilter, setServiceFilter] = useState('');

  const [wpTypeFilter, setWpTypeFilter] = useState('ALL');
  const [wpStatusFilter, setWpStatusFilter] = useState('ALL');

  const [jobStatusFilter, setJobStatusFilter] = useState('ALL');

  const [rfcList, setRfcList] = useState(RFC_CONNECTIONS_DATA);
  const [testingRfc, setTestingRfc] = useState(null);

  const [selectedPreset, setSelectedPreset] = useState('dev_w0');
  const [logSeverityFilter, setLogSeverityFilter] = useState('ALL');
  const [logSearch, setLogSearch] = useState('');

  const [aiQuery, setAiQuery] = useState('TSV_TNEW_PAGE_ALLOC_FAILED');
  const [selectedAiCaseKey, setSelectedAiCaseKey] = useState('TSV_TNEW_PAGE_ALLOC_FAILED');

  const [scriptsState, setScriptsState] = useState(AUTOMATION_SCRIPTS);
  const [runningScriptId, setRunningScriptId] = useState(null);
  const [activeLogModal, setActiveLogModal] = useState(null);

  const [reportCategory, setReportCategory] = useState('ALL');
  const [toastMessage, setToastMessage] = useState(null);

  const [settingsSaved, setSettingsSaved] = useState(false);
  const [cpuWarnThreshold, setCpuWarnThreshold] = useState(75);
  const [ramWarnThreshold, setRamWarnThreshold] = useState(80);
  const [pollingInterval, setPollingInterval] = useState('10s');

  const triggerToast = (msg) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 3500);
  };

  const handleJumpToAi = (errorText) => {
    setAiQuery(errorText);
    if (errorText.includes('RFC') || errorText.includes('CPIC') || errorText.includes('S4H_TO_BW')) {
      setSelectedAiCaseKey('RFC_COMMUNICATION_FAILURE');
    } else if (errorText.includes('SQL') || errorText.includes('129')) {
      setSelectedAiCaseKey('SQL_ERROR_129_HANA_ALLOC');
    } else {
      setSelectedAiCaseKey('TSV_TNEW_PAGE_ALLOC_FAILED');
    }
    setActivePage('ai-troubleshooting');
  };

  const handleTestRfc = (name) => {
    setTestingRfc(name);
    setTimeout(() => {
      setRfcList((prev) =>
        prev.map((item) => {
          if (item.name !== name) return item;
          const isFailed = item.status === 'Failed';
          return {
            ...item,
            lastChecked: 'Just now',
            latency: isFailed ? 'Timeout (5000ms)' : `${Math.floor(Math.random() * 45) + 8} ms`
          };
        })
      );
      setTestingRfc(null);
      triggerToast(`Simulated SM59 connection test executed for ${name}`);
    }, 650);
  };

  const handleRunScript = (script) => {
    setRunningScriptId(script.id);
    setTimeout(() => {
      setScriptsState((prev) =>
        prev.map((s) =>
          s.id === script.id
            ? { ...s, lastRun: '2026-12-03 22:10:00 (Just now)', status: 'Success' }
            : s
        )
      );
      setRunningScriptId(null);
      triggerToast(`Executed automation playbook: ${script.name}`);
    }, 800);
  };

  // Filtered collections
  const filteredWPs = useMemo(() => {
    return WORK_PROCESSES_DATA.filter((wp) => {
      const matchType = wpTypeFilter === 'ALL' || wp.type === wpTypeFilter;
      const matchStatus = wpStatusFilter === 'ALL' || wp.status.toUpperCase() === wpStatusFilter;
      return matchType && matchStatus;
    });
  }, [wpTypeFilter, wpStatusFilter]);

  const filteredJobs = useMemo(() => {
    return BACKGROUND_JOBS_DATA.filter((job) => {
      if (jobStatusFilter === 'ALL') return true;
      return job.status.toUpperCase() === jobStatusFilter;
    });
  }, [jobStatusFilter]);

  const currentLogEntries = useMemo(() => {
    const raw = LOG_PRESETS[selectedPreset]?.entries || [];
    return raw.filter((entry) => {
      const matchSev = logSeverityFilter === 'ALL' || entry.severity === logSeverityFilter;
      const matchSearch =
        !logSearch ||
        entry.message.toLowerCase().includes(logSearch.toLowerCase()) ||
        entry.component.toLowerCase().includes(logSearch.toLowerCase());
      return matchSev && matchSearch;
    });
  }, [selectedPreset, logSeverityFilter, logSearch]);

  const activeAiCase = AI_KNOWLEDGE_BASE.find((k) => k.key === selectedAiCaseKey) || AI_KNOWLEDGE_BASE[0];

  // Group sidebar items
  const navGroups = ['OPERATIONS', 'SAP LANDSCAPE (SIM)', 'DIAGNOSTICS & AI', 'ADMINISTRATION'];

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex font-sans antialiased">
      {/* ====================================================================
          FIXED DARK NAVY LEFT SIDEBAR (#0F172A / slate-900)
      ==================================================================== */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 bg-slate-900 text-slate-200 border-r border-slate-800 flex flex-col transition-transform duration-200 lg:translate-x-0 ${
          mobileMenuOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        {/* Brand Header */}
        <div className="h-16 px-4 flex items-center justify-between border-b border-slate-800 shrink-0">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-md bg-blue-600 flex items-center justify-center text-white font-bold text-sm shadow-sm">
              SB
            </div>
            <div>
              <div className="text-sm font-bold text-white leading-tight tracking-tight">SAP Basis Ops</div>
              <div className="text-[11px] text-slate-400 font-mono">AI & Infra Lab v0.1</div>
            </div>
          </div>
          <button
            onClick={() => setMobileMenuOpen(false)}
            className="lg:hidden p-1.5 text-slate-400 hover:text-white rounded"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Navigation Links */}
        <nav className="flex-1 overflow-y-auto py-4 px-3 space-y-5">
          {navGroups.map((group) => (
            <div key={group}>
              <div className="px-2.5 mb-1.5 text-[10px] font-semibold tracking-wider text-slate-400 uppercase flex items-center justify-between">
                <span>{group}</span>
                {group.includes('SIM') && (
                  <span className="text-[9px] px-1.5 py-0.2 rounded bg-amber-500/15 text-amber-300 border border-amber-500/30">
                    MOCK
                  </span>
                )}
              </div>
              <div className="space-y-0.5">
                {NAV_ITEMS.filter((item) => item.group === group).map((item) => {
                  const Icon = item.icon;
                  const isActive = activePage === item.id;
                  return (
                    <button
                      key={item.id}
                      onClick={() => {
                        setActivePage(item.id);
                        setMobileMenuOpen(false);
                      }}
                      className={`w-full flex items-center justify-between px-2.5 py-2 rounded-md text-xs font-medium transition-colors ${
                        isActive
                          ? 'bg-blue-600 text-white shadow-sm'
                          : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
                      }`}
                    >
                      <span className="flex items-center gap-2.5 truncate">
                        <Icon className={`w-4 h-4 shrink-0 ${isActive ? 'text-white' : 'text-slate-400'}`} />
                        <span className="truncate">{item.label}</span>
                      </span>
                      {item.tcode && (
                        <span
                          className={`font-mono text-[10px] px-1.5 py-0.5 rounded ${
                            isActive ? 'bg-blue-700 text-blue-100' : 'bg-slate-800 text-slate-400'
                          }`}
                        >
                          {item.tcode}
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>

        {/* Wireframe / Design System Quick Inspector Button */}
        <div className="p-3 border-t border-slate-800 bg-slate-950/50 shrink-0">
          <button
            onClick={() => setShowDesignSpecs(true)}
            className="w-full flex items-center justify-between px-3 py-2 rounded-md bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-medium border border-slate-700 transition-colors"
          >
            <span className="flex items-center gap-2">
              <BookOpen className="w-3.5 h-3.5 text-blue-400" />
              UI/UX Design Specs
            </span>
            <ChevronRight className="w-3.5 h-3.5 text-slate-400" />
          </button>
        </div>
      </aside>

      {/* Mobile Backdrop */}
      {mobileMenuOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/50 lg:hidden"
          onClick={() => setMobileMenuOpen(false)}
        />
      )}

      {/* ====================================================================
          MAIN CONTENT AREA (TOP BAR + DYNAMIC PAGE CANVAS)
      ==================================================================== */}
      <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
        {/* Top Application Header */}
        <header className="sticky top-0 z-20 h-16 bg-white border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button
              onClick={() => setMobileMenuOpen(true)}
              className="lg:hidden p-2 rounded-md text-slate-600 hover:bg-slate-100"
              aria-label="Open menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-2.5 truncate">
              <span className="font-semibold text-sm sm:text-base text-slate-900 truncate">
                SAP Basis Infrastructure & AI Operations Platform
              </span>
              <span className="hidden sm:inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded text-xs font-bold tracking-wider bg-slate-900 text-white font-mono">
                <span className="w-1.5 h-1.5 rounded-full bg-emerald-400" />
                LOCAL LAB
              </span>
            </div>
          </div>

          {/* Right Header Controls: Data Provenance Legend, Notifications, Profile */}
          <div className="flex items-center gap-2 sm:gap-3 shrink-0">
            <div className="hidden xl:flex items-center gap-2 px-3 py-1.5 rounded-md bg-slate-50 border border-slate-200 text-xs">
              <span className="flex items-center gap-1 text-blue-700 font-medium">
                <span className="w-2 h-2 rounded-full bg-blue-600" />
                Host: Local Windows
              </span>
              <span className="text-slate-300">|</span>
              <span className="flex items-center gap-1 text-amber-800 font-medium">
                <span className="w-2 h-2 rounded-full bg-amber-500" />
                SAP: Simulated (S4H)
              </span>
            </div>

            {/* Notifications Bell */}
            <div className="relative">
              <button
                onClick={() => setShowNotifications(!showNotifications)}
                className="relative p-2 rounded-md text-slate-600 hover:bg-slate-100 border border-transparent hover:border-slate-200"
                aria-label="Notifications"
              >
                <Bell className="w-4 h-4" />
                <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-rose-600" />
              </button>

              {showNotifications && (
                <div className="absolute right-0 mt-2 w-80 bg-white rounded-lg shadow-lg border border-slate-200 z-50 overflow-hidden">
                  <div className="px-3.5 py-2.5 bg-slate-50 border-b border-slate-200 flex items-center justify-between">
                    <span className="text-xs font-semibold text-slate-800">System Alerts (3 Unread)</span>
                    <button
                      onClick={() => setShowNotifications(false)}
                      className="text-xs text-blue-600 hover:underline"
                    >
                      Close
                    </button>
                  </div>
                  <div className="divide-y divide-slate-100 max-h-72 overflow-y-auto text-xs">
                    <div className="p-3 hover:bg-slate-50">
                      <div className="flex items-center justify-between mb-1">
                        <span className="font-semibold text-rose-700">CRITICAL • SIMULATED SAP</span>
                        <span className="font-mono text-[10px] text-slate-400">22:01</span>
                      </div>
                      <p className="text-slate-700">TSV_TNEW_PAGE_ALLOC_FAILED detected in dev_w0 (WP 3 PRIV mode).</p>
                    </div>
                    <div className="p-3 hover:bg-slate-50">
                      <div className="flex items-center justify-between mb-1">
                        <span className="font-semibold text-amber-700">WARNING • SIMULATED SAP</span>
                        <span className="font-mono text-[10px] text-slate-400">20:34</span>
                      </div>
                      <p className="text-slate-700">RFC destination S4H_TO_BW_PROD timed out during delta job.</p>
                    </div>
                    <div className="p-3 hover:bg-slate-50">
                      <div className="flex items-center justify-between mb-1">
                        <span className="font-semibold text-blue-700">INFO • LOCAL WINDOWS</span>
                        <span className="font-mono text-[10px] text-slate-400">20:00</span>
                      </div>
                      <p className="text-slate-700">Local host node WIN-LAB-NODE01 telemetry baseline healthy.</p>
                    </div>
                  </div>
                </div>
              )}
            </div>

            {/* User Profile Pill */}
            <div className="flex items-center gap-2 pl-2 border-l border-slate-200">
              <div className="w-8 h-8 rounded-full bg-slate-800 text-white flex items-center justify-center text-xs font-semibold">
                BA
              </div>
              <div className="hidden md:block text-left">
                <div className="text-xs font-semibold text-slate-800 leading-none">Basis Admin</div>
                <div className="text-[11px] font-mono text-slate-500 mt-0.5">WIN-LAB-NODE01</div>
              </div>
            </div>
          </div>
        </header>

        {/* Prototype Phase Notice Banner */}
        <div className="bg-slate-100 border-b border-slate-200 px-4 sm:px-6 py-2 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
          <div className="flex items-center gap-2">
            <Info className="w-3.5 h-3.5 text-blue-600 shrink-0" />
            <span>
              <strong>UI/UX Wireframe Prototype (Phase 1):</strong> Interactive frontend architecture demonstrating separation between{' '}
              <span className="text-blue-700 font-semibold">Local Windows Host Metrics</span> and{' '}
              <span className="text-amber-800 font-semibold">Simulated SAP S/4HANA Telemetry</span>.
            </span>
          </div>
          <button
            onClick={() => setShowDesignSpecs(true)}
            className="text-blue-600 hover:text-blue-700 font-semibold underline shrink-0"
          >
            View Component & Architecture Spec
          </button>
        </div>

        {/* Main Workspace Canvas */}
        <main className="flex-1 p-4 sm:p-6 max-w-[1440px] w-full mx-auto space-y-6">
          {/* ================================================================
              PAGE 1: OVERVIEW (SAP BASIS OPERATIONS CENTER)
          ================================================================ */}
          {activePage === 'overview' && (
            <div className="space-y-6">
              {/* A. Welcome Section */}
              <div className="bg-white rounded-lg border border-slate-200 p-5 shadow-xs flex flex-col md:flex-row md:items-center md:justify-between gap-4">
                <div>
                  <div className="flex flex-wrap items-center gap-2.5">
                    <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
                      SAP Basis Operations Center
                    </h1>
                    <span className="px-2.5 py-0.5 rounded text-xs font-bold font-mono bg-blue-50 text-blue-700 border border-blue-200">
                      LOCAL LAB
                    </span>
                  </div>
                  <p className="text-sm text-slate-500 mt-1">
                    Monitor infrastructure, analyse SAP logs and troubleshoot system issues.
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <button
                    onClick={() => setActivePage('log-analyzer')}
                    className="px-3.5 py-2 rounded-md bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold flex items-center gap-1.5"
                  >
                    <FileText className="w-3.5 h-3.5 text-slate-500" />
                    Analyze SAP Logs
                  </button>
                  <button
                    onClick={() => setActivePage('ai-troubleshooting')}
                    className="px-3.5 py-2 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5 shadow-xs"
                  >
                    <Sparkles className="w-3.5 h-3.5" />
                    AI Troubleshooter
                  </button>
                </div>
              </div>

              {/* B. Summary Cards (4 KPIs clearly distinguishing Local Host vs Simulated SAP) */}
              <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
                {/* Card 1: Windows CPU */}
                <div className="bg-white rounded-lg border border-slate-200 p-4 shadow-xs">
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Windows CPU Usage</span>
                    <DataSourceBadge type="local" compact />
                  </div>
                  <div className="flex items-baseline justify-between mt-2">
                    <div className="text-2xl font-bold text-slate-900 font-mono">34.2%</div>
                    <span className="text-xs text-emerald-600 font-medium">8 Cores / 16 Threads</span>
                  </div>
                  <div className="w-full bg-slate-100 h-1.5 rounded-full mt-3 overflow-hidden">
                    <div className="bg-blue-600 h-full rounded-full" style={{ width: '34.2%' }} />
                  </div>
                  <div className="text-[11px] text-slate-400 mt-2 font-mono">Host: WIN-LAB-NODE01</div>
                </div>

                {/* Card 2: Windows Memory */}
                <div className="bg-white rounded-lg border border-slate-200 p-4 shadow-xs">
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Windows Memory Usage</span>
                    <DataSourceBadge type="local" compact />
                  </div>
                  <div className="flex items-baseline justify-between mt-2">
                    <div className="text-2xl font-bold text-slate-900 font-mono">11.8 GB</div>
                    <span className="text-xs text-slate-500 font-mono">/ 32.0 GB (36.9%)</span>
                  </div>
                  <div className="w-full bg-slate-100 h-1.5 rounded-full mt-3 overflow-hidden">
                    <div className="bg-blue-600 h-full rounded-full" style={{ width: '36.9%' }} />
                  </div>
                  <div className="text-[11px] text-slate-400 mt-2 font-mono">20.2 GB Available</div>
                </div>

                {/* Card 3: Windows Disk */}
                <div className="bg-white rounded-lg border border-slate-200 p-4 shadow-xs">
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Windows Disk Usage</span>
                    <DataSourceBadge type="local" compact />
                  </div>
                  <div className="flex items-baseline justify-between mt-2">
                    <div className="text-2xl font-bold text-slate-900 font-mono">248 GB</div>
                    <span className="text-xs text-slate-500 font-mono">/ 512 GB (48.4%)</span>
                  </div>
                  <div className="w-full bg-slate-100 h-1.5 rounded-full mt-3 overflow-hidden">
                    <div className="bg-blue-600 h-full rounded-full" style={{ width: '48.4%' }} />
                  </div>
                  <div className="text-[11px] text-slate-400 mt-2 font-mono">NVMe C:\ System Volume</div>
                </div>

                {/* Card 4: SAP Simulator Status */}
                <div className="bg-white rounded-lg border border-amber-300/80 p-4 shadow-xs relative">
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">SAP Simulator Status</span>
                    <DataSourceBadge type="simulated" compact />
                  </div>
                  <div className="flex items-center justify-between mt-2">
                    <div className="text-xl font-bold text-slate-900 font-mono">SID: S4H</div>
                    <StatusPill status={simScenario.instanceStatus} />
                  </div>
                  <div className="text-xs text-slate-600 mt-3 truncate">
                    Profile: <span className="font-semibold">{simScenario.name}</span>
                  </div>
                  <button
                    onClick={() => setActivePage('simulator')}
                    className="text-[11px] text-blue-600 hover:underline font-medium mt-1 inline-flex items-center gap-0.5"
                  >
                    Configure simulation scenario <ChevronRight className="w-3 h-3" />
                  </button>
                </div>
              </div>

              {/* C & D: Split Infrastructure Health (Local Windows) vs SAP Environment Health (Simulated) */}
              <div className="grid grid-cols-1 xl:grid-cols-12 gap-6">
                {/* C. Infrastructure Health (Local Windows Host) */}
                <div className="xl:col-span-7 bg-white rounded-lg border border-slate-200 p-5 shadow-xs space-y-5">
                  <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <h2 className="text-base font-bold text-slate-900">Infrastructure Health</h2>
                        <DataSourceBadge type="local" />
                      </div>
                      <p className="text-xs text-slate-500 mt-0.5">
                        Real-time local Windows workstation telemetry & host service checks
                      </p>
                    </div>
                    <button
                      onClick={() => setActivePage('infrastructure')}
                      className="text-xs font-semibold text-blue-600 hover:text-blue-700 flex items-center gap-1"
                    >
                      Host Details <ArrowUpRight className="w-3.5 h-3.5" />
                    </button>
                  </div>

                  {/* 3 Mini Telemetry Charts */}
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                    <div className="p-3 rounded-md bg-slate-50 border border-slate-200/80">
                      <div className="flex justify-between items-center mb-1">
                        <span className="text-xs font-semibold text-slate-700">CPU Load</span>
                        <span className="text-xs font-mono font-bold text-blue-600">34.2%</span>
                      </div>
                      <SparkAreaChart
                        data={[22, 28, 31, 45, 39, 32, 34]}
                        color="#2563EB"
                        labels={['-30m', '-15m', 'Now']}
                      />
                    </div>

                    <div className="p-3 rounded-md bg-slate-50 border border-slate-200/80">
                      <div className="flex justify-between items-center mb-1">
                        <span className="text-xs font-semibold text-slate-700">Memory Usage</span>
                        <span className="text-xs font-mono font-bold text-indigo-600">36.9%</span>
                      </div>
                      <SparkAreaChart
                        data={[34, 35, 35, 36, 37, 36, 37]}
                        color="#4F46E5"
                        labels={['-30m', '-15m', 'Now']}
                      />
                    </div>

                    <div className="p-3 rounded-md bg-slate-50 border border-slate-200/80">
                      <div className="flex justify-between items-center mb-1">
                        <span className="text-xs font-semibold text-slate-700">Disk I/O & Cap</span>
                        <span className="text-xs font-mono font-bold text-emerald-600">48.4%</span>
                      </div>
                      <SparkAreaChart
                        data={[48, 48, 48, 48, 48, 48, 48]}
                        color="#059669"
                        labels={['C:\\', 'D:\\', 'Total']}
                      />
                    </div>
                  </div>

                  {/* Windows Service Status Table */}
                  <div>
                    <div className="text-xs font-semibold text-slate-700 mb-2">Windows Host Services</div>
                    <div className="overflow-x-auto border border-slate-200 rounded-md">
                      <table className="w-full text-left border-collapse text-xs">
                        <thead>
                          <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                            <th className="py-2 px-3">Service Name</th>
                            <th className="py-2 px-3">PID</th>
                            <th className="py-2 px-3">Memory</th>
                            <th className="py-2 px-3 text-right">Status</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {WINDOWS_SERVICES.slice(0, 4).map((srv) => (
                            <tr key={srv.name} className="hover:bg-slate-50/80">
                              <td className="py-2 px-3 font-medium text-slate-800">
                                {srv.displayName}
                                <span className="block font-mono text-[10px] text-slate-400">{srv.name}</span>
                              </td>
                              <td className="py-2 px-3 font-mono text-slate-600">{srv.pid || '—'}</td>
                              <td className="py-2 px-3 font-mono text-slate-600">{srv.mem}</td>
                              <td className="py-2 px-3 text-right">
                                <StatusPill status={srv.status} />
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>
                </div>

                {/* D. SAP Environment Health (Clearly Marked SIMULATED) */}
                <div className="xl:col-span-5 bg-white rounded-lg border border-amber-300/80 p-5 shadow-xs flex flex-col justify-between space-y-5">
                  <div>
                    <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
                      <div>
                        <div className="flex items-center gap-2">
                          <h2 className="text-base font-bold text-slate-900">SAP Environment Health</h2>
                          <DataSourceBadge type="simulated" />
                        </div>
                        <p className="text-xs text-slate-500 mt-0.5">
                          Simulated S/4HANA 2023 landscape telemetry (SID: S4H)
                        </p>
                      </div>
                      <button
                        onClick={() => setActivePage('simulator')}
                        className="text-xs font-semibold text-blue-600 hover:text-blue-700 flex items-center gap-1"
                      >
                        Simulator <ArrowUpRight className="w-3.5 h-3.5" />
                      </button>
                    </div>

                    {/* 5 Core SAP Health Indicators */}
                    <div className="mt-4 divide-y divide-slate-100 border border-slate-200 rounded-md">
                      <div className="p-3 flex items-center justify-between bg-slate-50/50">
                        <div>
                          <div className="text-xs font-semibold text-slate-800">SAP Instance Status</div>
                          <div className="text-[11px] font-mono text-slate-500">ASCS00 + PAS D00 (s4h-app01)</div>
                        </div>
                        <StatusPill status={simScenario.instanceStatus} />
                      </div>

                      <div
                        onClick={() => setActivePage('work-processes')}
                        className="p-3 flex items-center justify-between hover:bg-slate-50 cursor-pointer"
                      >
                        <div>
                          <div className="text-xs font-semibold text-slate-800 flex items-center gap-1.5">
                            Active Work Processes <span className="font-mono text-[10px] text-slate-400">(SM50)</span>
                          </div>
                          <div className="text-[11px] text-slate-500">DIA: 12 | BTC: 6 | UPD: 4 | SPO: 2</div>
                        </div>
                        <span className="font-mono text-sm font-bold text-slate-900">{simScenario.activeWPs}</span>
                      </div>

                      <div
                        onClick={() => setActivePage('background-jobs')}
                        className="p-3 flex items-center justify-between hover:bg-slate-50 cursor-pointer"
                      >
                        <div>
                          <div className="text-xs font-semibold text-slate-800 flex items-center gap-1.5">
                            Failed Background Jobs <span className="font-mono text-[10px] text-slate-400">(SM37)</span>
                          </div>
                          <div className="text-[11px] text-slate-500">Last 24 hours batch execution window</div>
                        </div>
                        <span className="px-2.5 py-0.5 rounded-full text-xs font-mono font-bold bg-rose-50 text-rose-700 border border-rose-200">
                          {simScenario.failedJobs} Failed
                        </span>
                      </div>

                      <div
                        onClick={() => setActivePage('rfc-connections')}
                        className="p-3 flex items-center justify-between hover:bg-slate-50 cursor-pointer"
                      >
                        <div>
                          <div className="text-xs font-semibold text-slate-800 flex items-center gap-1.5">
                            RFC Connection Status <span className="font-mono text-[10px] text-slate-400">(SM59)</span>
                          </div>
                          <div className="text-[11px] text-slate-500">ABAP, HTTP & TCP/IP destinations</div>
                        </div>
                        <span className="font-mono text-xs font-bold text-amber-700 bg-amber-50 px-2.5 py-0.5 rounded border border-amber-200">
                          {simScenario.rfcStatus}
                        </span>
                      </div>

                      <div className="p-3 flex items-center justify-between">
                        <div>
                          <div className="text-xs font-semibold text-slate-800">Database Status (SAP HANA)</div>
                          <div className="text-[11px] font-mono text-slate-500">HDB 2.0 SPS07 • Tenant S4H</div>
                        </div>
                        <span className="font-mono text-xs font-semibold text-emerald-700">{simScenario.dbStatus}</span>
                      </div>
                    </div>
                  </div>

                  {/* Quick Scenario Switcher inside Overview */}
                  <div className="p-3 rounded-md bg-amber-50/70 border border-amber-200 text-xs">
                    <div className="font-semibold text-amber-900 mb-1.5 flex items-center justify-between">
                      <span>Active Simulation Scenario:</span>
                      <span className="font-mono text-[10px] uppercase">Interactive Demo</span>
                    </div>
                    <select
                      value={simScenarioKey}
                      onChange={(e) => setSimScenarioKey(e.target.value)}
                      className="w-full rounded border border-amber-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-800 focus:outline-none focus:ring-2 focus:ring-blue-500"
                    >
                      {Object.values(SIMULATION_SCENARIOS).map((sc) => (
                        <option key={sc.id} value={sc.id}>
                          {sc.name}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              </div>

              {/* E & F: Recent Alerts & Recent Activity */}
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                {/* E. Recent Alerts */}
                <div className="bg-white rounded-lg border border-slate-200 p-5 shadow-xs">
                  <div className="flex items-center justify-between pb-3 border-b border-slate-100">
                    <h2 className="text-base font-bold text-slate-900">Recent Alerts</h2>
                    <span className="text-xs text-slate-500">Prioritized by severity</span>
                  </div>
                  <div className="divide-y divide-slate-100 mt-2">
                    <div className="py-3 flex items-start justify-between gap-3">
                      <div className="flex items-start gap-2.5">
                        <XCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="text-xs font-bold text-slate-900">TSV_TNEW_PAGE_ALLOC_FAILED</span>
                            <StatusPill status="Critical" />
                            <DataSourceBadge type="simulated" compact />
                          </div>
                          <p className="text-xs text-slate-600 mt-1">
                            Work process W3 entered PRIV mode during ZFI_GL_EXTRACT_ALL execution.
                          </p>
                          <div className="text-[11px] font-mono text-slate-400 mt-1">2026-12-03 22:01:19</div>
                        </div>
                      </div>
                      <button
                        onClick={() => handleJumpToAi('TSV_TNEW_PAGE_ALLOC_FAILED')}
                        className="px-2.5 py-1 rounded bg-blue-50 hover:bg-blue-100 text-blue-700 text-[11px] font-semibold shrink-0"
                      >
                        Diagnose
                      </button>
                    </div>

                    <div className="py-3 flex items-start justify-between gap-3">
                      <div className="flex items-start gap-2.5">
                        <AlertTriangle className="w-4 h-4 text-amber-500 shrink-0 mt-0.5" />
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="text-xs font-bold text-slate-900">RFC Timeout: S4H_TO_BW_PROD</span>
                            <StatusPill status="Warning" />
                            <DataSourceBadge type="simulated" compact />
                          </div>
                          <p className="text-xs text-slate-600 mt-1">
                            Gateway connection attempt timed out after 5000ms (CPIC 020).
                          </p>
                          <div className="text-[11px] font-mono text-slate-400 mt-1">2026-12-03 20:34:41</div>
                        </div>
                      </div>
                      <button
                        onClick={() => handleJumpToAi('RFC_COMMUNICATION_FAILURE')}
                        className="px-2.5 py-1 rounded bg-blue-50 hover:bg-blue-100 text-blue-700 text-[11px] font-semibold shrink-0"
                      >
                        Diagnose
                      </button>
                    </div>

                    <div className="py-3 flex items-start justify-between gap-3">
                      <div className="flex items-start gap-2.5">
                        <Info className="w-4 h-4 text-blue-600 shrink-0 mt-0.5" />
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="text-xs font-bold text-slate-900">Windows Print Spooler Stopped</span>
                            <StatusPill status="Info" />
                            <DataSourceBadge type="local" compact />
                          </div>
                          <p className="text-xs text-slate-600 mt-1">
                            Local Windows service Spooler is currently stopped (Manual startup).
                          </p>
                          <div className="text-[11px] font-mono text-slate-400 mt-1">2026-12-03 19:12:04</div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>

                {/* F. Recent Activity */}
                <div className="bg-white rounded-lg border border-slate-200 p-5 shadow-xs">
                  <div className="flex items-center justify-between pb-3 border-b border-slate-100">
                    <h2 className="text-base font-bold text-slate-900">Recent Activity</h2>
                    <span className="text-xs text-slate-500">Audit & operations timeline</span>
                  </div>
                  <div className="mt-3 space-y-3.5 text-xs">
                    <div className="flex items-start gap-3">
                      <div className="w-2 h-2 rounded-full bg-blue-600 mt-1.5 shrink-0" />
                      <div className="flex-1">
                        <div className="flex justify-between">
                          <span className="font-semibold text-slate-800">Local Host PerfMon Collector Completed</span>
                          <span className="font-mono text-[11px] text-slate-400">22:05</span>
                        </div>
                        <p className="text-slate-500 mt-0.5">Script SCR-01 captured CPU (34.2%) and RAM (11.8 GB) from WIN-LAB-NODE01.</p>
                      </div>
                    </div>

                    <div className="flex items-start gap-3">
                      <div className="w-2 h-2 rounded-full bg-amber-500 mt-1.5 shrink-0" />
                      <div className="flex-1">
                        <div className="flex justify-between">
                          <span className="font-semibold text-slate-800">Simulated Trace File dev_w0 Parsed</span>
                          <span className="font-mono text-[11px] text-slate-400">22:00</span>
                        </div>
                        <p className="text-slate-500 mt-0.5">Log Analyzer flagged 1 CRITICAL memory dump and 1 HANA SQL error.</p>
                      </div>
                    </div>

                    <div className="flex items-start gap-3">
                      <div className="w-2 h-2 rounded-full bg-emerald-500 mt-1.5 shrink-0" />
                      <div className="flex-1">
                        <div className="flex justify-between">
                          <span className="font-semibold text-slate-800">AI Diagnostic Playbook Generated</span>
                          <span className="font-mono text-[11px] text-slate-400">21:42</span>
                        </div>
                        <p className="text-slate-500 mt-0.5">Recommended ST22, ST02, and RZ10 checks for ABAP extended memory exhaustion.</p>
                      </div>
                    </div>

                    <div className="flex items-start gap-3">
                      <div className="w-2 h-2 rounded-full bg-slate-400 mt-1.5 shrink-0" />
                      <div className="flex-1">
                        <div className="flex justify-between">
                          <span className="font-semibold text-slate-800">EarlyWatch Simulation Digest Exported</span>
                          <span className="font-mono text-[11px] text-slate-400">20:00</span>
                        </div>
                        <p className="text-slate-500 mt-0.5">Generated report RPT-2026-1203-B for simulated SID S4H.</p>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 2: INFRASTRUCTURE MONITORING (LOCAL WINDOWS HOST)
          ================================================================ */}
          {activePage === 'infrastructure' && (
            <div className="space-y-6">
              <SectionHeader
                title="Windows Infrastructure Monitoring"
                subtitle="Hardware telemetry, resource utilization curves, and Windows OS service status from local host WIN-LAB-NODE01."
                sourceType="local"
                rightSlot={
                  <div className="inline-flex rounded-md border border-slate-300 bg-white p-0.5 text-xs">
                    {['1H', '6H', '24H'].map((tf) => (
                      <button
                        key={tf}
                        onClick={() => setInfraTimeframe(tf)}
                        className={`px-2.5 py-1 rounded font-mono font-semibold ${
                          infraTimeframe === tf ? 'bg-blue-600 text-white' : 'text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        {tf}
                      </button>
                    ))}
                  </div>
                }
              />

              {/* Host Specification Strip */}
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                <div className="bg-white p-4 rounded-lg border border-slate-200">
                  <div className="text-[11px] font-semibold text-slate-400 uppercase">Hostname & OS</div>
                  <div className="text-sm font-bold text-slate-900 font-mono mt-1">WIN-LAB-NODE01</div>
                  <div className="text-xs text-slate-500 mt-0.5">Windows 11 Pro / Server 2022</div>
                </div>
                <div className="bg-white p-4 rounded-lg border border-slate-200">
                  <div className="text-[11px] font-semibold text-slate-400 uppercase">Processor Architecture</div>
                  <div className="text-sm font-bold text-slate-900 mt-1">Intel Core i7 / Xeon (8C/16T)</div>
                  <div className="text-xs text-slate-500 mt-0.5">Base 3.20 GHz • Virtualization On</div>
                </div>
                <div className="bg-white p-4 rounded-lg border border-slate-200">
                  <div className="text-[11px] font-semibold text-slate-400 uppercase">Physical RAM</div>
                  <div className="text-sm font-bold text-slate-900 font-mono mt-1">32.0 GB DDR5</div>
                  <div className="text-xs text-slate-500 mt-0.5">11.8 GB In Use • 4.2 GB Committed</div>
                </div>
                <div className="bg-white p-4 rounded-lg border border-slate-200">
                  <div className="text-[11px] font-semibold text-slate-400 uppercase">System Uptime</div>
                  <div className="text-sm font-bold text-emerald-700 font-mono mt-1">14d 06h 42m</div>
                  <div className="text-xs text-slate-500 mt-0.5">WMI Collector Status: Healthy</div>
                </div>
              </div>

              {/* Detailed Historical Charts */}
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <div className="bg-white p-5 rounded-lg border border-slate-200">
                  <div className="flex items-center justify-between mb-3">
                    <div>
                      <h3 className="text-sm font-bold text-slate-900">CPU Utilization History ({infraTimeframe})</h3>
                      <p className="text-xs text-slate-500">User space vs. Kernel time across 16 logical processors</p>
                    </div>
                    <span className="text-lg font-bold font-mono text-blue-600">34.2%</span>
                  </div>
                  <SparkAreaChart
                    data={
                      infraTimeframe === '1H'
                        ? [18, 22, 29, 44, 38, 31, 27, 35, 34]
                        : infraTimeframe === '6H'
                        ? [15, 19, 48, 52, 30, 28, 41, 36, 34]
                        : [12, 14, 18, 62, 45, 33, 29, 38, 34]
                    }
                    color="#2563EB"
                    labels={[`-${infraTimeframe}`, 'Midpoint', 'Current']}
                  />
                </div>

                <div className="bg-white p-5 rounded-lg border border-slate-200">
                  <div className="flex items-center justify-between mb-3">
                    <div>
                      <h3 className="text-sm font-bold text-slate-900">Physical Memory Allocation ({infraTimeframe})</h3>
                      <p className="text-xs text-slate-500">Active working set + standby cache (32.0 GB total)</p>
                    </div>
                    <span className="text-lg font-bold font-mono text-indigo-600">11.8 GB</span>
                  </div>
                  <SparkAreaChart
                    data={[10.2, 10.5, 11.0, 11.4, 11.9, 11.7, 11.8, 11.8]}
                    color="#4F46E5"
                    labels={[`-${infraTimeframe}`, 'Midpoint', 'Current']}
                  />
                </div>
              </div>

              {/* Storage Volumes & Windows Services */}
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
                <div className="lg:col-span-4 bg-white p-5 rounded-lg border border-slate-200 space-y-4">
                  <h3 className="text-sm font-bold text-slate-900">Logical Disk Volumes</h3>
                  <div className="p-3.5 rounded-md bg-slate-50 border border-slate-200 space-y-2">
                    <div className="flex justify-between text-xs font-semibold">
                      <span>Local Disk (C:) — OS & Lab</span>
                      <span className="font-mono">48.4%</span>
                    </div>
                    <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden">
                      <div className="bg-blue-600 h-full" style={{ width: '48.4%' }} />
                    </div>
                    <div className="flex justify-between text-[11px] font-mono text-slate-500">
                      <span>248 GB Used</span>
                      <span>264 GB Free of 512 GB</span>
                    </div>
                  </div>

                  <div className="p-3.5 rounded-md bg-slate-50 border border-slate-200 space-y-2">
                    <div className="flex justify-between text-xs font-semibold">
                      <span>Data Volume (D:) — Logs & Traces</span>
                      <span className="font-mono">22.0%</span>
                    </div>
                    <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden">
                      <div className="bg-emerald-600 h-full" style={{ width: '22%' }} />
                    </div>
                    <div className="flex justify-between text-[11px] font-mono text-slate-500">
                      <span>220 GB Used</span>
                      <span>780 GB Free of 1.0 TB</span>
                    </div>
                  </div>
                </div>

                <div className="lg:col-span-8 bg-white p-5 rounded-lg border border-slate-200 space-y-3">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                    <h3 className="text-sm font-bold text-slate-900">Windows Services Monitor</h3>
                    <div className="relative">
                      <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2" />
                      <input
                        type="text"
                        value={serviceFilter}
                        onChange={(e) => setServiceFilter(e.target.value)}
                        placeholder="Filter services..."
                        className="pl-8 pr-3 py-1 text-xs border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                      />
                    </div>
                  </div>
                  <div className="overflow-x-auto border border-slate-200 rounded-md">
                    <table className="w-full text-left border-collapse text-xs">
                      <thead>
                        <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                          <th className="py-2.5 px-3">Display Name</th>
                          <th className="py-2.5 px-3">Startup</th>
                          <th className="py-2.5 px-3">PID</th>
                          <th className="py-2.5 px-3">CPU</th>
                          <th className="py-2.5 px-3">Memory</th>
                          <th className="py-2.5 px-3 text-right">Status</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {WINDOWS_SERVICES.filter(
                          (s) =>
                            s.displayName.toLowerCase().includes(serviceFilter.toLowerCase()) ||
                            s.name.toLowerCase().includes(serviceFilter.toLowerCase())
                        ).map((srv) => (
                          <tr key={srv.name} className="hover:bg-slate-50">
                            <td className="py-2.5 px-3 font-medium text-slate-800">
                              {srv.displayName}
                              <span className="block font-mono text-[10px] text-slate-400">{srv.name}</span>
                            </td>
                            <td className="py-2.5 px-3 text-slate-600">{srv.startup}</td>
                            <td className="py-2.5 px-3 font-mono text-slate-600">{srv.pid || '—'}</td>
                            <td className="py-2.5 px-3 font-mono text-slate-600">{srv.cpu}</td>
                            <td className="py-2.5 px-3 font-mono text-slate-600">{srv.mem}</td>
                            <td className="py-2.5 px-3 text-right">
                              <StatusPill status={srv.status} />
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 3: SAP ENVIRONMENT SIMULATOR
          ================================================================ */}
          {activePage === 'simulator' && (
            <div className="space-y-6">
              <SectionHeader
                title="SAP Environment Simulator"
                subtitle="Simulated SAP S/4HANA 2023 landscape topology, instance states, HANA database metrics, and fault injection."
                sourceType="simulated"
              />

              {/* Prominent Simulation Control Banner */}
              <div className="bg-amber-50 border border-amber-300 rounded-lg p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                <div className="flex items-start gap-3">
                  <ShieldAlert className="w-5 h-5 text-amber-700 shrink-0 mt-0.5" />
                  <div>
                    <div className="text-xs font-bold uppercase tracking-wider text-amber-900">
                      SIMULATED SAP LANDSCAPE ACTIVE — NO LIVE SAP SERVER CONNECTED
                    </div>
                    <p className="text-xs text-amber-800 mt-1">
                      Select an operational load or failure scenario below to dynamically update simulated Basis metrics across Overview, Work Processes, Jobs, and RFC views.
                    </p>
                  </div>
                </div>
                <div className="flex flex-wrap gap-2 shrink-0">
                  {Object.values(SIMULATION_SCENARIOS).map((sc) => (
                    <button
                      key={sc.id}
                      onClick={() => {
                        setSimScenarioKey(sc.id);
                        triggerToast(`Switched SAP Simulator to: ${sc.name}`);
                      }}
                      className={`px-3 py-1.5 rounded-md text-xs font-semibold border transition-colors ${
                        simScenarioKey === sc.id
                          ? 'bg-slate-900 text-white border-slate-900'
                          : 'bg-white text-slate-700 border-amber-300 hover:bg-amber-100/60'
                      }`}
                    >
                      {sc.name}
                    </button>
                  ))}
                </div>
              </div>

              {/* System Landscape Overview Cards */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
                <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-slate-500 uppercase">SAP System Identity</span>
                    <DataSourceBadge type="simulated" compact />
                  </div>
                  <div className="space-y-2 text-xs">
                    <div className="flex justify-between py-1 border-b border-slate-100">
                      <span className="text-slate-500">System ID (SID)</span>
                      <span className="font-mono font-bold text-slate-900">S4H (Client 100)</span>
                    </div>
                    <div className="flex justify-between py-1 border-b border-slate-100">
                      <span className="text-slate-500">Product Version</span>
                      <span className="font-semibold text-slate-800">SAP S/4HANA 2023 FPS01</span>
                    </div>
                    <div className="flex justify-between py-1 border-b border-slate-100">
                      <span className="text-slate-500">SAP Kernel Release</span>
                      <span className="font-mono text-slate-800">793 Patch Level 100</span>
                    </div>
                    <div className="flex justify-between py-1">
                      <span className="text-slate-500">Avg Dialog Response</span>
                      <span className="font-mono font-bold text-blue-600">{simScenario.dialogResponseMs} ms</span>
                    </div>
                  </div>
                </div>

                <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-slate-500 uppercase">Application Instances</span>
                    <StatusPill status={simScenario.instanceStatus} />
                  </div>
                  <div className="space-y-2.5 text-xs">
                    <div className="p-2.5 rounded bg-slate-50 border border-slate-200 flex items-center justify-between">
                      <div>
                        <div className="font-mono font-bold text-slate-800">ASCS00 (Central Services)</div>
                        <div className="text-[11px] text-slate-500">Message Server + Enqueue Server</div>
                      </div>
                      <StatusPill status="Running" />
                    </div>
                    <div className="p-2.5 rounded bg-slate-50 border border-slate-200 flex items-center justify-between">
                      <div>
                        <div className="font-mono font-bold text-slate-800">PAS D00 (s4h-app01)</div>
                        <div className="text-[11px] text-slate-500">Dispatcher + 24 Work Processes + ICM</div>
                      </div>
                      <StatusPill status={simScenario.instanceStatus} />
                    </div>
                  </div>
                </div>

                <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-slate-500 uppercase">SAP HANA Database (S4HDB)</span>
                    <Database className="w-4 h-4 text-blue-600" />
                  </div>
                  <div className="text-xs space-y-2">
                    <div className="flex justify-between">
                      <span className="text-slate-500">HANA Revision</span>
                      <span className="font-mono text-slate-800">2.00.073.00 (SPS07)</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-slate-500">Allocated Memory</span>
                      <span className="font-mono font-bold text-slate-900">
                        {simScenario.hanaMemUsedGB} / {simScenario.hanaMemTotalGB} GB
                      </span>
                    </div>
                    <div className="w-full bg-slate-100 h-2 rounded-full overflow-hidden">
                      <div
                        className="bg-blue-600 h-full transition-all"
                        style={{ width: `${(simScenario.hanaMemUsedGB / simScenario.hanaMemTotalGB) * 100}%` }}
                      />
                    </div>
                    <div className="flex justify-between pt-1">
                      <span className="text-slate-500">Last Log Backup</span>
                      <span className="font-mono text-emerald-700">12 mins ago (OK)</span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Installed SAP Software Components Table */}
              <div className="bg-white rounded-lg border border-slate-200 p-5">
                <div className="flex items-center justify-between mb-3">
                  <h3 className="text-sm font-bold text-slate-900">Installed SAP Software Components (SPAM / SAINT Simulation)</h3>
                  <DataSourceBadge type="simulated" compact />
                </div>
                <div className="overflow-x-auto border border-slate-200 rounded-md">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                        <th className="py-2.5 px-3">Component</th>
                        <th className="py-2.5 px-3">Release</th>
                        <th className="py-2.5 px-3">SP-Level</th>
                        <th className="py-2.5 px-3">Support Package</th>
                        <th className="py-2.5 px-3">Description</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100 font-mono">
                      <tr>
                        <td className="py-2 px-3 font-bold text-slate-800">SAP_BASIS</td>
                        <td className="py-2 px-3">758</td>
                        <td className="py-2 px-3">0001</td>
                        <td className="py-2 px-3">SAPK-75801INSAPBASIS</td>
                        <td className="py-2 px-3 font-sans text-slate-600">SAP Basis Component</td>
                      </tr>
                      <tr>
                        <td className="py-2 px-3 font-bold text-slate-800">SAP_ABA</td>
                        <td className="py-2 px-3">75I</td>
                        <td className="py-2 px-3">0001</td>
                        <td className="py-2 px-3">SAPK-75I01INSAPABA</td>
                        <td className="py-2 px-3 font-sans text-slate-600">Cross-Application Component</td>
                      </tr>
                      <tr>
                        <td className="py-2 px-3 font-bold text-slate-800">S4CORE</td>
                        <td className="py-2 px-3">108</td>
                        <td className="py-2 px-3">0001</td>
                        <td className="py-2 px-3">SAPK-10801INS4CORE</td>
                        <td className="py-2 px-3 font-sans text-slate-600">S/4HANA Core Enterprise</td>
                      </tr>
                      <tr>
                        <td className="py-2 px-3 font-bold text-slate-800">SAP_GWFND</td>
                        <td className="py-2 px-3">758</td>
                        <td className="py-2 px-3">0001</td>
                        <td className="py-2 px-3">SAPK-75801INSAPGWFND</td>
                        <td className="py-2 px-3 font-sans text-slate-600">SAP Gateway Foundation (Fiori OData)</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 4: WORK PROCESS MONITOR (SM50 SIMULATION)
          ================================================================ */}
          {activePage === 'work-processes' && (
            <div className="space-y-6">
              <SectionHeader
                title="Work Process Monitor (T-Code: SM50)"
                subtitle="Simulated ABAP dispatcher work process table covering DIA, BTC, UPD, and SPO tasks."
                sourceType="simulated"
                rightSlot={
                  <button
                    onClick={() => triggerToast('Refreshed simulated SM50 work process table')}
                    className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
                  >
                    <RefreshCw className="w-3.5 h-3.5" />
                    Refresh Table
                  </button>
                }
              />

              {/* Process Type Summary Cards */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                {[
                  { type: 'DIA', label: 'Dialog Processes', active: 4, total: 6, note: '1 in PRIV mode' },
                  { type: 'BTC', label: 'Background Processes', active: 2, total: 3, note: 'Batch processing' },
                  { type: 'UPD', label: 'Update Processes', active: 1, total: 2, note: 'V1/V2 DB commits' },
                  { type: 'SPO', label: 'Spool Processes', active: 1, total: 1, note: 'Print/PDF output' },
                ].map((item) => (
                  <div
                    key={item.type}
                    onClick={() => setWpTypeFilter(wpTypeFilter === item.type ? 'ALL' : item.type)}
                    className={`p-4 rounded-lg border cursor-pointer transition-all ${
                      wpTypeFilter === item.type
                        ? 'bg-blue-50/70 border-blue-500 ring-1 ring-blue-500'
                        : 'bg-white border-slate-200 hover:border-slate-300'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-mono text-xs font-bold px-2 py-0.5 rounded bg-slate-900 text-white">
                        {item.type}
                      </span>
                      <span className="font-mono text-sm font-bold text-slate-900">
                        {item.active} / {item.total}
                      </span>
                    </div>
                    <div className="text-xs font-semibold text-slate-800 mt-2">{item.label}</div>
                    <div className="text-[11px] text-slate-500 mt-0.5">{item.note}</div>
                  </div>
                ))}
              </div>

              {/* Filter Bar */}
              <div className="bg-white p-4 rounded-lg border border-slate-200 flex flex-wrap items-center justify-between gap-3">
                <div className="flex flex-wrap items-center gap-1.5">
                  <span className="text-xs font-semibold text-slate-500 mr-1">Type:</span>
                  {['ALL', 'DIA', 'BTC', 'UPD', 'SPO'].map((t) => (
                    <button
                      key={t}
                      onClick={() => setWpTypeFilter(t)}
                      className={`px-2.5 py-1 rounded text-xs font-mono font-semibold ${
                        wpTypeFilter === t ? 'bg-blue-600 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                      }`}
                    >
                      {t}
                    </button>
                  ))}
                </div>

                <div className="flex flex-wrap items-center gap-1.5">
                  <span className="text-xs font-semibold text-slate-500 mr-1">Status:</span>
                  {['ALL', 'RUNNING', 'WAITING', 'PRIV'].map((st) => (
                    <button
                      key={st}
                      onClick={() => setWpStatusFilter(st)}
                      className={`px-2.5 py-1 rounded text-xs font-semibold ${
                        wpStatusFilter === st ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                      }`}
                    >
                      {st}
                    </button>
                  ))}
                </div>
              </div>

              {/* Work Processes Table */}
              <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                        <th className="py-2.5 px-3">WP</th>
                        <th className="py-2.5 px-3">Type</th>
                        <th className="py-2.5 px-3">OS PID</th>
                        <th className="py-2.5 px-3">Status</th>
                        <th className="py-2.5 px-3">Runtime</th>
                        <th className="py-2.5 px-3">CPU</th>
                        <th className="py-2.5 px-3">Client / User</th>
                        <th className="py-2.5 px-3">Program</th>
                        <th className="py-2.5 px-3">Current Action / DB Table</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100 font-mono">
                      {filteredWPs.map((wp) => (
                        <tr key={wp.wpNo} className={wp.status === 'Priv' ? 'bg-amber-50/50' : 'hover:bg-slate-50'}>
                          <td className="py-2.5 px-3 font-bold text-slate-900">{wp.wpNo}</td>
                          <td className="py-2.5 px-3">
                            <span className="px-1.5 py-0.5 rounded bg-slate-100 text-slate-800 font-bold">{wp.type}</span>
                          </td>
                          <td className="py-2.5 px-3 text-slate-600">{wp.pid}</td>
                          <td className="py-2.5 px-3 font-sans">
                            <StatusPill status={wp.status} />
                          </td>
                          <td className="py-2.5 px-3 text-slate-700">{wp.runtime}</td>
                          <td className="py-2.5 px-3 text-slate-700">{wp.cpu}</td>
                          <td className="py-2.5 px-3 text-slate-700">
                            {wp.user ? `${wp.client} / ${wp.user}` : '—'}
                          </td>
                          <td className="py-2.5 px-3 text-blue-700 font-semibold">{wp.program || '—'}</td>
                          <td className="py-2.5 px-3 font-sans text-slate-600">{wp.action || 'Idle in dispatcher queue'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 5: BACKGROUND JOBS (SM37 SIMULATION)
          ================================================================ */}
          {activePage === 'background-jobs' && (
            <div className="space-y-6">
              <SectionHeader
                title="Background Jobs Monitor (T-Code: SM37)"
                subtitle="Simulated SAP batch job execution history, active batch runners, and failure triage."
                sourceType="simulated"
              />

              {/* Status Filter Pills */}
              <div className="flex flex-wrap items-center gap-2">
                {[
                  { id: 'ALL', label: `All Jobs (${BACKGROUND_JOBS_DATA.length})` },
                  { id: 'RUNNING', label: 'Running (1)' },
                  { id: 'SUCCESSFUL', label: 'Successful (3)' },
                  { id: 'FAILED', label: 'Failed (2)' },
                ].map((tab) => (
                  <button
                    key={tab.id}
                    onClick={() => setJobStatusFilter(tab.id)}
                    className={`px-3.5 py-1.5 rounded-md text-xs font-semibold border transition-colors ${
                      jobStatusFilter === tab.id
                        ? 'bg-blue-600 text-white border-blue-600'
                        : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'
                    }`}
                  >
                    {tab.label}
                  </button>
                ))}
              </div>

              {/* Jobs Table */}
              <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                        <th className="py-2.5 px-3">Job Name</th>
                        <th className="py-2.5 px-3">Job ID</th>
                        <th className="py-2.5 px-3">Start Time</th>
                        <th className="py-2.5 px-3">End Time</th>
                        <th className="py-2.5 px-3">Duration</th>
                        <th className="py-2.5 px-3">Initiator</th>
                        <th className="py-2.5 px-3">Status</th>
                        <th className="py-2.5 px-3 text-right">Actions</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {filteredJobs.map((job) => (
                        <tr key={job.id} className="hover:bg-slate-50">
                          <td className="py-3 px-3">
                            <div className="font-mono font-bold text-slate-900">{job.name}</div>
                            {job.errorSnippet && (
                              <div className="text-[11px] text-rose-600 mt-1 max-w-md">{job.errorSnippet}</div>
                            )}
                          </td>
                          <td className="py-3 px-3 font-mono text-slate-500">{job.id}</td>
                          <td className="py-3 px-3 font-mono text-slate-600">{job.startTime}</td>
                          <td className="py-3 px-3 font-mono text-slate-600">{job.endTime}</td>
                          <td className="py-3 px-3 font-mono text-slate-700">{job.duration}</td>
                          <td className="py-3 px-3 font-mono text-slate-600">{job.user}</td>
                          <td className="py-3 px-3">
                            <StatusPill status={job.status} />
                          </td>
                          <td className="py-3 px-3 text-right">
                            {job.status === 'Failed' ? (
                              <button
                                onClick={() => handleJumpToAi(job.errorSnippet)}
                                className="px-2.5 py-1 rounded bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-[11px] font-semibold inline-flex items-center gap-1"
                              >
                                <Sparkles className="w-3 h-3" />
                                AI Root Cause
                              </button>
                            ) : (
                              <button
                                onClick={() => triggerToast(`Viewing simulated spool & job log for ${job.name}`)}
                                className="px-2.5 py-1 rounded bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold"
                              >
                                Job Log
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 6: RFC CONNECTIONS (SM59 SIMULATION)
          ================================================================ */}
          {activePage === 'rfc-connections' && (
            <div className="space-y-6">
              <SectionHeader
                title="RFC Connections Monitor (T-Code: SM59)"
                subtitle="Simulated ABAP, HTTP, and TCP/IP Remote Function Call destinations and gateway latency checks."
                sourceType="simulated"
              />

              <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                        <th className="py-2.5 px-3">RFC Destination Name</th>
                        <th className="py-2.5 px-3">Connection Type</th>
                        <th className="py-2.5 px-3">Target Host / Gateway</th>
                        <th className="py-2.5 px-3">Latency</th>
                        <th className="py-2.5 px-3">Last Checked</th>
                        <th className="py-2.5 px-3">Status</th>
                        <th className="py-2.5 px-3 text-right">Diagnostics</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {rfcList.map((rfc) => (
                        <tr key={rfc.name} className="hover:bg-slate-50">
                          <td className="py-3 px-3">
                            <div className="font-mono font-bold text-slate-900">{rfc.name}</div>
                            <div className="text-[11px] text-slate-500 mt-0.5">{rfc.details}</div>
                          </td>
                          <td className="py-3 px-3 font-mono text-slate-700">{rfc.type}</td>
                          <td className="py-3 px-3 font-mono text-slate-600">{rfc.destination}</td>
                          <td className="py-3 px-3 font-mono font-semibold text-slate-800">{rfc.latency}</td>
                          <td className="py-3 px-3 text-slate-500">{rfc.lastChecked}</td>
                          <td className="py-3 px-3">
                            <StatusPill status={rfc.status} />
                          </td>
                          <td className="py-3 px-3 text-right space-x-2">
                            <button
                              onClick={() => handleTestRfc(rfc.name)}
                              disabled={testingRfc === rfc.name}
                              className="px-2.5 py-1 rounded bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-[11px] font-semibold inline-flex items-center gap-1"
                            >
                              <RefreshCw className={`w-3 h-3 ${testingRfc === rfc.name ? 'animate-spin text-blue-600' : ''}`} />
                              {testingRfc === rfc.name ? 'Testing...' : 'Test Connection'}
                            </button>
                            {rfc.status === 'Failed' && (
                              <button
                                onClick={() => handleJumpToAi('RFC_COMMUNICATION_FAILURE')}
                                className="px-2.5 py-1 rounded bg-blue-600 hover:bg-blue-700 text-white text-[11px] font-semibold"
                              >
                                AI Fix
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 7: SAP LOG ANALYZER
          ================================================================ */}
          {activePage === 'log-analyzer' && (
            <div className="space-y-6">
              <SectionHeader
                title="SAP Log Analyzer"
                subtitle="Upload SAP developer traces (dev_w*), SM21 system logs, or ST22 dumps to parse anomalies and escalate to AI."
                sourceType="simulated"
              />

              {/* Upload Dropzone + Quick Sample Presets */}
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
                <div className="lg:col-span-5 bg-white p-5 rounded-lg border-2 border-dashed border-slate-300 flex flex-col items-center justify-center text-center">
                  <div className="w-10 h-10 rounded-full bg-blue-50 text-blue-600 flex items-center justify-center mb-2.5">
                    <Upload className="w-5 h-5" />
                  </div>
                  <div className="text-sm font-bold text-slate-800">Upload SAP Trace or Log File</div>
                  <p className="text-xs text-slate-500 mt-1 max-w-xs">
                    Supports <span className="font-mono">dev_w*</span>, <span className="font-mono">dev_rd</span>,{' '}
                    <span className="font-mono">SM21</span> exports, and <span className="font-mono">ST22</span> dumps (.txt, .log)
                  </p>
                  <button
                    onClick={() => triggerToast('Simulated file picker: Select a sample trace preset on the right')}
                    className="mt-3 px-3.5 py-1.5 rounded-md bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold"
                  >
                    Browse Local File
                  </button>
                </div>

                <div className="lg:col-span-7 bg-white p-5 rounded-lg border border-slate-200 flex flex-col justify-between">
                  <div>
                    <div className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
                      Simulated Lab Log Presets (Click to Load)
                    </div>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      <button
                        onClick={() => setSelectedPreset('dev_w0')}
                        className={`p-3 rounded-md border text-left transition-all ${
                          selectedPreset === 'dev_w0'
                            ? 'bg-blue-50/70 border-blue-500 ring-1 ring-blue-500'
                            : 'bg-slate-50 border-slate-200 hover:bg-slate-100'
                        }`}
                      >
                        <div className="font-mono text-xs font-bold text-slate-900">dev_w0 (Work Process Trace)</div>
                        <div className="text-[11px] text-slate-500 mt-1">Contains TSV_TNEW dump & HANA SQL 129</div>
                      </button>

                      <button
                        onClick={() => setSelectedPreset('sm21_sys')}
                        className={`p-3 rounded-md border text-left transition-all ${
                          selectedPreset === 'sm21_sys'
                            ? 'bg-blue-50/70 border-blue-500 ring-1 ring-blue-500'
                            : 'bg-slate-50 border-slate-200 hover:bg-slate-100'
                        }`}
                      >
                        <div className="font-mono text-xs font-bold text-slate-900">SM21_System_Log_Export.log</div>
                        <div className="text-[11px] text-slate-500 mt-1">Contains CPIC 020 RFC timeout & BKPF lock</div>
                      </button>
                    </div>
                  </div>

                  {/* Summary Counters */}
                  <div className="grid grid-cols-4 gap-2 pt-4 mt-4 border-t border-slate-100 text-center">
                    <div className="p-2 rounded bg-rose-50 border border-rose-200">
                      <div className="text-base font-bold font-mono text-rose-700">
                        {LOG_PRESETS[selectedPreset].entries.filter((e) => e.severity === 'CRITICAL').length}
                      </div>
                      <div className="text-[10px] font-semibold text-rose-800">CRITICAL</div>
                    </div>
                    <div className="p-2 rounded bg-orange-50 border border-orange-200">
                      <div className="text-base font-bold font-mono text-orange-700">
                        {LOG_PRESETS[selectedPreset].entries.filter((e) => e.severity === 'ERROR').length}
                      </div>
                      <div className="text-[10px] font-semibold text-orange-800">ERRORS</div>
                    </div>
                    <div className="p-2 rounded bg-amber-50 border border-amber-200">
                      <div className="text-base font-bold font-mono text-amber-700">
                        {LOG_PRESETS[selectedPreset].entries.filter((e) => e.severity === 'WARNING').length}
                      </div>
                      <div className="text-[10px] font-semibold text-amber-800">WARNINGS</div>
                    </div>
                    <div className="p-2 rounded bg-sky-50 border border-sky-200">
                      <div className="text-base font-bold font-mono text-sky-700">
                        {LOG_PRESETS[selectedPreset].entries.filter((e) => e.severity === 'INFO').length}
                      </div>
                      <div className="text-[10px] font-semibold text-sky-800">INFO</div>
                    </div>
                  </div>
                </div>
              </div>

              {/* Filter & Log Entries Table */}
              <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div className="flex flex-wrap items-center gap-1.5">
                    {['ALL', 'CRITICAL', 'ERROR', 'WARNING', 'INFO'].map((sev) => (
                      <button
                        key={sev}
                        onClick={() => setLogSeverityFilter(sev)}
                        className={`px-2.5 py-1 rounded text-xs font-semibold ${
                          logSeverityFilter === sev
                            ? 'bg-slate-900 text-white'
                            : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                        }`}
                      >
                        {sev}
                      </button>
                    ))}
                  </div>
                  <div className="relative w-full sm:w-64">
                    <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2" />
                    <input
                      type="text"
                      value={logSearch}
                      onChange={(e) => setLogSearch(e.target.value)}
                      placeholder="Search trace message or component..."
                      className="w-full pl-8 pr-3 py-1 text-xs border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
                    />
                  </div>
                </div>

                <div className="overflow-x-auto border border-slate-200 rounded-md">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                        <th className="py-2.5 px-3">Timestamp</th>
                        <th className="py-2.5 px-3">Component</th>
                        <th className="py-2.5 px-3">Severity</th>
                        <th className="py-2.5 px-3">Log Trace Message</th>
                        <th className="py-2.5 px-3 text-right">AI Assist</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {currentLogEntries.map((entry) => (
                        <tr key={entry.id} className="hover:bg-slate-50">
                          <td className="py-2.5 px-3 font-mono text-slate-500 whitespace-nowrap">{entry.time}</td>
                          <td className="py-2.5 px-3 font-mono font-bold text-slate-700">{entry.component}</td>
                          <td className="py-2.5 px-3">
                            <StatusPill status={entry.severity} />
                          </td>
                          <td className="py-2.5 px-3 font-mono text-slate-800">{entry.message}</td>
                          <td className="py-2.5 px-3 text-right whitespace-nowrap">
                            {['CRITICAL', 'ERROR', 'WARNING'].includes(entry.severity) && (
                              <button
                                onClick={() => handleJumpToAi(entry.message)}
                                className="px-2.5 py-1 rounded bg-blue-600 hover:bg-blue-700 text-white text-[11px] font-semibold inline-flex items-center gap-1"
                              >
                                <Sparkles className="w-3 h-3" />
                                Troubleshoot
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 8: AI TROUBLESHOOTING
          ================================================================ */}
          {activePage === 'ai-troubleshooting' && (
            <div className="space-y-6">
              <SectionHeader
                title="AI Troubleshooting Assistant"
                subtitle="Structured Basis root-cause reasoning, remediation runbooks, and T-code recommendations (Wireframe Mock)."
                sourceType="simulated"
              />

              {/* Error Input & Preset Selector */}
              <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-2">
                  <label className="text-xs font-bold uppercase tracking-wider text-slate-700">
                    SAP Error Signature, Short Dump, or Log Trace Snippet
                  </label>
                  <div className="flex flex-wrap items-center gap-1.5">
                    <span className="text-[11px] text-slate-500">Load sample error:</span>
                    {AI_KNOWLEDGE_BASE.map((kb) => (
                      <button
                        key={kb.key}
                        onClick={() => {
                          setSelectedAiCaseKey(kb.key);
                          setAiQuery(kb.key);
                        }}
                        className={`px-2 py-0.5 rounded font-mono text-[11px] border ${
                          selectedAiCaseKey === kb.key
                            ? 'bg-blue-50 border-blue-400 text-blue-700 font-semibold'
                            : 'bg-slate-50 border-slate-200 text-slate-600 hover:bg-slate-100'
                        }`}
                      >
                        {kb.key}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="flex flex-col sm:flex-row gap-3">
                  <textarea
                    rows={2}
                    value={aiQuery}
                    onChange={(e) => setAiQuery(e.target.value)}
                    className="flex-1 rounded-md border border-slate-300 p-3 font-mono text-xs text-slate-900 focus:outline-none focus:ring-2 focus:ring-blue-500"
                    placeholder="Paste ABAP runtime error, ST22 header, or SM21 message..."
                  />
                  <button
                    onClick={() => triggerToast('Simulated AI diagnostic analysis refreshed')}
                    className="px-5 py-2.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center justify-center gap-2 shrink-0"
                  >
                    <Sparkles className="w-4 h-4" />
                    Analyze Incident
                  </button>
                </div>
              </div>

              {/* Structured AI Diagnostic Output */}
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
                <div className="lg:col-span-8 space-y-6">
                  {/* Explanation & Root Causes */}
                  <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
                    <div className="flex items-center justify-between border-b border-slate-100 pb-3">
                      <div className="flex items-center gap-2">
                        <Sparkles className="w-4 h-4 text-blue-600" />
                        <h3 className="text-sm font-bold text-slate-900">{activeAiCase.title}</h3>
                      </div>
                      <span className="text-[11px] font-mono px-2 py-0.5 rounded bg-purple-50 text-purple-700 border border-purple-200">
                        SIMULATED AI OUTPUT
                      </span>
                    </div>

                    <div>
                      <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                        Technical Explanation
                      </div>
                      <p className="text-xs text-slate-600 leading-relaxed">{activeAiCase.summary}</p>
                    </div>

                    <div>
                      <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                        Probable Root Causes (Ranked)
                      </div>
                      <div className="space-y-2">
                        {activeAiCase.rootCauses.map((rc, idx) => (
                          <div
                            key={idx}
                            className="p-3 rounded-md bg-slate-50 border border-slate-200 flex items-start justify-between gap-3"
                          >
                            <span className="text-xs text-slate-800">{rc.cause}</span>
                            <span className="font-mono text-[11px] font-bold px-2 py-0.5 rounded bg-blue-100 text-blue-800 shrink-0">
                              {rc.confidence} Match
                            </span>
                          </div>
                        ))}
                      </div>
                    </div>
                  </div>

                  {/* Step-by-Step Troubleshooting Runbook */}
                  <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
                    <div className="text-xs font-bold text-slate-700 uppercase tracking-wider">
                      Recommended Troubleshooting Steps
                    </div>
                    <ol className="space-y-2.5 text-xs text-slate-700">
                      {activeAiCase.steps.map((step, i) => (
                        <li key={i} className="flex items-start gap-3">
                          <span className="w-5 h-5 rounded-full bg-slate-900 text-white font-mono text-[11px] flex items-center justify-center shrink-0 mt-0.5">
                            {i + 1}
                          </span>
                          <span className="leading-relaxed">{step}</span>
                        </li>
                      ))}
                    </ol>
                  </div>
                </div>

                {/* Right Sidebar: Suggested SAP T-Codes & Quick Navigation */}
                <div className="lg:col-span-4 space-y-4">
                  <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
                    <div className="text-xs font-bold text-slate-700 uppercase tracking-wider">
                      Relevant SAP Transaction Codes
                    </div>
                    <p className="text-xs text-slate-500">
                      Recommended Basis transactions to verify and remediate this condition:
                    </p>
                    <div className="space-y-2">
                      {activeAiCase.tcodes.map((tc) => (
                        <div
                          key={tc.code}
                          className="p-3 rounded-md bg-slate-50 border border-slate-200 flex items-center justify-between"
                        >
                          <div>
                            <span className="font-mono text-xs font-bold text-blue-700">{tc.code}</span>
                            <div className="text-[11px] text-slate-600">{tc.desc}</div>
                          </div>
                          {tc.code === 'SM50' && (
                            <button
                              onClick={() => setActivePage('work-processes')}
                              className="text-[11px] text-blue-600 hover:underline font-semibold"
                            >
                              Open Sim →
                            </button>
                          )}
                          {tc.code === 'SM59' && (
                            <button
                              onClick={() => setActivePage('rfc-connections')}
                              className="text-[11px] text-blue-600 hover:underline font-semibold"
                            >
                              Open Sim →
                            </button>
                          )}
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 9: AUTOMATION CENTER
          ================================================================ */}
          {activePage === 'automation' && (
            <div className="space-y-6">
              <SectionHeader
                title="Automation Center"
                subtitle="Local host collection scripts and simulated SAP trace parsing playbooks."
                sourceType="hybrid"
              />

              <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                {scriptsState.map((scr) => (
                  <div key={scr.id} className="bg-white p-5 rounded-lg border border-slate-200 flex flex-col justify-between space-y-4">
                    <div>
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="font-mono text-[11px] font-bold text-slate-400">{scr.id}</span>
                            <DataSourceBadge type={scr.sourceType} compact />
                          </div>
                          <h3 className="text-sm font-bold text-slate-900 mt-1">{scr.name}</h3>
                        </div>
                        <StatusPill status={scr.status} />
                      </div>
                      <p className="text-xs text-slate-600 mt-2">{scr.description}</p>
                      <div className="mt-3 pt-3 border-t border-slate-100 grid grid-cols-2 gap-2 text-[11px] text-slate-500">
                        <div>
                          Target: <span className="font-mono text-slate-700">{scr.target}</span>
                        </div>
                        <div>
                          Last Run: <span className="font-mono text-slate-700">{scr.lastRun}</span>
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center justify-end gap-2 pt-2">
                      <button
                        onClick={() => setActiveLogModal(scr)}
                        className="px-3 py-1.5 rounded-md bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold flex items-center gap-1.5"
                      >
                        <Terminal className="w-3.5 h-3.5 text-slate-500" />
                        View Logs
                      </button>
                      <button
                        onClick={() => handleRunScript(scr)}
                        disabled={runningScriptId === scr.id}
                        className="px-3 py-1.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5"
                      >
                        <Play className="w-3.5 h-3.5" />
                        {runningScriptId === scr.id ? 'Executing...' : 'Run Script'}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 10: REPORTS
          ================================================================ */}
          {activePage === 'reports' && (
            <div className="space-y-6">
              <SectionHeader
                title="Operations & Health Reports"
                subtitle="Exportable infrastructure baselines, simulated SAP EarlyWatch summaries, and AI log digests."
                sourceType="hybrid"
                rightSlot={
                  <button
                    onClick={() => triggerToast('Generated new on-demand lab summary snapshot')}
                    className="px-3.5 py-1.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold"
                  >
                    + Generate Report
                  </button>
                }
              />

              {/* Category Filter */}
              <div className="flex flex-wrap gap-2">
                {['ALL', 'Infrastructure Health', 'SAP Simulation', 'Log Analysis'].map((cat) => (
                  <button
                    key={cat}
                    onClick={() => setReportCategory(cat)}
                    className={`px-3 py-1.5 rounded-md text-xs font-semibold border ${
                      reportCategory === cat
                        ? 'bg-slate-900 text-white border-slate-900'
                        : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'
                    }`}
                  >
                    {cat}
                  </button>
                ))}
              </div>

              <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                        <th className="py-2.5 px-3">Report ID</th>
                        <th className="py-2.5 px-3">Report Title</th>
                        <th className="py-2.5 px-3">Category</th>
                        <th className="py-2.5 px-3">Data Source</th>
                        <th className="py-2.5 px-3">Generated</th>
                        <th className="py-2.5 px-3 text-right">Export</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {REPORTS_LIST.filter((r) => reportCategory === 'ALL' || r.category === reportCategory).map((rep) => (
                        <tr key={rep.id} className="hover:bg-slate-50">
                          <td className="py-3 px-3 font-mono font-semibold text-slate-600">{rep.id}</td>
                          <td className="py-3 px-3 font-semibold text-slate-900">{rep.title}</td>
                          <td className="py-3 px-3 text-slate-600">{rep.category}</td>
                          <td className="py-3 px-3">
                            <DataSourceBadge type={rep.source} compact />
                          </td>
                          <td className="py-3 px-3 font-mono text-slate-500">{rep.date}</td>
                          <td className="py-3 px-3 text-right space-x-2">
                            <button
                              onClick={() => triggerToast(`Exporting ${rep.id}.pdf (Simulated Download)`)}
                              className="px-2.5 py-1 rounded bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-[11px] font-semibold inline-flex items-center gap-1"
                            >
                              <Download className="w-3 h-3" />
                              PDF
                            </button>
                            <button
                              onClick={() => triggerToast(`Exporting ${rep.id}.csv (Simulated Download)`)}
                              className="px-2.5 py-1 rounded bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-[11px] font-semibold"
                            >
                              CSV
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* ================================================================
              PAGE 11: SETTINGS
          ================================================================ */}
          {activePage === 'settings' && (
            <div className="space-y-6">
              <SectionHeader
                title="Platform & Lab Settings"
                subtitle="Configure local Windows collector preferences, SAP simulator defaults, and alert thresholds."
                sourceType="system"
              />

              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                {/* Local Environment Configuration */}
                <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
                  <div className="flex items-center justify-between border-b border-slate-100 pb-2.5">
                    <h3 className="text-sm font-bold text-slate-900">Local Windows Agent Configuration</h3>
                    <DataSourceBadge type="local" compact />
                  </div>
                  <div className="space-y-3 text-xs">
                    <div>
                      <label className="block font-semibold text-slate-700 mb-1">Local Lab Host Identifier</label>
                      <input
                        type="text"
                        defaultValue="WIN-LAB-NODE01"
                        className="w-full rounded-md border border-slate-300 px-3 py-1.5 font-mono text-slate-800"
                      />
                    </div>
                    <div>
                      <label className="block font-semibold text-slate-700 mb-1">Telemetry Polling Interval</label>
                      <select
                        value={pollingInterval}
                        onChange={(e) => setPollingInterval(e.target.value)}
                        className="w-full rounded-md border border-slate-300 px-3 py-1.5 text-slate-800"
                      >
                        <option value="5s">Every 5 seconds (High Resolution)</option>
                        <option value="10s">Every 10 seconds (Balanced Default)</option>
                        <option value="30s">Every 30 seconds (Low Overhead)</option>
                      </select>
                    </div>
                  </div>
                </div>

                {/* Alert Thresholds */}
                <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
                  <div className="flex items-center justify-between border-b border-slate-100 pb-2.5">
                    <h3 className="text-sm font-bold text-slate-900">Monitoring & Alert Thresholds</h3>
                    <Sliders className="w-4 h-4 text-slate-400" />
                  </div>
                  <div className="space-y-4 text-xs">
                    <div>
                      <div className="flex justify-between font-semibold text-slate-700 mb-1">
                        <span>Windows CPU Warning Threshold</span>
                        <span className="font-mono text-blue-600">{cpuWarnThreshold}%</span>
                      </div>
                      <input
                        type="range"
                        min="50"
                        max="95"
                        value={cpuWarnThreshold}
                        onChange={(e) => setCpuWarnThreshold(Number(e.target.value))}
                        className="w-full accent-blue-600"
                      />
                    </div>
                    <div>
                      <div className="flex justify-between font-semibold text-slate-700 mb-1">
                        <span>Windows RAM Warning Threshold</span>
                        <span className="font-mono text-blue-600">{ramWarnThreshold}%</span>
                      </div>
                      <input
                        type="range"
                        min="50"
                        max="95"
                        value={ramWarnThreshold}
                        onChange={(e) => setRamWarnThreshold(Number(e.target.value))}
                        className="w-full accent-blue-600"
                      />
                    </div>
                  </div>
                </div>
              </div>

              <div className="flex items-center justify-end gap-3">
                {settingsSaved && (
                  <span className="text-xs font-semibold text-emerald-700 flex items-center gap-1">
                    <CheckCircle2 className="w-4 h-4" /> Wireframe preferences updated
                  </span>
                )}
                <button
                  onClick={() => {
                    setSettingsSaved(true);
                    triggerToast('Local Lab preferences saved (UI Prototype)');
                    setTimeout(() => setSettingsSaved(false), 3000);
                  }}
                  className="px-4 py-2 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold"
                >
                  Save Configuration
                </button>
              </div>
            </div>
          )}
        </main>
      </div>

      {/* ====================================================================
          MODAL 1: SCRIPT EXECUTION LOG VIEWER
      ==================================================================== */}
      {activeLogModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 flex items-center justify-center p-4">
          <div className="bg-white rounded-lg border border-slate-200 max-w-2xl w-full shadow-xl overflow-hidden">
            <div className="px-4 py-3 bg-slate-900 text-white flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Terminal className="w-4 h-4 text-blue-400" />
                <span className="text-xs font-bold font-mono">{activeLogModal.id} — Execution Output</span>
              </div>
              <button onClick={() => setActiveLogModal(null)} className="text-slate-400 hover:text-white">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="p-4 space-y-3">
              <div className="flex items-center justify-between text-xs">
                <span className="font-semibold text-slate-800">{activeLogModal.name}</span>
                <DataSourceBadge type={activeLogModal.sourceType} compact />
              </div>
              <pre className="p-3.5 rounded-md bg-slate-950 text-emerald-400 font-mono text-xs overflow-x-auto leading-relaxed">
                {activeLogModal.sampleOutput}
              </pre>
            </div>
            <div className="px-4 py-2.5 bg-slate-50 border-t border-slate-200 flex justify-end">
              <button
                onClick={() => setActiveLogModal(null)}
                className="px-3.5 py-1.5 rounded bg-slate-900 text-white text-xs font-semibold"
              >
                Close Console
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ====================================================================
          MODAL 2: DESIGN SYSTEM & ARCHITECTURE SPECS DRAWER
      ==================================================================== */}
      {showDesignSpecs && (
        <div className="fixed inset-0 z-50 bg-slate-900/60 flex justify-end">
          <div className="bg-white w-full max-w-2xl h-full overflow-y-auto shadow-2xl border-l border-slate-200 flex flex-col">
            <div className="px-6 py-4 bg-slate-900 text-white flex items-center justify-between sticky top-0 z-10">
              <div>
                <h2 className="text-base font-bold">UI/UX Design System & Product Architecture</h2>
                <p className="text-xs text-slate-400">Phase 1 Wireframe Blueprint • SAP Basis Operations Platform</p>
              </div>
              <button onClick={() => setShowDesignSpecs(false)} className="p-1.5 text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-6 space-y-6 text-xs text-slate-700 leading-relaxed">
              {/* 1. Data Provenance Taxonomy */}
              <section className="space-y-2">
                <h3 className="text-sm font-bold text-slate-900 border-b border-slate-200 pb-1.5">
                  1. Data Provenance & Visual Distinction Rules
                </h3>
                <p>
                  Because this local lab combines real host telemetry with simulated SAP server metrics, every card, table, and header enforces strict visual badging:
                </p>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                  <div className="p-3 rounded-md bg-blue-50/50 border border-blue-200 space-y-1.5">
                    <DataSourceBadge type="local" />
                    <p className="text-[11px] text-slate-600">
                      Used for Windows CPU, RAM, Disk volumes, WMI counters, and local OS services. Styled with neutral slate borders and primary blue accents.
                    </p>
                  </div>
                  <div className="p-3 rounded-md bg-amber-50/50 border border-amber-300 space-y-1.5">
                    <DataSourceBadge type="simulated" />
                    <p className="text-[11px] text-slate-600">
                      Used for SAP Instances (ASCS/PAS), SM50 Work Processes, SM37 Jobs, SM59 RFCs, and HANA DB metrics. Highlighted with amber badges and explicit simulation banners.
                    </p>
                  </div>
                </div>
              </section>

              {/* 2. Color & Typography Tokens */}
              <section className="space-y-2">
                <h3 className="text-sm font-bold text-slate-900 border-b border-slate-200 pb-1.5">
                  2. Enterprise Color Palette & Typography
                </h3>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 font-mono text-[11px]">
                  <div className="p-2.5 rounded border border-slate-200">
                    <div className="w-full h-6 rounded bg-slate-900 mb-1.5" />
                    <div className="font-bold">Sidebar Navy</div>
                    <div className="text-slate-500">#0F172A</div>
                  </div>
                  <div className="p-2.5 rounded border border-slate-200">
                    <div className="w-full h-6 rounded bg-slate-50 border border-slate-200 mb-1.5" />
                    <div className="font-bold">Canvas Slate</div>
                    <div className="text-slate-500">#F8FAFC</div>
                  </div>
                  <div className="p-2.5 rounded border border-slate-200">
                    <div className="w-full h-6 rounded bg-blue-600 mb-1.5" />
                    <div className="font-bold">Primary Action</div>
                    <div className="text-slate-500">#2563EB</div>
                  </div>
                  <div className="p-2.5 rounded border border-slate-200">
                    <div className="w-full h-6 rounded bg-amber-500 mb-1.5" />
                    <div className="font-bold">Sim Indicator</div>
                    <div className="text-slate-500">#F59E0B</div>
                  </div>
                </div>
                <p className="pt-1 text-slate-600">
                  <strong>Typography:</strong> Clean geometric Sans-Serif for UI hierarchy paired with <code className="font-mono bg-slate-100 px-1 rounded">Monospace</code> for SAP T-codes (SM50, ST22), PIDs, timestamps, and ABAP trace logs.
                </p>
              </section>

              {/* 3. Information Architecture */}
              <section className="space-y-2">
                <h3 className="text-sm font-bold text-slate-900 border-b border-slate-200 pb-1.5">
                  3. Information Architecture & Cross-Page Flows
                </h3>
                <ul className="list-disc pl-4 space-y-1 text-slate-600">
                  <li><strong>Operations Group:</strong> Overview (Hybrid) → Infrastructure Monitoring (Local Host).</li>
                  <li><strong>SAP Landscape (Simulated):</strong> Simulator Control → Work Processes (SM50) → Background Jobs (SM37) → RFC Connections (SM59).</li>
                  <li><strong>Diagnostics & AI Workflow:</strong> One-click escalation from failed jobs, failed RFCs, or critical log trace rows directly into the AI Troubleshooting assistant with pre-filled context.</li>
                </ul>
              </section>
            </div>
          </div>
        </div>
      )}

      {/* ====================================================================
          NON-INTRUSIVE ACTION TOAST
      ==================================================================== */}
      {toastMessage && (
        <div className="fixed bottom-4 right-4 z-50 bg-slate-900 text-white px-4 py-2.5 rounded-lg shadow-lg border border-slate-700 text-xs font-medium flex items-center gap-2">
          <Check className="w-4 h-4 text-emerald-400 shrink-0" />
          <span>{toastMessage}</span>
        </div>
      )}
    </div>
  );
}