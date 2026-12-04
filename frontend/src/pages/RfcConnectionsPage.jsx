import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { RefreshCw, Search } from "lucide-react";
import { platformApi } from "../api/platformApi";
import EmptyState from "../components/common/EmptyState";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";
import StatusPill from "../components/common/StatusPill";

export default function RfcConnectionsPage({ onDiagnoseError, onToast }) {
  const navigate = useNavigate();
  const [rfcList, setRfcList] = useState([]);
  const [testingRfc, setTestingRfc] = useState(null);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadRfcs = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const res = await platformApi.getSapRfcConnections();
      setRfcList(res?.connections || []);
    } catch (err) {
      setError(err.message || "Unable to fetch simulated SM59 RFC destinations.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadRfcs();
  }, [loadRfcs]);

  async function handleTestRfc(name) {
    setTestingRfc(name);
    setError("");
    try {
      const res = await platformApi.testSapRfcConnection(name);
      if (res?.connection) {
        setRfcList((prev) =>
          prev.map((item) => (item.name === name ? res.connection : item))
        );
      }
      onToast(res?.message || `Simulated SM59 connection test executed for ${name}`);
    } catch (err) {
      setError(err.message || `Failed to test simulated RFC ${name}`);
    } finally {
      setTestingRfc(null);
    }
  }

  const filtered = rfcList.filter(
    (rfc) =>
      rfc.name.toLowerCase().includes(search.toLowerCase()) ||
      (rfc.targetHost || rfc.destination || "")
        .toLowerCase()
        .includes(search.toLowerCase())
  );

  return (
    <div className="space-y-6">
      <SectionHeader
        title="RFC Connections Monitor (T-Code: SM59)"
        subtitle="Simulated ABAP, HTTP, and TCP/IP Remote Function Call destinations and gateway latency checks."
        sourceType="simulated"
        rightSlot={
          <div className="flex items-center gap-2">
            <div className="relative">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Filter RFC destination..."
                className="pl-8 pr-3 py-1.5 text-xs bg-white border border-slate-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>
            <button
              onClick={loadRfcs}
              className="px-3 py-1.5 rounded-md bg-white border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 flex items-center gap-1.5"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
          </div>
        }
      />

      {loading && <LoadingState label="Loading simulated SM59 RFC destinations..." />}
      {error && (
        <ErrorBanner
          title="SM59 RFC Simulator Error"
          message={error}
          onRetry={loadRfcs}
        />
      )}

      <div className="bg-white rounded-lg border border-slate-200 overflow-hidden shadow-xs">
        <div className="overflow-x-auto">
          {filtered.length === 0 ? (
            <EmptyState
              title="No matching RFC destinations"
              description="Try clearing the destination search filter."
            />
          ) : (
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-slate-500 font-semibold">
                  <th className="py-2.5 px-3">Destination Name</th>
                  <th className="py-2.5 px-3">Type</th>
                  <th className="py-2.5 px-3">Target Host</th>
                  <th className="py-2.5 px-3">SysNr / Client</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Last Test Result</th>
                  <th className="py-2.5 px-3 text-right">Diagnostics</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filtered.map((rfc) => (
                  <tr key={rfc.name} className="hover:bg-slate-50">
                    <td className="py-3 px-3">
                      <div className="font-mono font-bold text-slate-900">
                        {rfc.name}
                      </div>
                      <div className="text-[11px] text-slate-500 mt-0.5">
                        {rfc.details}
                      </div>
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-700">
                      {rfc.type}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-600">
                      {rfc.targetHost || rfc.destination}
                    </td>
                    <td className="py-3 px-3 font-mono text-slate-600">
                      {rfc.sysNr} / {rfc.client}
                    </td>
                    <td className="py-3 px-3">
                      <StatusPill status={rfc.status} />
                    </td>
                    <td className="py-3 px-3">
                      <div className="font-mono text-slate-800">
                        {rfc.lastTestResult}
                      </div>
                      <div className="text-[11px] text-slate-400">
                        Checked: {rfc.lastChecked}
                      </div>
                    </td>
                    <td className="py-3 px-3 text-right space-x-2 whitespace-nowrap">
                      <button
                        onClick={() => handleTestRfc(rfc.name)}
                        disabled={testingRfc === rfc.name}
                        className="px-2.5 py-1 rounded bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-[11px] font-semibold inline-flex items-center gap-1"
                      >
                        <RefreshCw
                          className={`w-3 h-3 ${
                            testingRfc === rfc.name
                              ? "animate-spin text-blue-600"
                              : ""
                          }`}
                        />
                        {testingRfc === rfc.name
                          ? "Testing..."
                          : "Test Connection"}
                      </button>
                      {rfc.status === "Failed" && (
                        <button
                          onClick={() => {
                            onDiagnoseError("RFC_COMMUNICATION_FAILURE");
                            navigate("/ai-troubleshooting");
                          }}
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
          )}
        </div>
      </div>
    </div>
  );
}
