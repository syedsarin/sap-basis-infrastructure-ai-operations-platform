import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Database, RefreshCw, ShieldAlert } from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";
import {
  SIMULATION_SCENARIOS,
  SOFTWARE_COMPONENTS,
} from "../data/sapPreviewData";

export default function SimulatorPage({
  simScenarioKey,
  onChangeScenario,
  onToast,
}) {
  const navigate = useNavigate();
  const [overview, setOverview] = useState(null);
  const [alerts, setAlerts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [switching, setSwitching] = useState(false);
  const [error, setError] = useState("");

  const loadSimulator = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [ovRes, alertRes] = await Promise.all([
        platformApi.getSapOverview(),
        platformApi.getSapAlerts(),
      ]);
      setOverview(ovRes);
      setAlerts(alertRes?.alerts || []);
    } catch (err) {
      setError(err.message || "Unable to fetch SAP Simulator telemetry.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSimulator();
  }, [loadSimulator]);

  async function handleSelectScenario(scenarioId) {
    setSwitching(true);
    setError("");
    try {
      const updated = await onChangeScenario(scenarioId);
      if (updated) setOverview(updated);
      const alertRes = await platformApi.getSapAlerts();
      setAlerts(alertRes?.alerts || []);
      const scName = SIMULATION_SCENARIOS[scenarioId]?.name || scenarioId;
      onToast(`Switched SAP Simulator to: ${scName}`);
    } catch (err) {
      setError(err.message || "Failed to switch simulation scenario.");
    } finally {
      setSwitching(false);
    }
  }

  const fallbackScenario =
    SIMULATION_SCENARIOS[simScenarioKey] || SIMULATION_SCENARIOS.healthy;
  const activeData = overview || fallbackScenario;
  const activeScenarioId = overview?.scenario_id || simScenarioKey;
  const components = overview?.software_components || SOFTWARE_COMPONENTS;
  const instances = overview?.instances || [
    {
      instance_id: "ASCS00",
      role: "Message Server + Enqueue Server",
      host: "s4h-ascs.sim.local",
      status: "Running",
    },
    {
      instance_id: "PAS D00",
      role: "Dispatcher + 14 Work Processes + ICM",
      host: "s4h-app01.sim.local",
      status: activeData.instanceStatus,
    },
  ];

  return (
    <div className="space-y-6">
      <SectionHeader
        title="SAP Environment Simulator"
        subtitle="Simulated SAP S/4HANA 2023 landscape topology, instance states, HANA database metrics, and fault injection."
        sourceType="simulated"
        rightSlot={
          <button
            onClick={loadSimulator}
            className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
            Refresh
          </button>
        }
      />

      {loading && <LoadingState label="Loading simulated SAP S4H landscape..." />}
      {error && (
        <ErrorBanner
          title="SAP Simulator API Error"
          message={error}
          onRetry={loadSimulator}
        />
      )}

      {/* Prominent Simulation Control Banner */}
      <div className="bg-amber-50 border border-amber-300 rounded-lg p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <ShieldAlert className="w-5 h-5 text-amber-700 shrink-0 mt-0.5" />
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-amber-900">
              SIMULATED DATA — NO LIVE SAP SERVER CONNECTED
            </div>
            <p className="text-xs text-amber-800 mt-1">
              Select a Basis operational scenario below to update simulated SAP overview, SM50 work processes, SM37 jobs, SM59 RFCs, and SQLite alerts consistently.
            </p>
          </div>
        </div>
        <div className="flex flex-wrap gap-2 shrink-0">
          {Object.values(SIMULATION_SCENARIOS).map((sc) => (
            <button
              key={sc.id}
              disabled={switching}
              onClick={() => handleSelectScenario(sc.id)}
              className={`px-3 py-1.5 rounded-md text-xs font-semibold border transition-colors ${
                activeScenarioId === sc.id
                  ? "bg-slate-900 text-white border-slate-900"
                  : "bg-white text-slate-700 border-amber-300 hover:bg-amber-100/60"
              }`}
            >
              {sc.name}
            </button>
          ))}
        </div>
      </div>

      {/* System Landscape Overview Cards (All 9 Required SAP Overview Fields) */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500 uppercase">
              SAP System Identity
            </span>
            <DataSourceBadge type="simulated" compact />
          </div>
          <div className="space-y-2 text-xs">
            <div className="flex justify-between py-1 border-b border-slate-100">
              <span className="text-slate-500">SID / Instance / Client</span>
              <span className="font-mono font-bold text-slate-900">
                {activeData.sid || "S4H"} / {activeData.instance_number || "00"} / {activeData.client || "100"}
              </span>
            </div>
            <div className="flex justify-between py-1 border-b border-slate-100">
              <span className="text-slate-500">System Role</span>
              <span className="font-semibold text-slate-800">
                {activeData.system_role || "Development / Operations Lab"}
              </span>
            </div>
            <div className="flex justify-between py-1 border-b border-slate-100">
              <span className="text-slate-500">Application Server</span>
              <span className="font-mono text-slate-800">
                {activeData.application_server || "s4h-app01_S4H_00"}
              </span>
            </div>
            <div className="flex justify-between py-1 border-b border-slate-100">
              <span className="text-slate-500">SAP Kernel Version</span>
              <span className="font-mono text-slate-800">
                {activeData.sap_kernel_version || "793 Patch Level 100"}
              </span>
            </div>
            <div className="flex justify-between py-1">
              <span className="text-slate-500">System Uptime</span>
              <span className="font-mono font-bold text-emerald-700">
                {activeData.system_uptime || "18d 14h 22m"}
              </span>
            </div>
          </div>
        </div>

        <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500 uppercase">
              Application Instances
            </span>
            <StatusPill status={activeData.system_status || activeData.instanceStatus} />
          </div>
          <div className="space-y-2.5 text-xs">
            {instances.map((inst) => (
              <div
                key={inst.instance_id}
                className="p-2.5 rounded bg-slate-50 border border-slate-200 flex items-center justify-between"
              >
                <div>
                  <div className="font-mono font-bold text-slate-800">
                    {inst.instance_id} ({inst.host})
                  </div>
                  <div className="text-[11px] text-slate-500">{inst.role}</div>
                </div>
                <StatusPill status={inst.status} />
              </div>
            ))}
            <div className="flex justify-between pt-1 text-[11px]">
              <span className="text-slate-500">Avg Dialog Response</span>
              <span className="font-mono font-bold text-blue-600">
                {activeData.dialogResponseMs} ms
              </span>
            </div>
          </div>
        </div>

        <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500 uppercase">
              Database Status
            </span>
            <Database className="w-4 h-4 text-blue-600" />
          </div>
          <div className="text-xs space-y-2">
            <div className="flex justify-between">
              <span className="text-slate-500">Database Type</span>
              <span className="font-mono text-slate-800">
                {activeData.database_type || "SAP HANA 2.0 SPS07 (HDB)"}
              </span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">Allocated Memory</span>
              <span className="font-mono font-bold text-slate-900">
                {activeData.hanaMemUsedGB} / {activeData.hanaMemTotalGB} GB
              </span>
            </div>
            <div className="w-full bg-slate-100 h-2 rounded-full overflow-hidden">
              <div
                className={`h-full transition-all ${
                  activeData.hanaMemUsedGB / activeData.hanaMemTotalGB >= 0.85
                    ? "bg-rose-600"
                    : "bg-blue-600"
                }`}
                style={{
                  width: `${
                    (activeData.hanaMemUsedGB / activeData.hanaMemTotalGB) * 100
                  }%`,
                }}
              />
            </div>
            <div className="flex justify-between pt-1">
              <span className="text-slate-500">DB Health</span>
              <span className="font-mono font-semibold text-slate-800">
                {activeData.dbStatus}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Simulated SAP Alerts Section */}
      <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-3">
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-bold text-slate-900">
            Active Scenario Alerts (SQLite Persisted)
          </h3>
          <DataSourceBadge type="simulated" compact />
        </div>
        {alerts.length === 0 ? (
          <EmptyState
            title="No active SAP alerts"
            description="Healthy System scenario is active. Switch to a fault scenario above to generate and inspect simulated SAP alerts."
          />
        ) : (
          <div className="divide-y divide-slate-100 border border-slate-200 rounded-md">
            {alerts.map((al) => (
              <div
                key={al.id}
                className="p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs"
              >
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-bold text-slate-900">{al.title}</span>
                    <StatusPill status={al.severity} />
                    <DataSourceBadge type="simulated" compact />
                  </div>
                  <p className="text-slate-600 mt-1">{al.description || al.message}</p>
                  <div className="font-mono text-[11px] text-slate-400 mt-0.5">
                    {al.timestamp} • Category: {al.category}
                  </div>
                </div>
                <button
                  onClick={() => navigate("/ai-troubleshooting")}
                  className="px-2.5 py-1 rounded bg-blue-50 hover:bg-blue-100 text-blue-700 font-semibold self-start sm:self-center shrink-0"
                >
                  Open AI Assistant
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Software Components Table */}
      <div className="bg-white rounded-lg border border-slate-200 p-5">
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-sm font-bold text-slate-900">
            Installed SAP Software Components (SPAM / SAINT Simulation)
          </h3>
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
              {components.map((comp) => (
                <tr key={comp.component} className="hover:bg-slate-50">
                  <td className="py-2 px-3 font-bold text-slate-800">
                    {comp.component}
                  </td>
                  <td className="py-2 px-3">{comp.release}</td>
                  <td className="py-2 px-3">{comp.spLevel}</td>
                  <td className="py-2 px-3">{comp.supportPackage}</td>
                  <td className="py-2 px-3 font-sans text-slate-600">
                    {comp.description}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
