import { useCallback, useEffect, useState } from "react";
import { Download, Eye, RefreshCw } from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";

const REPORT_CATEGORIES = [
  "ALL",
  "Windows Infrastructure Report",
  "SAP Environment Report",
  "SAP Log Analysis Report",
  "AI Troubleshooting Report",
  "Alerts Report",
  "Automation Execution Report",
];

export default function ReportsPage({ onToast }) {
  const [reportCategory, setReportCategory] = useState("ALL");
  const [generateCategory, setGenerateCategory] = useState(
    "Windows Infrastructure Report"
  );
  const [reports, setReports] = useState([]);
  const [selectedReport, setSelectedReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);
  const [error, setError] = useState("");

  const loadReports = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const res = await platformApi.getReports("ALL");
      const list = res?.reports || [];
      setReports(list);
      if (list.length > 0) {
        setSelectedReport((prev) =>
          prev ? list.find((r) => r.id === prev.id) || list[0] : list[0]
        );
      }
    } catch (err) {
      setError(err.message || "Unable to fetch consolidated reports.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadReports();
  }, [loadReports]);

  async function handleGenerateReport() {
    setGenerating(true);
    setError("");
    try {
      const targetCat =
        reportCategory === "ALL" ? generateCategory : reportCategory;
      const created = await platformApi.generateReport(targetCat);
      setReports((prev) => [created, ...prev]);
      setSelectedReport(created);
      onToast(`Generated snapshot report ${created.id}`);
    } catch (err) {
      setError(err.message || "Failed to generate report snapshot.");
    } finally {
      setGenerating(false);
    }
  }

  async function handleExport(rep, format) {
    try {
      await platformApi.exportReport(rep.id, format);
      onToast(`Downloaded ${rep.id}.${format}`);
    } catch (err) {
      setError(err.message || `Failed to export ${rep.id}.${format}.`);
    }
  }

  const filteredReports = reports.filter(
    (r) => reportCategory === "ALL" || r.category === reportCategory
  );

  return (
    <div className="space-y-6">
      <SectionHeader
        title="Consolidated Operations Reports"
        subtitle="Real CSV and JSON reports generated from persisted SQLite metrics, SAP simulator data, logs, AI digests, alerts, and automation runs."
        sourceType="hybrid"
        rightSlot={
          <div className="flex flex-wrap items-center gap-2">
            <select
              value={generateCategory}
              onChange={(e) => setGenerateCategory(e.target.value)}
              className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-700"
            >
              {REPORT_CATEGORIES.filter((c) => c !== "ALL").map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
            <button
              onClick={handleGenerateReport}
              disabled={generating}
              className="px-3.5 py-1.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold disabled:opacity-60"
            >
              {generating ? "Generating..." : "+ Generate Snapshot"}
            </button>
            <button
              onClick={loadReports}
              className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 inline-flex items-center gap-1"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
          </div>
        }
      />

      {loading && <LoadingState label="Building consolidated SQLite reports..." />}
      {error && (
        <ErrorBanner
          variant="error"
          title="Reports Error"
          message={error}
          onRetry={loadReports}
        />
      )}

      {/* Category Filter */}
      <div className="flex flex-wrap gap-2">
        {REPORT_CATEGORIES.map((cat) => (
          <button
            key={cat}
            onClick={() => setReportCategory(cat)}
            className={`px-3 py-1.5 rounded-md text-xs font-semibold border ${
              reportCategory === cat
                ? "bg-slate-900 text-white border-slate-900"
                : "bg-white text-slate-700 border-slate-300 hover:bg-slate-50"
            }`}
          >
            {cat}
          </button>
        ))}
      </div>

      {/* Reports Table */}
      <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          {filteredReports.length === 0 ? (
            <EmptyState
              title="No reports in this category"
              description="Generate a snapshot or switch category filters."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2.5 px-3">Report ID</th>
                  <th className="py-2.5 px-3">Report Name &amp; Summary</th>
                  <th className="py-2.5 px-3">Category</th>
                  <th className="py-2.5 px-3">Provenance</th>
                  <th className="py-2.5 px-3">Records</th>
                  <th className="py-2.5 px-3">Generated</th>
                  <th className="py-2.5 px-3 text-right">Actions &amp; Export</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredReports.map((rep) => (
                  <tr
                    key={rep.id}
                    className={
                      selectedReport?.id === rep.id
                        ? "bg-blue-50/50"
                        : "hover:bg-slate-50"
                    }
                  >
                    <td className="py-3 px-3 font-mono font-semibold text-slate-600 whitespace-nowrap">
                      {rep.id}
                    </td>
                    <td className="py-3 px-3">
                      <div className="font-semibold text-slate-900">
                        {rep.title}
                      </div>
                      <div className="text-[11px] text-slate-500 mt-0.5 max-w-md">
                        {rep.summary}
                      </div>
                    </td>
                    <td className="py-3 px-3 text-slate-600">{rep.category}</td>
                    <td className="py-3 px-3">
                      <DataSourceBadge type={rep.provenance || rep.source} compact />
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-700">
                      {rep.record_count}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-500 whitespace-nowrap">
                      {rep.date}
                    </td>
                    <td className="py-3 px-3 text-right space-x-1.5 whitespace-nowrap">
                      <button
                        onClick={() => setSelectedReport(rep)}
                        className="px-2.5 py-1 rounded bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-semibold inline-flex items-center gap-1"
                      >
                        <Eye className="w-3 h-3" />
                        Inspect
                      </button>
                      <button
                        onClick={() => handleExport(rep, "csv")}
                        className="px-2.5 py-1 rounded bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-[11px] font-semibold inline-flex items-center gap-1"
                      >
                        <Download className="w-3 h-3" />
                        CSV
                      </button>
                      <button
                        onClick={() => handleExport(rep, "json")}
                        className="px-2.5 py-1 rounded bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-[11px] font-semibold inline-flex items-center gap-1"
                      >
                        <Download className="w-3 h-3" />
                        JSON
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>

      {/* Selected Report Persisted Records Preview */}
      {selectedReport && (
        <div className="bg-white rounded-lg border border-slate-200 p-5 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-2.5">
            <div className="flex items-center gap-2">
              <h3 className="text-sm font-bold text-slate-900">
                Report Preview: {selectedReport.title}
              </h3>
              <DataSourceBadge
                type={selectedReport.provenance || selectedReport.source}
                compact
              />
            </div>
            <span className="font-mono text-xs text-slate-500">
              {selectedReport.record_count} record(s) • {selectedReport.date}
            </span>
          </div>
          <p className="text-xs text-slate-600">{selectedReport.summary}</p>
          {selectedReport.records && selectedReport.records.length > 0 ? (
            <pre className="p-3 rounded-md bg-slate-950 text-slate-200 font-mono text-[11px] overflow-x-auto max-h-60 leading-relaxed">
              {JSON.stringify(selectedReport.records.slice(0, 10), null, 2)}
            </pre>
          ) : (
            <EmptyState
              title="No persisted records yet for this report"
              description="Run monitoring, log analysis, or automation scripts to populate persisted rows."
            />
          )}
        </div>
      )}
    </div>
  );
}
