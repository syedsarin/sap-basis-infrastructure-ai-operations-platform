import { AlertTriangle, RefreshCw } from "lucide-react";

export default function ErrorBanner({
  title = "Backend endpoint unavailable",
  message,
  onRetry,
  variant = "warning",
}) {
  const isError = variant === "error";
  const boxClass = isError
    ? "bg-rose-50 border-rose-200 text-rose-800"
    : "bg-amber-50 border-amber-200 text-amber-900";

  return (
    <div
      className={`rounded-lg border px-4 py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs ${boxClass}`}
    >
      <div className="flex items-start gap-2.5">
        <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
        <div>
          <div className="font-semibold">{title}</div>
          {message && <p className="opacity-90 mt-0.5">{message}</p>}
        </div>
      </div>
      {onRetry && (
        <button
          onClick={onRetry}
          className="px-3 py-1.5 rounded-md bg-white hover:bg-slate-50 text-slate-800 border border-slate-300 font-semibold inline-flex items-center gap-1.5 shrink-0 self-start sm:self-center"
        >
          <RefreshCw className="w-3.5 h-3.5" />
          Retry
        </button>
      )}
    </div>
  );
}
