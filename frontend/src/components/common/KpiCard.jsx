import DataSourceBadge from "./DataSourceBadge";

export default function KpiCard({
  label,
  sourceType,
  value,
  subValue,
  subValueClass = "text-slate-500",
  progressPercent,
  barColorClass = "bg-blue-600",
  footer,
  borderClass = "border-slate-200",
}) {
  const clampedWidth =
    typeof progressPercent === "number"
      ? Math.max(0, Math.min(100, progressPercent))
      : 0;

  return (
    <div className={`bg-white rounded-lg border ${borderClass} p-4 shadow-xs`}>
      <div className="flex items-center justify-between gap-2 mb-2">
        <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
          {label}
        </span>
        {sourceType && <DataSourceBadge type={sourceType} compact />}
      </div>
      <div className="flex items-baseline justify-between gap-2 mt-2">
        <div className="text-2xl font-bold text-slate-900 font-mono">
          {value}
        </div>
        {subValue && (
          <span className={`text-xs font-mono ${subValueClass}`}>{subValue}</span>
        )}
      </div>
      {typeof progressPercent === "number" && (
        <div className="w-full bg-slate-100 h-1.5 rounded-full mt-3 overflow-hidden">
          <div
            className={`${barColorClass} h-full rounded-full transition-all duration-300`}
            style={{ width: `${clampedWidth}%` }}
          />
        </div>
      )}
      {footer && (
        <div className="text-[11px] text-slate-400 mt-2 font-mono">{footer}</div>
      )}
    </div>
  );
}
