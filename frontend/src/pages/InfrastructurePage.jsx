import { useCallback, useEffect, useState } from "react";
import { RefreshCw, Search } from "lucide-react";
import { platformApi } from "../api/platformApi";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import MetricAreaChart from "../components/common/MetricAreaChart";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";

export default function InfrastructurePage({ pollingIntervalSeconds = 10 }) {
  const [timeframe, setTimeframe] = useState("1H");
  const [serviceFilter, setServiceFilter] = useState("");
  const [processFilter, setProcessFilter] = useState("");
  const [autoRefresh, setAutoRefresh] = useState(true);

  const [overview, setOverview] = useState(null);
  const [cpuHistory, setCpuHistory] = useState([]);
  const [memHistory, setMemHistory] = useState([]);
  const [disks, setDisks] = useState([]);
  const [services, setServices] = useState([]);
  const [serviceNote, setServiceNote] = useState("");
  const [processes, setProcesses] = useState([]);
  const [initialLoading, setInitialLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  const loadAll = useCallback(
    async (isBackground = false) => {
      if (isBackground) {
        setRefreshing(true);
      } else {
        setInitialLoading(true);
      }
      setError("");

      try {
        const ov = await platformApi.getInfraOverview();
        setOverview(ov);

        const [cpu, mem, dsk, srv, proc] = await Promise.all([
          platformApi.getInfraCpu(timeframe),
          platformApi.getInfraMemory(timeframe),
          platformApi.getInfraDisk(),
          platformApi.getInfraServices(""),
          platformApi.getInfraProcesses("", 50),
        ]);
        setCpuHistory(cpu?.history || []);
        setMemHistory(mem?.history || []);
        setDisks(dsk?.disks || []);
        setServices(srv?.services || []);
        setServiceNote(srv?.note || "");
        setProcesses(proc?.processes || []);
      } catch (err) {
        setOverview(null);
        setCpuHistory([]);
        setMemHistory([]);
        setDisks([]);
        setServices([]);
        setProcesses([]);
        setError(
          err.message || "Failed to load live Windows infrastructure telemetry."
        );
      } finally {
        setInitialLoading(false);
        setRefreshing(false);
      }
    },
    [timeframe]
  );

  useEffect(() => {
    loadAll(false);
  }, [loadAll]);

  useEffect(() => {
    if (!autoRefresh) return undefined;
    const ms = Math.max(5, Number(pollingIntervalSeconds) || 10) * 1000;
    const timer = setInterval(() => {
      loadAll(true);
    }, ms);
    return () => clearInterval(timer);
  }, [autoRefresh, pollingIntervalSeconds, loadAll]);

  const filteredServices = services.filter(
    (s) =>
      (s.display_name || "")
        .toLowerCase()
        .includes(serviceFilter.toLowerCase()) ||
      (s.name || "").toLowerCase().includes(serviceFilter.toLowerCase())
  );

  const filteredProcesses = processes.filter((p) =>
    (p.name || "").toLowerCase().includes(processFilter.toLowerCase())
  );

  return (
    <div className="space-y-6">
      <SectionHeader
        title="Windows Infrastructure Monitoring"
        subtitle="Real hardware telemetry, SQLite historical utilization curves, running processes, and Windows OS service status from your local Windows 11 host."
        sourceType="local"
        rightSlot={
          <div className="flex flex-wrap items-center gap-2">
            <div className="inline-flex rounded-md border border-slate-300 bg-white p-0.5 text-xs">
              {["1H", "6H", "24H"].map((tf) => (
                <button
                  key={tf}
                  onClick={() => setTimeframe(tf)}
                  className={`px-2.5 py-1 rounded font-mono font-semibold ${
                    timeframe === tf
                      ? "bg-blue-600 text-white"
                      : "text-slate-600 hover:bg-slate-50"
                  }`}
                >
                  {tf}
                </button>
              ))}
            </div>
            <button
              onClick={() => setAutoRefresh((prev) => !prev)}
              className={`px-2.5 py-1.5 rounded-md border text-xs font-semibold ${
                autoRefresh
                  ? "bg-emerald-50 border-emerald-200 text-emerald-700"
                  : "bg-white border-slate-300 text-slate-600"
              }`}
            >
              {autoRefresh ? `Auto: ${pollingIntervalSeconds}s` : "Auto: Off"}
            </button>
            <button
              onClick={() => loadAll(false)}
              className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
            >
              <RefreshCw
                className={`w-3.5 h-3.5 ${
                  initialLoading || refreshing ? "animate-spin" : ""
                }`}
              />
              Refresh
            </button>
          </div>
        }
      />

      {initialLoading && (
        <LoadingState label="Collecting real Windows 11 metrics via OSHI..." />
      )}

      {error && (
        <ErrorBanner
          title="Windows Monitoring API Error"
          message={error}
          onRetry={() => loadAll(false)}
        />
      )}

      {/* Host Specification Strip */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <div className="bg-white p-4 rounded-lg border border-slate-200">
          <div className="text-[11px] font-semibold text-slate-400 uppercase">
            Hostname &amp; OS
          </div>
          <div className="text-sm font-bold text-slate-900 font-mono mt-1">
            {overview?.hostname || "—"}
          </div>
          <div className="text-xs text-slate-500 mt-0.5">
            {overview
              ? `${overview.os_name} (${overview.architecture})`
              : "Unavailable"}
          </div>
        </div>
        <div className="bg-white p-4 rounded-lg border border-slate-200">
          <div className="text-[11px] font-semibold text-slate-400 uppercase">
            Processor Cores
          </div>
          <div className="text-sm font-bold text-slate-900 font-mono mt-1">
            {overview
              ? `${overview.cpu_cores_physical}C / ${overview.cpu_cores_logical}T`
              : "—"}
          </div>
          <div className="text-xs text-slate-500 mt-0.5">
            Current Load:{" "}
            {overview ? `${overview.cpu_percent.toFixed(1)}%` : "—"}
          </div>
        </div>
        <div className="bg-white p-4 rounded-lg border border-slate-200">
          <div className="text-[11px] font-semibold text-slate-400 uppercase">
            Physical RAM
          </div>
          <div className="text-sm font-bold text-slate-900 font-mono mt-1">
            {overview ? `${overview.memory_total_gb.toFixed(2)} GB` : "—"}
          </div>
          <div className="text-xs text-slate-500 mt-0.5">
            {overview
              ? `${overview.memory_used_gb.toFixed(2)} GB In Use • ${overview.memory_available_gb.toFixed(2)} GB Free`
              : "Unavailable"}
          </div>
        </div>
        <div className="bg-white p-4 rounded-lg border border-slate-200">
          <div className="text-[11px] font-semibold text-slate-400 uppercase">
            System Uptime
          </div>
          <div className="text-sm font-bold text-emerald-700 font-mono mt-1">
            {overview?.uptime_formatted || "—"}
          </div>
          <div className="text-xs text-slate-500 mt-0.5 truncate">
            {overview ? `Boot: ${overview.boot_time}` : "Standby"}
          </div>
        </div>
      </div>

      {/* Historical Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white p-5 rounded-lg border border-slate-200">
          <div className="flex items-center justify-between mb-3">
            <div>
              <h3 className="text-sm font-bold text-slate-900">
                CPU Utilization History ({timeframe})
              </h3>
              <p className="text-xs text-slate-500">
                Real host CPU snapshots persisted in SQLite ({cpuHistory.length}{" "}
                points)
              </p>
            </div>
            <span className="text-lg font-bold font-mono text-blue-600">
              {overview ? `${overview.cpu_percent.toFixed(1)}%` : "-- %"}
            </span>
          </div>
          <MetricAreaChart
            data={cpuHistory}
            color="#2563EB"
            height={148}
            emptyText="Collecting CPU history points..."
          />
        </div>

        <div className="bg-white p-5 rounded-lg border border-slate-200">
          <div className="flex items-center justify-between mb-3">
            <div>
              <h3 className="text-sm font-bold text-slate-900">
                Physical Memory Allocation ({timeframe})
              </h3>
              <p className="text-xs text-slate-500">
                Real host RAM utilization % ({memHistory.length} points)
              </p>
            </div>
            <span className="text-lg font-bold font-mono text-indigo-600">
              {overview ? `${overview.memory_percent.toFixed(1)}%` : "-- %"}
            </span>
          </div>
          <MetricAreaChart
            data={memHistory}
            color="#4F46E5"
            height={148}
            emptyText="Collecting RAM history points..."
          />
        </div>
      </div>

      {/* Disk Volumes & Windows Services */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-4 bg-white p-5 rounded-lg border border-slate-200 space-y-4">
          <h3 className="text-sm font-bold text-slate-900">
            Logical Disk Volumes
          </h3>
          {disks.length === 0 ? (
            <EmptyState
              title="No disk volumes loaded"
              description="Windows volume metrics will appear when the backend responds."
            />
          ) : (
            disks.map((d) => (
              <div
                key={d.mount}
                className="p-3.5 rounded-md bg-slate-50 border border-slate-200 space-y-2"
              >
                <div className="flex justify-between text-xs font-semibold">
                  <span>
                    Volume ({d.mount}) — {d.fstype}
                  </span>
                  <span className="font-mono">{d.percent.toFixed(1)}%</span>
                </div>
                <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden">
                  <div
                    className={`h-full ${
                      d.percent >= 85 ? "bg-rose-600" : "bg-blue-600"
                    }`}
                    style={{ width: `${Math.min(100, d.percent)}%` }}
                  />
                </div>
                <div className="flex justify-between text-[11px] font-mono text-slate-500">
                  <span>{d.used_gb.toFixed(1)} GB Used</span>
                  <span>
                    {d.free_gb.toFixed(1)} GB Free of {d.total_gb.toFixed(1)} GB
                  </span>
                </div>
              </div>
            ))
          )}
        </div>

        <div className="lg:col-span-8 bg-white p-5 rounded-lg border border-slate-200 space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-bold text-slate-900">
                Windows Services Monitor ({filteredServices.length})
              </h3>
              {serviceNote && (
                <p className="text-[11px] text-amber-700 mt-0.5">
                  {serviceNote}
                </p>
              )}
            </div>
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

          <div className="overflow-x-auto max-h-80 border border-slate-200 rounded-md">
            {filteredServices.length === 0 ? (
              <EmptyState
                title="No Windows services found"
                description={
                  services.length === 0
                    ? "Connect the Spring Boot backend to inspect live Windows 11 services."
                    : "No services match your search filter."
                }
              />
            ) : (
              <table className="w-full text-left border-collapse text-xs">
                <thead className="sticky top-0 bg-slate-50">
                  <tr className="border-b border-slate-200 text-slate-500 font-semibold">
                    <th className="py-2.5 px-3">Display Name</th>
                    <th className="py-2.5 px-3">Startup</th>
                    <th className="py-2.5 px-3">PID</th>
                    <th className="py-2.5 px-3 text-right">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {filteredServices.slice(0, 60).map((srv) => (
                    <tr key={srv.name} className="hover:bg-slate-50">
                      <td className="py-2 px-3 font-medium text-slate-800">
                        {srv.display_name}
                        <span className="block font-mono text-[10px] text-slate-400">
                          {srv.name}
                        </span>
                      </td>
                      <td className="py-2 px-3 text-slate-600">
                        {srv.start_type}
                      </td>
                      <td className="py-2 px-3 font-mono text-slate-600">
                        {srv.pid || "—"}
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

      {/* Running Processes Table */}
      <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-bold text-slate-900">
              Running Windows Processes (Top {filteredProcesses.length})
            </h3>
            <p className="text-xs text-slate-500">
              Live process CPU &amp; memory consumption via OSHI
            </p>
          </div>
          <div className="relative">
            <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2" />
            <input
              type="text"
              value={processFilter}
              onChange={(e) => setProcessFilter(e.target.value)}
              placeholder="Filter process name..."
              className="pl-8 pr-3 py-1 text-xs border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>
        </div>

        <div className="overflow-x-auto max-h-96 border border-slate-200 rounded-md">
          {filteredProcesses.length === 0 ? (
            <EmptyState
              title="No running processes loaded"
              description={
                processes.length === 0
                  ? "Connect the Spring Boot backend to inspect live running processes."
                  : "No processes match your filter."
              }
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead className="sticky top-0 bg-slate-50">
                <tr className="border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2.5 px-3">PID</th>
                  <th className="py-2.5 px-3">Process Name</th>
                  <th className="py-2.5 px-3">CPU %</th>
                  <th className="py-2.5 px-3">Memory (MB)</th>
                  <th className="py-2.5 px-3 text-right">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 font-mono">
                {filteredProcesses.map((proc) => (
                  <tr key={proc.pid} className="hover:bg-slate-50">
                    <td className="py-2 px-3 text-slate-600">{proc.pid}</td>
                    <td className="py-2 px-3 font-sans font-medium text-slate-800">
                      {proc.name}
                    </td>
                    <td className="py-2 px-3 text-slate-700">
                      {proc.cpu_percent?.toFixed(1)}%
                    </td>
                    <td className="py-2 px-3 text-slate-700">
                      {proc.memory_mb?.toFixed(1)} MB
                    </td>
                    <td className="py-2 px-3 text-right font-sans">
                      <StatusPill status={proc.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
