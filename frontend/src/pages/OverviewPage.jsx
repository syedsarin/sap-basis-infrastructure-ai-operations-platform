import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  AlertTriangle,
  ArrowUpRight,
  ChevronRight,
  FileText,
  Info,
  RefreshCw,
  Sparkles,
  XCircle,
} from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import KpiCard from "../components/common/KpiCard";
import LoadingState from "../components/common/LoadingState";
import MetricAreaChart from "../components/common/MetricAreaChart";
import StatusPill from "../components/common/StatusPill";
import { SIMULATION_SCENARIOS, SIMULATED_ALERTS } from "../data/sapPreviewData";

export default function OverviewPage({
  simScenarioKey,
  onChangeScenario,
  onDiagnoseError,
  pollingIntervalSeconds = 10,
  onAlertsUpdated,
}) {
  const navigate = useNavigate();
  const simScenario =
    SIMULATION_SCENARIOS[simScenarioKey] || SIMULATION_SCENARIOS.healthy;

  const [infra, setInfra] = useState(null);
  const [cpuSeries, setCpuSeries] = useState([]);
  const [memSeries, setMemSeries] = useState([]);
  const [services, setServices] = useState([]);
  const [sapOverview, setSapOverview] = useState(null);
  const [alerts, setAlerts] = useState(SIMULATED_ALERTS);
  const [initialLoading, setInitialLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [autoRefresh, setAutoRefresh] = useState(true);
  const [infraError, setInfraError] = useState("");

  const loadOverview = useCallback(
    async (isBackground = false) => {
      if (isBackground) {
        setRefreshing(true);
      } else {
        setInitialLoading(true);
      }
      setInfraError("");

      try {
        // Persist latest Windows snapshot first so CPU & RAM history graphs include it
        const infraRes = await platformApi.getInfraOverview();
        setInfra(infraRes);

        const [cpuRes, memRes, srvRes] = await Promise.all([
          platformApi.getInfraCpu("1H"),
          platformApi.getInfraMemory("1H"),
          platformApi.getInfraServices(""),
        ]);
        setCpuSeries(cpuRes?.history || []);
        setMemSeries(memRes?.history || []);
        setServices(srvRes?.services || []);
      } catch (err) {
        setInfra(null);
        setCpuSeries([]);
        setMemSeries([]);
        setServices([]);
        setInfraError(
          err.message || "Unable to fetch live Windows telemetry from backend."
        );
      }

      try {
        const sapRes = await platformApi.getSapOverview();
        setSapOverview(sapRes);
      } catch {
        setSapOverview(null);
      }

      try {
        const alertRes = await platformApi.getAlerts();
        if (Array.isArray(alertRes?.alerts)) {
          setAlerts(alertRes.alerts);
          onAlertsUpdated?.(alertRes.alerts);
        }
      } catch {
        setAlerts(SIMULATED_ALERTS);
      }

      setInitialLoading(false);
      setRefreshing(false);
    },
    [onAlertsUpdated]
  );

  useEffect(() => {
    loadOverview(false);
  }, [loadOverview]);

  useEffect(() => {
    if (!autoRefresh) return undefined;
    const ms = Math.max(5, Number(pollingIntervalSeconds) || 10) * 1000;
    const timer = setInterval(() => {
      loadOverview(true);
    }, ms);
    return () => clearInterval(timer);
  }, [autoRefresh, pollingIntervalSeconds, loadOverview]);

  const activeSap = sapOverview || simScenario;
  const cpuPct = infra ? `${infra.cpu_percent.toFixed(1)}%` : "-- %";
  const memUsed = infra ? `${infra.memory_used_gb.toFixed(1)} GB` : "-- GB";
  const memSub = infra
    ? `/ ${infra.memory_total_gb.toFixed(1)} GB (${infra.memory_percent.toFixed(1)}%)`
    : "Unavailable";
  const diskUsed = infra?.disk_primary
    ? `${infra.disk_primary.used_gb.toFixed(0)} GB`
    : "-- GB";
  const diskSub = infra?.disk_primary
    ? `/ ${infra.disk_primary.total_gb.toFixed(0)} GB (${infra.disk_primary.percent.toFixed(1)}%)`
    : "Unavailable";

  return (
    <div className="space-y-6">
      {/* A. Welcome Banner */}
      <div className="bg-white rounded-lg border border-slate-200 p-5 shadow-xs flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2.5">
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
              SAP Basis Operations Center
            </h1>
            <span className="px-2.5 py-0.5 rounded text-xs font-bold font-mono bg-blue-50 text-blue-700 border border-blue-200">
              LOCAL LAB
            </span>
            <DataSourceBadge type="hybrid" compact />
          </div>
          <p className="text-sm text-slate-500 mt-1">
            Monitor local Windows 11 infrastructure, simulate SAP S/4HANA Basis operations, analyze logs, and troubleshoot issues.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={() => setAutoRefresh((prev) => !prev)}
            className={`px-3 py-2 rounded-md border text-xs font-semibold flex items-center gap-1.5 ${
              autoRefresh
                ? "bg-emerald-50 border-emerald-200 text-emerald-700"
                : "bg-slate-50 border-slate-300 text-slate-600"
            }`}
            title="Toggle automatic telemetry polling"
          >
            <RefreshCw
              className={`w-3.5 h-3.5 ${refreshing ? "animate-spin" : ""}`}
            />
            {autoRefresh ? `Auto (${pollingIntervalSeconds}s)` : "Auto: Off"}
          </button>
          <button
            onClick={() => navigate("/log-analyzer")}
            className="px-3.5 py-2 rounded-md bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold flex items-center gap-1.5"
          >
            <FileText className="w-3.5 h-3.5 text-slate-500" />
            Analyze SAP Logs
          </button>
          <button
            onClick={() => navigate("/ai-troubleshooting")}
            className="px-3.5 py-2 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5 shadow-xs"
          >
            <Sparkles className="w-3.5 h-3.5" />
            AI Troubleshooter
          </button>
        </div>
      </div>

      {initialLoading && (
        <LoadingState label="Collecting live Windows 11 telemetry & SAP simulator status..." />
      )}

      {infraError && (
        <ErrorBanner
          title="Unable to reach Windows Monitoring API"
          message={infraError}
          onRetry={() => loadOverview(false)}
        />
      )}

      {/* B. Summary Cards (4 KPIs clearly distinguishing REAL WINDOWS DATA vs SIMULATED DATA) */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <KpiCard
          label="Windows CPU Usage"
          sourceType="local"
          value={cpuPct}
          subValue={
            infra
              ? `${infra.cpu_cores_physical}C / ${infra.cpu_cores_logical}T`
              : "Unavailable"
          }
          subValueClass={infra ? "text-emerald-600 font-medium" : "text-slate-400"}
          progressPercent={infra ? infra.cpu_percent : 0}
          footer={
            infra
              ? `Host: ${infra.hostname} • Uptime ${infra.uptime_formatted}`
              : "Source: GET /api/infrastructure/overview"
          }
        />

        <KpiCard
          label="Windows Memory Usage"
          sourceType="local"
          value={memUsed}
          subValue={memSub}
          progressPercent={infra ? infra.memory_percent : 0}
          footer={
            infra
              ? `${infra.memory_available_gb.toFixed(1)} GB Available`
              : "Source: GET /api/infrastructure/memory"
          }
        />

        <KpiCard
          label="Windows Disk Usage"
          sourceType="local"
          value={diskUsed}
          subValue={diskSub}
          progressPercent={infra?.disk_primary ? infra.disk_primary.percent : 0}
          footer={
            infra?.disk_primary
              ? `${infra.disk_primary.mount} (${infra.disk_primary.free_gb.toFixed(1)} GB Free)`
              : "Source: GET /api/infrastructure/disk"
          }
        />

        <div className="bg-white rounded-lg border border-amber-300/80 p-4 shadow-xs relative">
          <div className="flex items-center justify-between gap-2 mb-2">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              SAP Simulator Status
            </span>
            <DataSourceBadge type="simulated" compact />
          </div>
          <div className="flex items-center justify-between mt-2">
            <div className="text-xl font-bold text-slate-900 font-mono">
              SID: S4H
            </div>
            <StatusPill status={activeSap.instanceStatus} />
          </div>
          <div className="text-xs text-slate-600 mt-3 truncate">
            Profile: <span className="font-semibold">{activeSap.name}</span>
          </div>
          <button
            onClick={() => navigate("/simulator")}
            className="text-[11px] text-blue-600 hover:underline font-medium mt-1 inline-flex items-center gap-0.5"
          >
            Configure simulation scenario <ChevronRight className="w-3 h-3" />
          </button>
        </div>
      </div>

      {/* C & D: Infrastructure Health (REAL WINDOWS DATA) vs SAP Environment Health (SIMULATED DATA) */}
      <div className="grid grid-cols-1 xl:grid-cols-12 gap-6">
        <div className="xl:col-span-7 bg-white rounded-lg border border-slate-200 p-5 shadow-xs space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-bold text-slate-900">
                  Infrastructure Health
                </h2>
                <DataSourceBadge type="local" />
              </div>
              <p className="text-xs text-slate-500 mt-0.5">
                Live local Windows 11 telemetry &amp; OS service status via OSHI
              </p>
            </div>
            <button
              onClick={() => navigate("/infrastructure")}
              className="text-xs font-semibold text-blue-600 hover:text-blue-700 flex items-center gap-1"
            >
              Host Details <ArrowUpRight className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="p-3 rounded-md bg-slate-50 border border-slate-200/80">
              <div className="flex justify-between items-center mb-1">
                <span className="text-xs font-semibold text-slate-700">
                  CPU Load
                </span>
                <span className="text-xs font-mono font-bold text-blue-600">
                  {cpuPct}
                </span>
              </div>
              <MetricAreaChart
                data={cpuSeries}
                color="#2563EB"
                height={96}
                emptyText="No CPU history yet"
              />
            </div>

            <div className="p-3 rounded-md bg-slate-50 border border-slate-200/80">
              <div className="flex justify-between items-center mb-1">
                <span className="text-xs font-semibold text-slate-700">
                  Memory Usage
                </span>
                <span className="text-xs font-mono font-bold text-indigo-600">
                  {infra ? `${infra.memory_percent.toFixed(1)}%` : "-- %"}
                </span>
              </div>
              <MetricAreaChart
                data={memSeries}
                color="#4F46E5"
                height={96}
                emptyText="No RAM history yet"
              />
            </div>

            <div className="p-3 rounded-md bg-slate-50 border border-slate-200/80">
              <div className="flex justify-between items-center mb-1">
                <span className="text-xs font-semibold text-slate-700">
                  Disk Capacity
                </span>
                <span className="text-xs font-mono font-bold text-emerald-600">
                  {infra?.disk_primary
                    ? `${infra.disk_primary.percent.toFixed(1)}%`
                    : "-- %"}
                </span>
              </div>
              <MetricAreaChart
                data={
                  infra?.disk_primary
                    ? [
                        {
                          label: infra.disk_primary.mount,
                          value: Number(infra.disk_primary.percent.toFixed(1)),
                        },
                        {
                          label: "Free",
                          value: Number(
                            (100 - infra.disk_primary.percent).toFixed(1)
                          ),
                        },
                      ]
                    : []
                }
                color="#059669"
                height={96}
                emptyText="No disk metrics yet"
              />
            </div>
          </div>

          {/* Windows Host Services Table */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-semibold text-slate-700">
                Windows Host Services (Top 4 Live)
              </span>
              {infra && (
                <span className="text-[11px] font-mono text-slate-400">
                  {services.length} total services
                </span>
              )}
            </div>
            <div className="overflow-x-auto border border-slate-200 rounded-md">
              {services.length === 0 ? (
                <EmptyState
                  title="No Windows services available"
                  description="Start the Spring Boot backend to inspect live Windows 11 services."
                />
              ) : (
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                      <th className="py-2 px-3">Service Name</th>
                      <th className="py-2 px-3">PID</th>
                      <th className="py-2 px-3">Startup</th>
                      <th className="py-2 px-3 text-right">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {services.slice(0, 4).map((srv) => (
                      <tr key={srv.name} className="hover:bg-slate-50/80">
                        <td className="py-2 px-3 font-medium text-slate-800">
                          {srv.display_name}
                          <span className="block font-mono text-[10px] text-slate-400">
                            {srv.name}
                          </span>
                        </td>
                        <td className="py-2 px-3 font-mono text-slate-600">
                          {srv.pid || "—"}
                        </td>
                        <td className="py-2 px-3 text-slate-600">
                          {srv.start_type || "—"}
                        </td>
                        <td className="py-2 px-3 text-right">
                          <StatusPill status={srv.status} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </div>

        {/* D. SAP Environment Health (SIMULATED DATA) */}
        <div className="xl:col-span-5 bg-white rounded-lg border border-amber-300/80 p-5 shadow-xs flex flex-col justify-between space-y-5">
          <div>
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="text-base font-bold text-slate-900">
                    SAP Environment Health
                  </h2>
                  <DataSourceBadge type="simulated" />
                </div>
                <p className="text-xs text-slate-500 mt-0.5">
                  Simulated S/4HANA 2023 landscape telemetry (SID: S4H)
                </p>
              </div>
              <button
                onClick={() => navigate("/simulator")}
                className="text-xs font-semibold text-blue-600 hover:text-blue-700 flex items-center gap-1"
              >
                Simulator <ArrowUpRight className="w-3.5 h-3.5" />
              </button>
            </div>

            <div className="mt-4 divide-y divide-slate-100 border border-slate-200 rounded-md">
              <div className="p-3 flex items-center justify-between bg-slate-50/50">
                <div>
                  <div className="text-xs font-semibold text-slate-800">
                    SAP Instance Status
                  </div>
                  <div className="text-[11px] font-mono text-slate-500">
                    SID {activeSap.sid || "S4H"} • Inst {activeSap.instance_number || "00"} • Client {activeSap.client || "100"}
                  </div>
                </div>
                <StatusPill status={activeSap.system_status || activeSap.instanceStatus} />
              </div>

              <button
                type="button"
                onClick={() => navigate("/work-processes")}
                className="w-full text-left p-3 flex items-center justify-between hover:bg-slate-50"
              >
                <div>
                  <div className="text-xs font-semibold text-slate-800 flex items-center gap-1.5">
                    Active Work Processes{" "}
                    <span className="font-mono text-[10px] text-slate-400">
                      (SM50)
                    </span>
                  </div>
                  <div className="text-[11px] text-slate-500">
                    DIA | BTC | UPD | SPO | ENQ
                  </div>
                </div>
                <span className="font-mono text-sm font-bold text-slate-900">
                  {activeSap.activeWPs}
                </span>
              </button>

              <button
                type="button"
                onClick={() => navigate("/background-jobs")}
                className="w-full text-left p-3 flex items-center justify-between hover:bg-slate-50"
              >
                <div>
                  <div className="text-xs font-semibold text-slate-800 flex items-center gap-1.5">
                    Cancelled Background Jobs{" "}
                    <span className="font-mono text-[10px] text-slate-400">
                      (SM37)
                    </span>
                  </div>
                  <div className="text-[11px] text-slate-500">
                    Simulated batch execution window
                  </div>
                </div>
                <span
                  className={`px-2.5 py-0.5 rounded-full text-xs font-mono font-bold border ${
                    activeSap.failedJobs > 0
                      ? "bg-rose-50 text-rose-700 border-rose-200"
                      : "bg-emerald-50 text-emerald-700 border-emerald-200"
                  }`}
                >
                  {activeSap.failedJobs} Cancelled
                </span>
              </button>

              <button
                type="button"
                onClick={() => navigate("/rfc-connections")}
                className="w-full text-left p-3 flex items-center justify-between hover:bg-slate-50"
              >
                <div>
                  <div className="text-xs font-semibold text-slate-800 flex items-center gap-1.5">
                    RFC Connection Status{" "}
                    <span className="font-mono text-[10px] text-slate-400">
                      (SM59)
                    </span>
                  </div>
                  <div className="text-[11px] text-slate-500">
                    ABAP, HTTP &amp; TCP/IP destinations
                  </div>
                </div>
                <span className="font-mono text-xs font-bold text-amber-700 bg-amber-50 px-2.5 py-0.5 rounded border border-amber-200">
                  {activeSap.rfcStatus}
                </span>
              </button>

              <div className="p-3 flex items-center justify-between">
                <div>
                  <div className="text-xs font-semibold text-slate-800">
                    Database Status (SAP HANA)
                  </div>
                  <div className="text-[11px] font-mono text-slate-500">
                    HDB 2.0 SPS07 • Tenant S4H
                  </div>
                </div>
                <span className="font-mono text-xs font-semibold text-emerald-700">
                  {activeSap.dbStatus}
                </span>
              </div>
            </div>
          </div>

          <div className="p-3 rounded-md bg-amber-50/70 border border-amber-200 text-xs">
            <div className="font-semibold text-amber-900 mb-1.5 flex items-center justify-between">
              <span>Active Simulation Scenario:</span>
              <span className="font-mono text-[10px] uppercase">
                SIMULATED DATA
              </span>
            </div>
            <select
              value={simScenarioKey}
              onChange={async (e) => {
                const updated = await onChangeScenario(e.target.value);
                if (updated) setSapOverview(updated);
                loadOverview(true);
              }}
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
        <div className="bg-white rounded-lg border border-slate-200 p-5 shadow-xs">
          <div className="flex items-center justify-between pb-3 border-b border-slate-100">
            <h2 className="text-base font-bold text-slate-900">Recent Alerts</h2>
            <span className="text-xs text-slate-500">Prioritized by severity</span>
          </div>
          <div className="divide-y divide-slate-100 mt-2">
            {alerts.map((al) => (
              <div key={al.id} className="py-3 flex items-start justify-between gap-3">
                <div className="flex items-start gap-2.5">
                  {al.severity === "Critical" ? (
                    <XCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                  ) : al.severity === "Warning" ? (
                    <AlertTriangle className="w-4 h-4 text-amber-500 shrink-0 mt-0.5" />
                  ) : (
                    <Info className="w-4 h-4 text-blue-600 shrink-0 mt-0.5" />
                  )}
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-xs font-bold text-slate-900">
                        {al.title}
                      </span>
                      <StatusPill status={al.severity} />
                      <DataSourceBadge type={al.sourceType} compact />
                    </div>
                    <p className="text-xs text-slate-600 mt-1">{al.message}</p>
                    <div className="text-[11px] font-mono text-slate-400 mt-1">
                      {al.timestamp}
                    </div>
                  </div>
                </div>
                {al.errorCode && (
                  <button
                    onClick={() => {
                      onDiagnoseError(al.errorCode);
                      navigate("/ai-troubleshooting");
                    }}
                    className="px-2.5 py-1 rounded bg-blue-50 hover:bg-blue-100 text-blue-700 text-[11px] font-semibold shrink-0"
                  >
                    Diagnose
                  </button>
                )}
              </div>
            ))}
          </div>
        </div>

        <div className="bg-white rounded-lg border border-slate-200 p-5 shadow-xs">
          <div className="flex items-center justify-between pb-3 border-b border-slate-100">
            <h2 className="text-base font-bold text-slate-900">
              Recent Activity
            </h2>
            <span className="text-xs text-slate-500">
              Live Windows &amp; SAP Lab Status
            </span>
          </div>
          <div className="mt-3 space-y-3.5 text-xs">
            <div className="flex items-start gap-3">
              <div className="w-2 h-2 rounded-full bg-blue-600 mt-1.5 shrink-0" />
              <div className="flex-1">
                <div className="flex justify-between">
                  <span className="font-semibold text-slate-800">
                    Windows 11 Live Telemetry Collector Active
                  </span>
                  <span className="font-mono text-[11px] text-slate-400">
                    REAL WINDOWS
                  </span>
                </div>
                <p className="text-slate-500 mt-0.5">
                  {infra
                    ? `Host ${infra.hostname}: CPU ${infra.cpu_percent.toFixed(1)}%, RAM ${infra.memory_used_gb.toFixed(1)}/${infra.memory_total_gb.toFixed(1)} GB persisted to SQLite.`
                    : "Waiting for live OSHI collector response."}
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3">
              <div className="w-2 h-2 rounded-full bg-amber-500 mt-1.5 shrink-0" />
              <div className="flex-1">
                <div className="flex justify-between">
                  <span className="font-semibold text-slate-800">
                    Simulated Trace Preset Ready (dev_w0)
                  </span>
                  <span className="font-mono text-[11px] text-slate-400">
                    SIMULATED
                  </span>
                </div>
                <p className="text-slate-500 mt-0.5">
                  Log Analyzer contains TSV_TNEW_PAGE_ALLOC_FAILED and HANA SQL 129 sample traces.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3">
              <div className="w-2 h-2 rounded-full bg-emerald-500 mt-1.5 shrink-0" />
              <div className="flex-1">
                <div className="flex justify-between">
                  <span className="font-semibold text-slate-800">
                    AI Troubleshooting Knowledge Base Loaded
                  </span>
                  <span className="font-mono text-[11px] text-slate-400">
                    AI ADVISORY
                  </span>
                </div>
                <p className="text-slate-500 mt-0.5">
                  Rule-based Basis runbooks ready for ST22, SM50, SM59, and HANA DB diagnostics.
                </p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
