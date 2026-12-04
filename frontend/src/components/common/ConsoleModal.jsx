import { Terminal, X } from "lucide-react";
import DataSourceBadge from "./DataSourceBadge";

export default function ConsoleModal({ item, onClose }) {
  if (!item) return null;

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 flex items-center justify-center p-4">
      <div className="bg-white rounded-lg border border-slate-200 max-w-2xl w-full shadow-xl overflow-hidden">
        <div className="px-4 py-3 bg-slate-900 text-white flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Terminal className="w-4 h-4 text-blue-400" />
            <span className="text-xs font-bold font-mono">
              {item.id} — Execution Output
            </span>
          </div>
          <button
            onClick={onClose}
            className="text-slate-400 hover:text-white"
            aria-label="Close console"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="p-4 space-y-3">
          <div className="flex items-center justify-between text-xs gap-2">
            <span className="font-semibold text-slate-800">{item.name}</span>
            <DataSourceBadge type={item.sourceType} compact />
          </div>
          <pre className="p-3.5 rounded-md bg-slate-950 text-emerald-400 font-mono text-xs overflow-x-auto leading-relaxed whitespace-pre-wrap">
            {item.output}
          </pre>
        </div>
        <div className="px-4 py-2.5 bg-slate-50 border-t border-slate-200 flex justify-end">
          <button
            onClick={onClose}
            className="px-3.5 py-1.5 rounded bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold"
          >
            Close Console
          </button>
        </div>
      </div>
    </div>
  );
}
