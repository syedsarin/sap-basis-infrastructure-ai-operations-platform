import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { CheckCircle2, Info, ShieldAlert, Sparkles } from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import ErrorBanner from "../components/common/ErrorBanner";
import LoadingState from "../components/common/LoadingState";
import SectionHeader from "../components/common/SectionHeader";

export default function AiTroubleshootingPage({
  initialErrorText = "TSV_TNEW_PAGE_ALLOC_FAILED",
  onToast,
}) {
  const navigate = useNavigate();
  const [aiQuery, setAiQuery] = useState(initialErrorText);
  const [cases, setCases] = useState([]);
  const [diagnosis, setDiagnosis] = useState(null);
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState("");
  const [checkedSteps, setCheckedSteps] = useState({});

  const runDiagnosis = useCallback(
    async (queryText, showNotice = false) => {
      const text = (queryText || "").trim();
      if (text.length < 2) {
        setError("Please enter at least 2 characters describing an SAP error.");
        return;
      }
      setAnalyzing(true);
      setError("");
      try {
        const res = await platformApi.troubleshootError(text);
        setDiagnosis(res);
        setCheckedSteps({});
        if (showNotice) {
          onToast("Diagnostic analysis refreshed");
        }
      } catch (err) {
        setError(err.message || "Unable to reach AI troubleshooting endpoint.");
      } finally {
        setAnalyzing(false);
      }
    },
    [onToast]
  );

  useEffect(() => {
    platformApi
      .getAiCases()
      .then((res) => setCases(res?.cases || []))
      .catch(() => {});
  }, []);

  useEffect(() => {
    const query = initialErrorText || "TSV_TNEW_PAGE_ALLOC_FAILED";
    setAiQuery(query);
    runDiagnosis(query, false);
  }, [initialErrorText, runDiagnosis]);

  const routeForTcode = (code) => {
    if (code === "SM50") return "/work-processes";
    if (code === "SM37") return "/background-jobs";
    if (code === "SM59") return "/rfc-connections";
    return null;
  };

  return (
    <div className="space-y-6">
      <SectionHeader
        title="AI Troubleshooting Assistant"
        subtitle="Beginner-friendly SAP Basis error explanations, facts vs. probable causes, T-code relevance, and safe corrective guidance."
        sourceType="ai"
      />

      {/* Advisory Verification Banner */}
      <div className="bg-purple-50 border border-purple-200 rounded-lg px-4 py-3 flex items-start gap-3 text-xs text-purple-900">
        <ShieldAlert className="w-4 h-4 text-purple-700 shrink-0 mt-0.5" />
        <div>
          <span className="font-bold">AI ADVISORY — VERIFICATION REQUIRED:</span>{" "}
          {diagnosis?.disclaimer ||
            "AI and rule-based recommendations are advisory only and require verification by a qualified SAP Basis administrator before applying changes."}
        </div>
      </div>

      {/* Error Input & Preset Selector */}
      <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-2">
          <label className="text-xs font-bold uppercase tracking-wider text-slate-700">
            SAP Error Signature, Short Dump, or Log Trace Snippet
          </label>
          <div className="flex flex-wrap items-center gap-1.5">
            <span className="text-[11px] text-slate-500">Sample KB cases:</span>
            {cases.map((kb) => (
              <button
                key={kb.key}
                onClick={() => {
                  setAiQuery(kb.key);
                  runDiagnosis(kb.key, false);
                }}
                className={`px-2 py-0.5 rounded font-mono text-[11px] border ${
                  diagnosis?.matched_key === kb.key
                    ? "bg-blue-50 border-blue-400 text-blue-700 font-semibold"
                    : "bg-slate-50 border-slate-200 text-slate-600 hover:bg-slate-100"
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
            placeholder="Paste ABAP runtime error, ST22 header, SM21 message, or HANA SQL error..."
          />
          <button
            onClick={() => runDiagnosis(aiQuery, true)}
            disabled={analyzing}
            className="px-5 py-2.5 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold flex items-center justify-center gap-2 shrink-0"
          >
            <Sparkles className="w-4 h-4" />
            {analyzing ? "Analyzing..." : "Analyze Incident"}
          </button>
        </div>
      </div>

      {analyzing && <LoadingState label="Generating structured Basis diagnostic..." />}
      {error && (
        <ErrorBanner
          variant="error"
          title="Diagnostic Input Error"
          message={error}
        />
      )}

      {/* Structured Diagnostic Output */}
      {diagnosis && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <div className="lg:col-span-8 space-y-6">
            <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
                <div className="flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-blue-600" />
                  <h3 className="text-sm font-bold text-slate-900">
                    {diagnosis.title}
                  </h3>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <DataSourceBadge type="ai" compact />
                  <span className="text-[11px] font-mono px-2 py-0.5 rounded bg-slate-100 text-slate-700 border border-slate-200">
                    {diagnosis.engine_mode === "openai"
                      ? "OPENAI API"
                      : "RULE-BASED ENGINE"}
                  </span>
                  <span className="text-[11px] font-mono px-2 py-0.5 rounded bg-blue-50 text-blue-700 border border-blue-200">
                    Confidence: {diagnosis.confidence_level}
                  </span>
                </div>
              </div>

              <div>
                <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Simple Error Explanation
                </div>
                <p className="text-xs text-slate-600 leading-relaxed">
                  {diagnosis.explanation}
                </p>
              </div>

              {diagnosis.potential_impact && (
                <div className="p-3 rounded-md bg-amber-50/70 border border-amber-200 text-xs">
                  <span className="font-bold text-amber-900">Potential Impact: </span>
                  <span className="text-amber-900">{diagnosis.potential_impact}</span>
                </div>
              )}

              {/* Detected Facts vs Possible Root Causes */}
              {(diagnosis.detected_facts || []).length > 0 && (
                <div>
                  <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5 flex items-center gap-1.5">
                    <Info className="w-3.5 h-3.5 text-blue-600" />
                    Observed Facts from Input
                  </div>
                  <ul className="list-disc pl-4 space-y-1 text-xs text-slate-600">
                    {diagnosis.detected_facts.map((fact, idx) => (
                      <li key={idx}>{fact}</li>
                    ))}
                  </ul>
                </div>
              )}

              <div>
                <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                  Possible Root Causes (Advisory — Not Definitive)
                </div>
                <div className="space-y-2">
                  {(diagnosis.possible_root_causes || []).map((rc, idx) => (
                    <div
                      key={idx}
                      className="p-3 rounded-md bg-slate-50 border border-slate-200 flex items-start justify-between gap-3"
                    >
                      <span className="text-xs text-slate-800">{rc.cause}</span>
                      <span className="font-mono text-[11px] font-bold px-2 py-0.5 rounded bg-blue-100 text-blue-800 shrink-0">
                        {rc.confidence}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            </div>

            <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
              <div>
                <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-2.5">
                  Recommended Investigation Steps
                </div>
                <ol className="space-y-2.5 text-xs text-slate-700">
                  {(diagnosis.recommended_steps || []).map((step, i) => (
                    <li key={i} className="flex items-start gap-3">
                      <span className="w-5 h-5 rounded-full bg-slate-900 text-white font-mono text-[11px] flex items-center justify-center shrink-0 mt-0.5">
                        {i + 1}
                      </span>
                      <span className="leading-relaxed">{step}</span>
                    </li>
                  ))}
                </ol>
              </div>

              {(diagnosis.safe_corrective_actions || []).length > 0 && (
                <div className="pt-3 border-t border-slate-100">
                  <div className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                    Safe Corrective Actions
                  </div>
                  <ul className="list-disc pl-4 space-y-1.5 text-xs text-slate-700">
                    {diagnosis.safe_corrective_actions.map((act, idx) => (
                      <li key={idx}>{act}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          </div>

          {/* Right Sidebar: Relevant T-Codes + Verification Checklist */}
          <div className="lg:col-span-4 space-y-4">
            <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
              <div className="text-xs font-bold text-slate-700 uppercase tracking-wider">
                Suggested SAP Transaction Codes
              </div>
              <div className="space-y-2">
                {(diagnosis.relevant_tcodes || []).map((tc) => {
                  const simRoute = routeForTcode(tc.code);
                  return (
                    <div
                      key={tc.code}
                      className="p-3 rounded-md bg-slate-50 border border-slate-200 space-y-1"
                    >
                      <div className="flex items-center justify-between">
                        <div>
                          <span className="font-mono text-xs font-bold text-blue-700">
                            {tc.code}
                          </span>
                          <span className="text-[11px] text-slate-700 ml-2 font-medium">
                            {tc.description}
                          </span>
                        </div>
                        {simRoute && (
                          <button
                            onClick={() => navigate(simRoute)}
                            className="text-[11px] text-blue-600 hover:underline font-semibold shrink-0"
                          >
                            Open Sim →
                          </button>
                        )}
                      </div>
                      {tc.relevance && (
                        <p className="text-[11px] text-slate-500">
                          Why relevant: {tc.relevance}
                        </p>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>

            <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-3">
              <div className="flex items-center gap-1.5 text-xs font-bold text-slate-700 uppercase tracking-wider">
                <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                Verification Checklist
              </div>
              <div className="space-y-2">
                {(diagnosis.verification_checklist || []).map((item, idx) => (
                  <label
                    key={idx}
                    className="flex items-start gap-2.5 p-2.5 rounded-md bg-slate-50 border border-slate-200 text-xs text-slate-700 cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={Boolean(checkedSteps[idx])}
                      onChange={() =>
                        setCheckedSteps((prev) => ({
                          ...prev,
                          [idx]: !prev[idx],
                        }))
                      }
                      className="mt-0.5 accent-blue-600"
                    />
                    <span
                      className={
                        checkedSteps[idx] ? "line-through text-slate-400" : ""
                      }
                    >
                      {item}
                    </span>
                  </label>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
