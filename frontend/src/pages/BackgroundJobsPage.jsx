import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { RefreshCw, Search, Sparkles } from "lucide-react";
import { platformApi } from "../api/platformApi";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";

export default function BackgroundJobsPage({ onDiagnoseError, onOpenConsole }) {
  const navigate = useNavigate();
  const [jobStatusFilter, setJobStatusFilter] = useState("ALL");
  const [search, setSearch] = useState("");
  const [jobs, setJobs] = useState([]);
  const [statusCounts, setStatusCounts] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadJobs = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const res = await platformApi.getSapBackgroundJobs("ALL");
      setJobs(res?.jobs || []);
      setStatusCounts(res?.status_counts || {});
    } catch (err) {
      setError(err.message || "Failed to load simulated SM37 background jobs.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadJobs();
  }, [loadJobs]);

  const filteredJobs = useMemo(() => {
    return jobs.filter((job) => {
      const matchStatus =
        jobStatusFilter === "ALL" ||
        job.status.toUpperCase() === jobStatusFilter;
      const matchSearch =
        !search ||
        job.name.toLowerCase().includes(search.toLowerCase()) ||
        job.id.toLowerCase().includes(search.toLowerCase()) ||
        job.user.toLowerCase().includes(search.toLowerCase());
      return matchStatus && matchSearch;
    });
  }, [jobs, jobStatusFilter, search]);

  return (
    <div className="space-y-6">
      <SectionHeader
        title="Background Jobs Monitor (T-Code: SM37)"
        subtitle="Simulated SAP batch job execution history across Scheduled, Released, Active, Finished, and Cancelled states."
        sourceType="simulated"
        rightSlot={
          <button
            onClick={loadJobs}
            className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
            Refresh
          </button>
        }
      />

      {loading && <LoadingState label="Loading simulated SM37 background jobs..." />}
      {error && (
        <ErrorBanner
          title="SM37 Background Jobs Error"
          message={error}
          onRetry={loadJobs}
        />
      )}

      {/* Filter Pills + Search */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          {[
            { id: "ALL", label: `All (${jobs.length})` },
            { id: "SCHEDULED", label: `Scheduled (${statusCounts.Scheduled ?? 0})` },
            { id: "RELEASED", label: `Released (${statusCounts.Released ?? 0})` },
            { id: "ACTIVE", label: `Active (${statusCounts.Active ?? 0})` },
            { id: "FINISHED", label: `Finished (${statusCounts.Finished ?? 0})` },
            { id: "CANCELLED", label: `Cancelled (${statusCounts.Cancelled ?? 0})` },
          ].map((tab) => (
            <button
              key={tab.id}
              onClick={() => setJobStatusFilter(tab.id)}
              className={`px-3 py-1.5 rounded-md text-xs font-semibold border transition-colors ${
                jobStatusFilter === tab.id
                  ? "bg-blue-600 text-white border-blue-600"
                  : "bg-white text-slate-700 border-slate-300 hover:bg-slate-50"
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <div className="relative w-full sm:w-64">
          <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search job name, ID, or user..."
            className="w-full pl-8 pr-3 py-1.5 text-xs bg-white border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
          />
        </div>
      </div>

      {/* Jobs Table */}
      <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          {filteredJobs.length === 0 ? (
            <EmptyState
              title="No background jobs found"
              description="Adjust your status filter or search query."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2.5 px-3">Job Name</th>
                  <th className="py-2.5 px-3">Job ID</th>
                  <th className="py-2.5 px-3">User</th>
                  <th className="py-2.5 px-3">Start Condition</th>
                  <th className="py-2.5 px-3">Scheduled Start</th>
                  <th className="py-2.5 px-3">Duration</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredJobs.map((job) => (
                  <tr key={job.id} className="hover:bg-slate-50">
                    <td className="py-3 px-3">
                      <div className="font-mono font-bold text-slate-900">
                        {job.name}
                      </div>
                      {job.errorSnippet && (
                        <div className="text-[11px] text-rose-600 mt-1 max-w-md">
                          {job.errorSnippet}
                        </div>
                      )}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-500">
                      {job.id}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-600">
                      {job.user}
                    </td>
                    <td className="py-3 px-3 text-slate-600">
                      {job.startCondition}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-600">
                      {job.scheduledStart || job.startTime}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-700">
                      {job.duration}
                    </td>
                    <td className="py-3 px-3">
                      <StatusPill status={job.status} />
                    </td>
                    <td className="py-3 px-3 text-right whitespace-nowrap">
                      {job.status === "Cancelled" && job.errorSnippet ? (
                        <button
                          onClick={() => {
                            onDiagnoseError(job.errorSnippet);
                            navigate("/ai-troubleshooting");
                          }}
                          className="px-2.5 py-1 rounded bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-[11px] font-semibold inline-flex items-center gap-1"
                        >
                          <Sparkles className="w-3 h-3" />
                          AI Root Cause
                        </button>
                      ) : (
                        <button
                          onClick={() =>
                            onOpenConsole({
                              id: `SM37-${job.id}`,
                              name: `${job.name} (Simulated Spool & Job Log)`,
                              sourceType: "simulated",
                              output: `[${job.startTime}] Job ${job.name} (ID ${job.id}) user=${job.user} wp=${job.wp}\nStart Condition: ${job.startCondition}\nScheduled Start: ${job.scheduledStart}\nStatus: ${job.status}\nDuration: ${job.duration}\nEnd Time: ${job.endTime}`,
                            })
                          }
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
          )}
        </div>
      </div>
    </div>
  );
}
