import DataSourceBadge from "./DataSourceBadge";

export default function SectionHeader({ title, subtitle, sourceType, rightSlot }) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 pb-4 border-b border-slate-200">
      <div>
        <div className="flex flex-wrap items-center gap-2.5">
          <h1 className="text-xl font-bold text-slate-900 tracking-tight">
            {title}
          </h1>
          {sourceType && <DataSourceBadge type={sourceType} />}
        </div>
        {subtitle && <p className="text-sm text-slate-500 mt-1">{subtitle}</p>}
      </div>
      {rightSlot && (
        <div className="flex items-center gap-2 shrink-0">{rightSlot}</div>
      )}
    </div>
  );
}
