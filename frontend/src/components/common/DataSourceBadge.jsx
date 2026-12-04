export default function DataSourceBadge({ type, compact = false }) {
  if (type === "local" || type === "REAL_WINDOWS_DATA") {
    return (
      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-blue-50 text-blue-700 border border-blue-200">
        <span className="w-1.5 h-1.5 rounded-full bg-blue-600" />
        {compact ? "REAL WINDOWS" : "REAL WINDOWS DATA"}
      </span>
    );
  }

  if (type === "simulated" || type === "SIMULATED_DATA") {
    return (
      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-amber-50 text-amber-800 border border-amber-300">
        <span className="w-1.5 h-1.5 rounded-full bg-amber-500" />
        {compact ? "SIMULATED" : "SIMULATED DATA"}
      </span>
    );
  }

  if (type === "ai" || type === "AI_ADVISORY") {
    return (
      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-purple-50 text-purple-700 border border-purple-200">
        <span className="w-1.5 h-1.5 rounded-full bg-purple-600" />
        AI ADVISORY
      </span>
    );
  }

  if (type === "user") {
    return (
      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-slate-100 text-slate-700 border border-slate-300">
        <span className="w-1.5 h-1.5 rounded-full bg-slate-600" />
        USER UPLOADED LOG
      </span>
    );
  }

  return (
    <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[11px] font-semibold tracking-wide bg-slate-100 text-slate-700 border border-slate-300">
      {type === "system" ? "SYSTEM" : "HYBRID LAB VIEW"}
    </span>
  );
}
