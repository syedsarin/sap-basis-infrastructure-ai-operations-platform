import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  AlertTriangle,
  Download,
  Eye,
  FileText,
  Play,
  RefreshCw,
  Search,
  Sparkles,
  Upload,
} from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";

export default function LogAnalyzerPage({ onDiagnoseError, onToast }) {
  const navigate = useNavigate();
  const fileInputRef = useRef(null);

  const [presets, setPresets] = useState([]);
  const [selectedPresetId, setSelectedPresetId] = useState("dev_w0");
  const [stagedFile, setStagedFile] = useState(null);
  const [stagedPreview, setStagedPreview] = useState([]);

  const [activeLog, setActiveLog] = useState(null);
  const [history, setHistory] = useState([]);
  const [showPreview, setShowPreview] = useState(true);

  const [logSeverityFilter, setLogSeverityFilter] = useState("ALL");
  const [logSearch, setLogSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState("");

  const loadInitial = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [presetRes, histRes] = await Promise.all([
        platformApi.getLogPresets(),
        platformApi.getLogHistory(),
      ]);
      const presetList = presetRes?.presets || [];
      const histList = histRes?.history || [];
      setPresets(presetList);
      setHistory(histList);

      if (histList.length > 0) {
        const detail = await platformApi.getLogAnalysisDetail(histList[0].id);
        setActiveLog(detail);
      } else if (presetList.length > 0) {
        const analyzed = await platformApi.analyzeLog({
          source_type: "preset",
          preset_id: presetList[0].id,
        });
        setActiveLog(analyzed);
        const refreshedHist = await platformApi.getLogHistory();
        setHistory(refreshedHist?.history || []);
      }
    } catch (err) {
      setError(err.message || "Unable to load SAP Log Analyzer data.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadInitial();
  }, [loadInitial]);

  async function handleAnalyzePreset(presetId) {
    setSelectedPresetId(presetId);
    setStagedFile(null);
    setStagedPreview([]);
    setAnalyzing(true);
    setError("");
    try {
      const result = await platformApi.analyzeLog({
        source_type: "preset",
        preset_id: presetId,
      });
      setActiveLog(result);
      const refreshed = await platformApi.getLogHistory();
      setHistory(refreshed?.history || []);
      onToast(`Analyzed sample log: ${result.filename}`);
    } catch (err) {
      setError(err.message || "Failed to analyze sample log preset.");
    } finally {
      setAnalyzing(false);
    }
  }

  async function handleFileSelected(event) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;

    setError("");
    const ext = file.name.split(".").pop()?.toLowerCase();
    if (!["log", "txt", "csv"].includes(ext)) {
      setError("Invalid file type. Only .log, .txt, and .csv files are allowed.");
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setError("File exceeds the 5 MB upload limit.");
      return;
    }

    try {
      const text = await file.text();
      const lines = text.split(/\r?\n/).filter((l) => l.trim()).slice(0, 10);
      setStagedFile(file);
      setStagedPreview(lines);
      setSelectedPresetId("");
      setShowPreview(true);
    } catch {
      setError("Unable to read selected file preview.");
    }
  }

  async function handleAnalyzeStagedFile() {
    if (!stagedFile) return;
    setAnalyzing(true);
    setError("");
    try {
      const result = await platformApi.uploadLogFile(stagedFile);
      setActiveLog(result);
      setStagedFile(null);
      setStagedPreview([]);
      const refreshed = await platformApi.getLogHistory();
      setHistory(refreshed?.history || []);
      onToast(`Uploaded & persisted analysis for ${result.filename}`);
    } catch (err) {
      setError(err.message || "Failed to upload and analyze file.");
    } finally {
      setAnalyzing(false);
    }
  }

  async function handleSelectHistoryRow(id) {
    setAnalyzing(true);
    setError("");
    try {
      const detail = await platformApi.getLogAnalysisDetail(id);
      setActiveLog(detail);
      setSelectedPresetId("");
    } catch (err) {
      setError(err.message || "Failed to load saved analysis details.");
    } finally {
      setAnalyzing(false);
    }
  }

  async function handleExport(format) {
    if (!activeLog?.id) return;
    try {
      await platformApi.exportLogAnalysis(activeLog.id, format);
      onToast(`Downloaded analysis #${activeLog.id} as ${format.toUpperCase()}`);
    } catch (err) {
      setError(err.message || `Failed to export ${format.toUpperCase()}.`);
    }
  }

  const currentLogEntries = useMemo(() => {
    return (activeLog?.entries || []).filter((entry) => {
      const matchSev =
        logSeverityFilter === "ALL" || entry.severity === logSeverityFilter;
      const matchSearch =
        !logSearch ||
        entry.message.toLowerCase().includes(logSearch.toLowerCase()) ||
        entry.component.toLowerCase().includes(logSearch.toLowerCase()) ||
        (entry.error_code || "").toLowerCase().includes(logSearch.toLowerCase());
      return matchSev && matchSearch;
    });
  }, [activeLog, logSeverityFilter, logSearch]);

  const counts = activeLog?.counts || {
    CRITICAL: 0,
    ERROR: 0,
    WARNING: 0,
    INFO: 0,
  };

  return (
    <div className="space-y-6">
      <SectionHeader
        title="SAP Log Analyzer"
        subtitle="Upload .log, .txt, or .csv files or analyze simulated SAP sample logs (SM21, dev_w*, ST22, SM37, HANA, SM59)."
        sourceType={activeLog?.sourceType || "simulated"}
        rightSlot={
          <div className="flex flex-wrap items-center gap-2">
            <button
              onClick={() => handleExport("csv")}
              disabled={!activeLog?.id}
              className="px-3 py-1.5 rounded-md bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold inline-flex items-center gap-1.5 disabled:opacity-50"
            >
              <Download className="w-3.5 h-3.5" />
              Export CSV
            </button>
            <button
              onClick={() => handleExport("json")}
              disabled={!activeLog?.id}
              className="px-3 py-1.5 rounded-md bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold inline-flex items-center gap-1.5 disabled:opacity-50"
            >
              <Download className="w-3.5 h-3.5" />
              Export JSON
            </button>
          </div>
        }
      />

      {loading && <LoadingState label="Loading SAP Log Analyzer & SQLite history..." />}
      {analyzing && <LoadingState label="Parsing log patterns & saving analysis to SQLite..." />}
      {error && (
        <ErrorBanner
          variant="error"
          title="Log Analyzer Notice"
          message={error}
          onRetry={loadInitial}
        />
      )}

      {/* Upload Dropzone + Simulated Sample Presets */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <div className="lg:col-span-5 bg-white p-5 rounded-lg border-2 border-dashed border-slate-300 flex flex-col justify-between text-center">
          <div className="flex flex-col items-center">
            <div className="w-10 h-10 rounded-full bg-blue-50 text-blue-600 flex items-center justify-center mb-2.5">
              <Upload className="w-5 h-5" />
            </div>
            <div className="text-sm font-bold text-slate-800">
              Upload SAP Trace, Dump, or CSV Log
            </div>
            <p className="text-xs text-slate-500 mt-1 max-w-xs">
              Supports <span className="font-mono">.log</span>,{" "}
              <span className="font-mono">.txt</span>, and{" "}
              <span className="font-mono">.csv</span> exports (max 5 MB). Uploaded files are parsed safely and never executed.
            </p>
            <input
              ref={fileInputRef}
              type="file"
              accept=".log,.txt,.csv"
              onChange={handleFileSelected}
              className="hidden"
            />
            <div className="mt-3 flex flex-wrap items-center justify-center gap-2">
              <button
                onClick={() => fileInputRef.current?.click()}
                className="px-3.5 py-1.5 rounded-md bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold"
              >
                Browse Local File
              </button>
              {stagedFile && (
                <button
                  onClick={handleAnalyzeStagedFile}
                  disabled={analyzing}
                  className="px-3.5 py-1.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold inline-flex items-center gap-1.5"
                >
                  <Play className="w-3.5 h-3.5" />
                  Analyze {stagedFile.name}
                </button>
              )}
            </div>
          </div>

          {stagedPreview.length > 0 && (
            <div className="mt-4 text-left bg-slate-950 text-emerald-300 rounded p-2.5 font-mono text-[11px] max-h-28 overflow-y-auto">
              <div className="text-slate-400 mb-1">
                Preview ({stagedFile?.name}):
              </div>
              {stagedPreview.map((ln, idx) => (
                <div key={idx} className="truncate">
                  {ln}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-7 bg-white p-5 rounded-lg border border-slate-200 flex flex-col justify-between space-y-4">
          <div>
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Simulated Sample Logs (Click to Analyze)
              </span>
              <DataSourceBadge type="simulated" compact />
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
              {presets.map((preset) => (
                <button
                  key={preset.id}
                  onClick={() => handleAnalyzePreset(preset.id)}
                  disabled={analyzing}
                  className={`p-2.5 rounded-md border text-left transition-all ${
                    selectedPresetId === preset.id
                      ? "bg-blue-50/70 border-blue-500 ring-1 ring-blue-500"
                      : "bg-slate-50 border-slate-200 hover:bg-slate-100"
                  }`}
                >
                  <div className="font-mono text-[11px] font-bold text-slate-900 truncate">
                    {preset.label}
                  </div>
                  <div className="text-[10px] text-blue-700 font-semibold mt-0.5">
                    {preset.category}
                  </div>
                  <div className="text-[10px] text-slate-500 mt-0.5 line-clamp-2">
                    {preset.subtitle}
                  </div>
                </button>
              ))}
            </div>
          </div>

          {/* Severity Summary Cards */}
          <div className="grid grid-cols-5 gap-2 pt-3 border-t border-slate-100 text-center">
            <div className="p-2 rounded bg-slate-50 border border-slate-200">
              <div className="text-base font-bold font-mono text-slate-800">
                {activeLog?.total_lines ?? 0}
              </div>
              <div className="text-[10px] font-semibold text-slate-500">
                LINES
              </div>
            </div>
            <div className="p-2 rounded bg-rose-50 border border-rose-200">
              <div className="text-base font-bold font-mono text-rose-700">
                {counts.CRITICAL}
              </div>
              <div className="text-[10px] font-semibold text-rose-800">
                CRITICAL
              </div>
            </div>
            <div className="p-2 rounded bg-orange-50 border border-orange-200">
              <div className="text-base font-bold font-mono text-orange-700">
                {counts.ERROR}
              </div>
              <div className="text-[10px] font-semibold text-orange-800">
                ERRORS
              </div>
            </div>
            <div className="p-2 rounded bg-amber-50 border border-amber-200">
              <div className="text-base font-bold font-mono text-amber-700">
                {counts.WARNING}
              </div>
              <div className="text-[10px] font-semibold text-amber-800">
                WARNINGS
              </div>
            </div>
            <div className="p-2 rounded bg-sky-50 border border-sky-200">
              <div className="text-base font-bold font-mono text-sky-700">
                {counts.INFO}
              </div>
              <div className="text-[10px] font-semibold text-sky-800">INFO</div>
            </div>
          </div>
        </div>
      </div>

      {/* Active Analysis Summary + Preview + Detected Issues */}
      {activeLog && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <div className="lg:col-span-7 bg-white rounded-lg border border-slate-200 p-5 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-2.5">
              <div>
                <div className="flex items-center gap-2">
                  <FileText className="w-4 h-4 text-blue-600" />
                  <h3 className="text-sm font-bold text-slate-900 font-mono">
                    {activeLog.filename}
                  </h3>
                  <DataSourceBadge type={activeLog.sourceType} compact />
                </div>
                <p className="text-xs text-slate-500 mt-1">{activeLog.summary}</p>
              </div>
              <button
                onClick={() => setShowPreview((p) => !p)}
                className="px-2.5 py-1 rounded bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold inline-flex items-center gap-1"
              >
                <Eye className="w-3 h-3" />
                {showPreview ? "Hide Preview" : "Show Preview"}
              </button>
            </div>

            {showPreview && (activeLog.preview_lines || []).length > 0 && (
              <pre className="p-3 rounded-md bg-slate-950 text-slate-200 font-mono text-[11px] overflow-x-auto max-h-40 leading-relaxed">
                {activeLog.preview_lines.join("\n")}
              </pre>
            )}

            {/* Main Detected Issues */}
            <div className="space-y-2 pt-1">
              <div className="text-xs font-bold uppercase tracking-wider text-slate-600">
                Main Detected SAP Error Patterns
              </div>
              {(activeLog.main_issues || []).length === 0 ? (
                <div className="text-xs text-slate-500 bg-slate-50 border border-slate-200 rounded p-3">
                  No known critical/error patterns detected in this log.
                </div>
              ) : (
                <div className="space-y-2">
                  {activeLog.main_issues.map((issue, idx) => (
                    <div
                      key={idx}
                      className="p-3 rounded-md bg-slate-50 border border-slate-200 flex items-start justify-between gap-3"
                    >
                      <div className="text-xs">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-bold text-slate-900">
                            {issue.pattern_category}
                          </span>
                          <span className="font-mono text-[11px] px-1.5 py-0.5 rounded bg-slate-200 text-slate-800">
                            {issue.error_code}
                          </span>
                          <StatusPill status={issue.severity} />
                          <span className="text-[11px] text-slate-500">
                            ({issue.occurrences}x)
                          </span>
                        </div>
                        <p className="font-mono text-[11px] text-slate-600 mt-1">
                          {issue.sample_message}
                        </p>
                      </div>
                      <button
                        onClick={() => {
                          onDiagnoseError(issue.sample_message);
                          navigate("/ai-troubleshooting");
                        }}
                        className="px-2.5 py-1 rounded bg-blue-600 hover:bg-blue-700 text-white text-[11px] font-semibold shrink-0 inline-flex items-center gap-1"
                      >
                        <Sparkles className="w-3 h-3" />
                        Troubleshoot
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Persisted Root Cause & Advisory Actions */}
          <div className="lg:col-span-5 bg-white rounded-lg border border-slate-200 p-5 space-y-3">
            <div className="flex items-center justify-between border-b border-slate-100 pb-2.5">
              <h3 className="text-sm font-bold text-slate-900">
                Advisory Root Causes &amp; Next Steps
              </h3>
              <DataSourceBadge type="ai" compact />
            </div>
            <div className="text-[11px] text-purple-800 bg-purple-50 border border-purple-200 rounded p-2 flex items-start gap-1.5">
              <AlertTriangle className="w-3.5 h-3.5 shrink-0 mt-0.5" />
              <span>
                Source: <strong className="font-mono">{activeLog.ai_source}</strong> — Advisory only; verify before changing SAP configuration.
              </span>
            </div>

            <div className="space-y-2 text-xs">
              <div className="font-semibold text-slate-700">
                Possible Root Causes:
              </div>
              {(activeLog.root_cause_suggestions || []).length === 0 ? (
                <p className="text-slate-500">No probable error causes flagged.</p>
              ) : (
                <ul className="space-y-1.5">
                  {activeLog.root_cause_suggestions.map((rc, i) => (
                    <li
                      key={i}
                      className="p-2 rounded bg-slate-50 border border-slate-200 text-slate-700"
                    >
                      <span className="font-mono text-[10px] font-bold text-blue-700 mr-1.5">
                        [{rc.confidence}]
                      </span>
                      {rc.cause}
                    </li>
                  ))}
                </ul>
              )}

              <div className="font-semibold text-slate-700 pt-2">
                Recommended Investigation Steps:
              </div>
              <ul className="list-disc pl-4 space-y-1 text-slate-600">
                {(activeLog.recommended_actions || []).map((act, i) => (
                  <li key={i}>{act}</li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      )}

      {/* Filter & Log Entries Table */}
      <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-1.5">
            {["ALL", "CRITICAL", "ERROR", "WARNING", "INFO"].map((sev) => (
              <button
                key={sev}
                onClick={() => setLogSeverityFilter(sev)}
                className={`px-2.5 py-1 rounded text-xs font-semibold ${
                  logSeverityFilter === sev
                    ? "bg-slate-900 text-white"
                    : "bg-slate-100 text-slate-700 hover:bg-slate-200"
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
              placeholder="Search message, component, code..."
              className="w-full pl-8 pr-3 py-1 text-xs border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>
        </div>

        <div className="overflow-x-auto border border-slate-200 rounded-md">
          {currentLogEntries.length === 0 ? (
            <EmptyState
              title="No matching log entries"
              description="Analyze a sample log, upload a .log/.txt/.csv file, or clear your filters."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2.5 px-3">Line</th>
                  <th className="py-2.5 px-3">Timestamp</th>
                  <th className="py-2.5 px-3">Component</th>
                  <th className="py-2.5 px-3">Error Code</th>
                  <th className="py-2.5 px-3">Severity</th>
                  <th className="py-2.5 px-3">Log Trace Message</th>
                  <th className="py-2.5 px-3 text-right">AI Assist</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {currentLogEntries.map((entry) => (
                  <tr key={entry.id} className="hover:bg-slate-50">
                    <td className="py-2.5 px-3 font-mono text-slate-400">
                      {entry.line_number}
                    </td>
                    <td className="py-2.5 px-3 font-mono text-slate-500 whitespace-nowrap">
                      {entry.time}
                    </td>
                    <td className="py-2.5 px-3 font-mono font-bold text-slate-700">
                      {entry.component}
                    </td>
                    <td className="py-2.5 px-3 font-mono text-[11px] text-slate-600">
                      {entry.error_code || "—"}
                    </td>
                    <td className="py-2.5 px-3">
                      <StatusPill status={entry.severity} />
                    </td>
                    <td className="py-2.5 px-3 font-mono text-slate-800">
                      {entry.message}
                    </td>
                    <td className="py-2.5 px-3 text-right whitespace-nowrap">
                      {["CRITICAL", "ERROR", "WARNING"].includes(
                        entry.severity
                      ) && (
                        <button
                          onClick={() => {
                            onDiagnoseError(entry.message);
                            navigate("/ai-troubleshooting");
                          }}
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
          )}
        </div>
      </div>

      {/* Analysis History (SQLite Persisted) */}
      <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-3">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-sm font-bold text-slate-900">
              Saved Log Analysis History (SQLite)
            </h3>
            <p className="text-xs text-slate-500">
              Click any previous run to inspect saved entries, root causes, and export CSV/JSON.
            </p>
          </div>
          <button
            onClick={loadInitial}
            className="px-2.5 py-1 rounded bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 inline-flex items-center gap-1"
          >
            <RefreshCw className="w-3 h-3" />
            Refresh
          </button>
        </div>
        <div className="overflow-x-auto border border-slate-200 rounded-md">
          {history.length === 0 ? (
            <EmptyState
              title="No saved log analyses yet"
              description="Upload a file or select a sample preset above to persist your first analysis."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2 px-3">ID</th>
                  <th className="py-2 px-3">File / Preset</th>
                  <th className="py-2 px-3">Category</th>
                  <th className="py-2 px-3">Provenance</th>
                  <th className="py-2 px-3">Crit / Err / Warn</th>
                  <th className="py-2 px-3">Analyzed</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 font-mono">
                {history.map((item) => (
                  <tr
                    key={item.id}
                    onClick={() => handleSelectHistoryRow(item.id)}
                    className={`cursor-pointer hover:bg-blue-50/50 ${
                      activeLog?.id === item.id ? "bg-blue-50/70" : ""
                    }`}
                  >
                    <td className="py-2 px-3 text-slate-500">#{item.id}</td>
                    <td className="py-2 px-3 font-bold text-slate-800">
                      {item.filename}
                    </td>
                    <td className="py-2 px-3 font-sans text-slate-600">
                      {item.log_category}
                    </td>
                    <td className="py-2 px-3 font-sans">
                      <DataSourceBadge
                        type={
                          item.provenance === "USER_UPLOADED_LOG"
                            ? "user"
                            : "simulated"
                        }
                        compact
                      />
                    </td>
                    <td className="py-2 px-3">
                      <span className="text-rose-700 font-bold">
                        {item.critical}
                      </span>{" "}
                      /{" "}
                      <span className="text-orange-700 font-bold">
                        {item.error}
                      </span>{" "}
                      /{" "}
                      <span className="text-amber-700 font-bold">
                        {item.warning}
                      </span>
                    </td>
                    <td className="py-2 px-3 text-slate-500">
                      {item.analyzedAt}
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
