import { Inbox } from "lucide-react";

export default function EmptyState({
  title = "No matching records",
  description = "Try adjusting your filters or search criteria.",
  action,
}) {
  return (
    <div className="py-10 px-4 text-center flex flex-col items-center justify-center">
      <div className="w-9 h-9 rounded-full bg-slate-100 text-slate-400 flex items-center justify-center mb-2">
        <Inbox className="w-4 h-4" />
      </div>
      <div className="text-xs font-semibold text-slate-800">{title}</div>
      <p className="text-xs text-slate-500 mt-1 max-w-sm">{description}</p>
      {action && <div className="mt-3">{action}</div>}
    </div>
  );
}
