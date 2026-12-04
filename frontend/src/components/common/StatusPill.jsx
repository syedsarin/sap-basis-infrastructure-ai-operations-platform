export default function StatusPill({ status }) {
  const normalized = (status || "").toLowerCase();
  let styles = "bg-slate-100 text-slate-700 border-slate-200";
  let dot = "bg-slate-500";

  if (
    [
      "running",
      "active",
      "online",
      "connected",
      "finished",
      "successful",
      "success",
      "ready",
      "ok",
      "healthy",
    ].includes(normalized)
  ) {
    styles = "bg-emerald-50 text-emerald-700 border-emerald-200";
    dot = "bg-emerald-500";
  } else if (
    ["warning", "latency warning", "priv", "degraded", "on hold"].includes(
      normalized
    )
  ) {
    styles = "bg-amber-50 text-amber-800 border-amber-200";
    dot = "bg-amber-500";
  } else if (
    [
      "failed",
      "cancelled",
      "critical",
      "error",
      "stopped",
      "timeout",
    ].includes(normalized)
  ) {
    styles = "bg-rose-50 text-rose-700 border-rose-200";
    dot = "bg-rose-600";
  } else if (
    ["waiting", "info", "scheduled", "released"].includes(normalized)
  ) {
    styles = "bg-sky-50 text-sky-700 border-sky-200";
    dot = "bg-sky-500";
  }

  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border ${styles}`}
    >
      <span className={`w-1.5 h-1.5 rounded-full ${dot}`} />
      {status}
    </span>
  );
}
