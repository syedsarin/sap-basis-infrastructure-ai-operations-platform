import { RefreshCw } from "lucide-react";

export default function LoadingState({ label = "Loading data..." }) {
  return (
    <div className="bg-white rounded-lg border border-slate-200 p-6 shadow-xs flex items-center justify-center gap-2.5 text-xs text-slate-500">
      <RefreshCw className="w-4 h-4 animate-spin text-blue-600" />
      <span>{label}</span>
    </div>
  );
}
