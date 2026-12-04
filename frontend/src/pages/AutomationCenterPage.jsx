import { useCallback, useEffect, useState } from "react";
import { Play, RefreshCw, ShieldCheck, Terminal } from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";

export default function AutomationCenterPage({ onOpenConsole, onToast }) {
  const [scripts, setScripts] = useState([]);
  const [presets, setPresets] = useState([]);
  const [selectedPreset, setSelectedPreset] = useState("dev_w0");
  const [history, setHistory] = useState([]);
  const [latestResult, setLatestResult] = useState(null);
  const [runningId, setRunningId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadAutomation = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [scrRes, histRes, presetRes] = await Promise.all([
        platformApi.getAutomationScripts(),
        platformApi.getAutomationHistory(25),
        platformApi.getLogPresets(),
      ]);
      setScripts(scrRes?.scripts || []);
      setHistory(histRes?.history || []);
      setPresets(presetRes?.presets || []);
    } catch (err) {
      setError(err.message || "Unable to load Automation Center data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAutomation();
  }, [loadAutomation]);

  async function handleRunScript(script) {
    if (runningId !== null) return;
    setRunningId(script.id);
    setError("");
    try {
      const res = await platformApi.executeAutomationScript(
        script.id,
        script.supports_preset ? selectedPreset : "dev_w0"
      );
      setLatestResult(res);
      const [scrRes, histRes] = await Promise.all([
        platformApi.getAutomationScripts(),
        platformApi.getAutomationHistory(25),
      ]);
      setScripts(scrRes?.scripts || []);
      setHistory(histRes?.history || []);
      onToast(`${res.script_id} completed (${res.status})`);
    } catch (err) {
      setError(err.message || `Execution failed for ${script.id}.`);
    } finally {
      setRunningId(null);
    }
  }

  return (
    <div className="space-y-6">
      <SectionHeader
        title="Automation Center"
        subtitle="Execute predefined, allowlisted Windows diagnostics (REAL WINDOWS DATA) and sample SAP trace scans (SIMULATED DATA)."
        sourceType="hybrid"
        rightSlot={
          <button
            onClick={loadAutomation}
            className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
            Refresh
          </button>
        }
      />

      <div className="bg-blue-50 border border-blue-200 rounded-lg px-4 py-3 flex items-start gap-2.5 text-xs text-blue-900">
        <ShieldCheck className="w-4 h-4 text-blue-700 shrink-0 mt-0.5" />
        <span>
          <strong>Security Guardrail:</strong> Only explicitly allowlisted script IDs (<span className="font-mono">SCR-01</span>–<span className="font-mono">SCR-04</span>) are accepted by the backend. Arbitrary shell input, <span className="font-mono">eval</span>, and uploaded log execution are strictly blocked.
        </span>
      </div>

      {loading && <LoadingState label="Loading allowlisted automation playbooks..." />}
      {error && (
        <ErrorBanner
          variant="error"
          title="Automation Execution Notice"
          message={error}
          onRetry={loadAutomation}
        />
      )}

      {/* Allowlisted Script Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
        {scripts.map((scr) => (
          <div
            key={scr.id}
            className="bg-white p-5 rounded-lg border border-slate-200 flex flex-col justify-between space-y-4"
          >
            <div>
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-[11px] font-bold text-slate-500">
                      {scr.id}
                    </span>
                    <DataSourceBadge type={scr.provenance || scr.sourceType} compact />
                  </div>
                  <h3 className="text-sm font-bold text-slate-900 mt-1">
                    {scr.name}
                  </h3>
                </div>
                <StatusPill status={scr.status} />
              </div>
              <p className="text-xs text-slate-600 mt-2">{scr.description}</p>

              {scr.supports_preset && presets.length > 0 && (
                <div className="mt-3">
                  <label className="block text-[11px] font-semibold text-slate-600 mb-1">
                    Target Built-in Sample Log (SIMULATED DATA):
                  </label>
                  <select
                    value={selectedPreset}
                    onChange={(e) => setSelectedPreset(e.target.value)}
                    disabled={runningId !== null}
                    className="w-full rounded border border-slate-300 bg-slate-50 px-2.5 py-1.5 text-xs font-mono text-slate-800"
                  >
                    {presets.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.filename} — {p.category}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              <div className="mt-3 pt-3 border-t border-slate-100 grid grid-cols-2 gap-2 text-[11px] text-slate-500">
                <div className="truncate">
                  Target:{" "}
                  <span className="font-mono text-slate-700">{scr.target}</span>
                </div>
                <div>
                  Last Run:{" "}
                  <span className="font-mono text-slate-700">
                    {scr.lastRun}
                  </span>
                </div>
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                onClick={() => onOpenConsole(scr)}
                className="px-3 py-1.5 rounded-md bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold flex items-center gap-1.5"
              >
                <Terminal className="w-3.5 h-3.5 text-slate-500" />
                View Output
              </button>
              <button
                onClick={() => handleRunScript(scr)}
                disabled={runningId !== null}
                className="px-3 py-1.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center gap-1.5 disabled:opacity-50"
              >
                <Play className="w-3.5 h-3.5" />
                {runningId === scr.id ? "Executing..." : "Execute"}
              </button>
            </div>
          </div>
        ))}
      </div>

      {/* Latest Execution Result Console */}
      {latestResult && (
        <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Terminal className="w-4 h-4 text-blue-600" />
              <h3 className="text-sm font-bold text-slate-900">
                Latest Execution Result: {latestResult.script_id} — {latestResult.script_name}
              </h3>
              <DataSourceBadge type={latestResult.provenance} compact />
              <StatusPill status={latestResult.status} />
            </div>
            <span className="font-mono text-xs text-slate-500">
              {latestResult.duration_seconds}s • {latestResult.executed_at}
            </span>
          </div>
          <p className="text-xs text-slate-700 font-medium">{latestResult.summary}</p>
          <pre className="p-3.5 rounded-md bg-slate-950 text-emerald-400 font-mono text-xs overflow-x-auto leading-relaxed whitespace-pre-wrap">
            {latestResult.output}
          </pre>
        </div>
      )}

      {/* Execution History (SQLite Persisted) */}
      <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-3">
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-bold text-slate-900">
            Execution History (SQLite Persisted)
          </h3>
          <span className="text-xs text-slate-500">{history.length} run(s)</span>
        </div>
        <div className="overflow-x-auto border border-slate-200 rounded-md">
          {history.length === 0 ? (
            <EmptyState
              title="No execution history recorded yet"
              description="Click Execute on any allowlisted script above to run diagnostics and persist results."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2 px-3">Run ID</th>
                  <th className="py-2 px-3">Script</th>
                  <th className="py-2 px-3">Provenance</th>
                  <th className="py-2 px-3">Status</th>
                  <th className="py-2 px-3">Duration</th>
                  <th className="py-2 px-3">Executed At</th>
                  <th className="py-2 px-3 text-right">Output</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {history.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-50">
                    <td className="py-2 px-3 font-mono text-slate-500">#{item.id}</td>
                    <td className="py-2 px-3 font-medium text-slate-800">
                      <span className="font-mono font-bold mr-1">{item.script_id}</span>
                      {item.script_name}
                    </td>
                    <td className="py-2 px-3">
                      <DataSourceBadge type={item.provenance || item.source_type} compact />
                    </td>
                    <td className="py-2 px-3">
                      <StatusPill status={item.status} />
                    </td>
                    <td className="py-2 px-3 font-mono text-slate-600">
                      {item.duration_seconds}s
                    </td>
                    <td className="py-2 px-3 font-mono text-slate-500">
                      {item.executed_at}
                    </td>
                    <td className="py-2 px-3 text-right">
                      <button
                        onClick={() =>
                          onOpenConsole({
                            id: `${item.script_id} (#${item.id})`,
                            name: item.script_name,
                            sourceType: item.provenance || item.source_type,
                            output: item.output,
                          })
                        }
                        className="px-2.5 py-1 rounded bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold"
                      >
                        Console
                      </button>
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
