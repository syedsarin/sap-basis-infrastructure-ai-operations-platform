import { useCallback, useEffect, useMemo, useState } from "react";
import { RefreshCw } from "lucide-react";
import { platformApi } from "../api/platformApi";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";

export default function WorkProcessesPage({ onToast }) {
  const [wpTypeFilter, setWpTypeFilter] = useState("ALL");
  const [wpStatusFilter, setWpStatusFilter] = useState("ALL");
  const [processes, setProcesses] = useState([]);
  const [summary, setSummary] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const refreshTable = useCallback(
    async (showNotice = false) => {
      setLoading(true);
      setError("");
      try {
        const res = await platformApi.getSapWorkProcesses("ALL", "ALL");
        setProcesses(res?.work_processes || []);
        setSummary(res?.summary || []);
        if (showNotice) {
          onToast("Refreshed simulated SM50 work process table");
        }
      } catch (err) {
        setError(err.message || "Unable to load simulated SM50 work processes.");
      } finally {
        setLoading(false);
      }
    },
    [onToast]
  );

  useEffect(() => {
    refreshTable(false);
  }, [refreshTable]);

  const filteredWPs = useMemo(() => {
    return processes.filter((wp) => {
      const matchType = wpTypeFilter === "ALL" || wp.type === wpTypeFilter;
      const matchStatus =
        wpStatusFilter === "ALL" || wp.status.toUpperCase() === wpStatusFilter;
      return matchType && matchStatus;
    });
  }, [processes, wpTypeFilter, wpStatusFilter]);

  return (
    <div className="space-y-6">
      <SectionHeader
        title="Work Process Monitor (T-Code: SM50)"
        subtitle="Simulated ABAP dispatcher work process table covering DIA, BTC, UPD, SPO, and ENQ tasks."
        sourceType="simulated"
        rightSlot={
          <button
            onClick={() => refreshTable(true)}
            className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
            Refresh Table
          </button>
        }
      />

      {loading && <LoadingState label="Loading simulated SM50 work processes..." />}
      {error && (
        <ErrorBanner
          title="SM50 Simulator Error"
          message={error}
          onRetry={() => refreshTable(false)}
        />
      )}

      {/* Process Type Summary Cards (DIA, BTC, UPD, SPO, ENQ) */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4">
        {summary.map((item) => (
          <button
            key={item.type}
            type="button"
            onClick={() =>
              setWpTypeFilter(wpTypeFilter === item.type ? "ALL" : item.type)
            }
            className={`text-left p-4 rounded-lg border cursor-pointer transition-all ${
              wpTypeFilter === item.type
                ? "bg-blue-50/70 border-blue-500 ring-1 ring-blue-500"
                : "bg-white border-slate-200 hover:border-slate-300"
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
            <div className="text-xs font-semibold text-slate-800 mt-2">
              {item.label}
            </div>
            <div className="text-[11px] text-slate-500 mt-0.5">{item.note}</div>
          </button>
        ))}
      </div>

      {/* Filter Bar */}
      <div className="bg-white p-4 rounded-lg border border-slate-200 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-1.5">
          <span className="text-xs font-semibold text-slate-500 mr-1">Type:</span>
          {["ALL", "DIA", "BTC", "UPD", "SPO", "ENQ"].map((t) => (
            <button
              key={t}
              onClick={() => setWpTypeFilter(t)}
              className={`px-2.5 py-1 rounded text-xs font-mono font-semibold ${
                wpTypeFilter === t
                  ? "bg-blue-600 text-white"
                  : "bg-slate-100 text-slate-700 hover:bg-slate-200"
              }`}
            >
              {t}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          <span className="text-xs font-semibold text-slate-500 mr-1">
            Status:
          </span>
          {["ALL", "RUNNING", "WAITING", "PRIV", "ON HOLD"].map((st) => (
            <button
              key={st}
              onClick={() => setWpStatusFilter(st)}
              className={`px-2.5 py-1 rounded text-xs font-semibold ${
                wpStatusFilter === st
                  ? "bg-slate-900 text-white"
                  : "bg-slate-100 text-slate-700 hover:bg-slate-200"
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
          {filteredWPs.length === 0 ? (
            <EmptyState
              title="No matching work processes"
              description="Try clearing the Type or Status filters."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2.5 px-3">WP</th>
                  <th className="py-2.5 px-3">Type</th>
                  <th className="py-2.5 px-3">OS PID</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">User / Client</th>
                  <th className="py-2.5 px-3">Program</th>
                  <th className="py-2.5 px-3">Current Action</th>
                  <th className="py-2.5 px-3">CPU</th>
                  <th className="py-2.5 px-3">Runtime</th>
                  <th className="py-2.5 px-3">Start Time</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 font-mono">
                {filteredWPs.map((wp) => (
                  <tr
                    key={wp.wpNo}
                    className={
                      wp.status === "Priv" || wp.status === "On Hold"
                        ? "bg-amber-50/50"
                        : "hover:bg-slate-50"
                    }
                  >
                    <td className="py-2.5 px-3 font-bold text-slate-900">
                      {wp.wpNo}
                    </td>
                    <td className="py-2.5 px-3">
                      <span className="px-1.5 py-0.5 rounded bg-slate-100 text-slate-800 font-bold">
                        {wp.type}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-slate-600">{wp.pid}</td>
                    <td className="py-2.5 px-3 font-sans">
                      <StatusPill status={wp.status} />
                    </td>
                    <td className="py-2.5 px-3 text-slate-700">
                      {wp.user ? `${wp.user} (${wp.client})` : "—"}
                    </td>
                    <td className="py-2.5 px-3 text-blue-700 font-semibold">
                      {wp.program || "—"}
                    </td>
                    <td className="py-2.5 px-3 font-sans text-slate-600">
                      {wp.action || "Idle in dispatcher queue"}
                    </td>
                    <td className="py-2.5 px-3 text-slate-700">{wp.cpu}</td>
                    <td className="py-2.5 px-3 text-slate-700">{wp.runtime}</td>
                    <td className="py-2.5 px-3 text-slate-500">
                      {wp.startTime || "—"}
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
