import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Bell, Menu } from "lucide-react";

export default function TopHeader({
  onOpenMobile,
  alerts = [],
  hostLabel = "Local Windows 11",
  onDiagnoseAlert,
}) {
  const [showNotifications, setShowNotifications] = useState(false);
  const navigate = useNavigate();

  return (
    <header className="sticky top-0 z-20 h-16 bg-white border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between gap-4">
      <div className="flex items-center gap-3 min-w-0">
        <button
          onClick={onOpenMobile}
          className="lg:hidden p-2 rounded-md text-slate-600 hover:bg-slate-100"
          aria-label="Open menu"
        >
          <Menu className="w-5 h-5" />
        </button>
        <div className="flex items-center gap-2.5 truncate">
          <span className="font-semibold text-sm sm:text-base text-slate-900 truncate">
            SAP Basis Infrastructure &amp; AI Operations Platform
          </span>
          <span className="hidden sm:inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded text-xs font-bold tracking-wider bg-slate-900 text-white font-mono">
            <span className="w-1.5 h-1.5 rounded-full bg-emerald-400" />
            LOCAL LAB
          </span>
        </div>
      </div>

      {/* Right Header Controls */}
      <div className="flex items-center gap-2 sm:gap-3 shrink-0">
        <div className="hidden xl:flex items-center gap-2 px-3 py-1.5 rounded-md bg-slate-50 border border-slate-200 text-xs">
          <span className="flex items-center gap-1 text-blue-700 font-medium">
            <span className="w-2 h-2 rounded-full bg-blue-600" />
            Host: REAL WINDOWS DATA
          </span>
          <span className="text-slate-300">|</span>
          <span className="flex items-center gap-1 text-amber-800 font-medium">
            <span className="w-2 h-2 rounded-full bg-amber-500" />
            SAP: SIMULATED DATA (S4H)
          </span>
        </div>

        {/* Notifications Bell */}
        <div className="relative">
          <button
            onClick={() => setShowNotifications((prev) => !prev)}
            className="relative p-2 rounded-md text-slate-600 hover:bg-slate-100 border border-transparent hover:border-slate-200"
            aria-label="Notifications"
          >
            <Bell className="w-4 h-4" />
            {alerts.length > 0 && (
              <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-rose-600" />
            )}
          </button>

          {showNotifications && (
            <div className="absolute right-0 mt-2 w-80 bg-white rounded-lg shadow-lg border border-slate-200 z-50 overflow-hidden">
              <div className="px-3.5 py-2.5 bg-slate-50 border-b border-slate-200 flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-800">
                  System Alerts ({alerts.length})
                </span>
                <button
                  onClick={() => setShowNotifications(false)}
                  className="text-xs text-blue-600 hover:underline"
                >
                  Close
                </button>
              </div>
              <div className="divide-y divide-slate-100 max-h-72 overflow-y-auto text-xs">
                {alerts.length === 0 ? (
                  <div className="p-4 text-center text-slate-500">
                    No active alerts.
                  </div>
                ) : (
                  alerts.map((al) => (
                    <div key={al.id} className="p-3 hover:bg-slate-50">
                      <div className="flex items-center justify-between mb-1">
                        <span
                          className={`font-semibold ${
                            al.severity === "Critical"
                              ? "text-rose-700"
                              : al.severity === "Warning"
                              ? "text-amber-700"
                              : "text-blue-700"
                          }`}
                        >
                          {al.severity.toUpperCase()} •{" "}
                          {al.sourceType === "local"
                            ? "REAL WINDOWS DATA"
                            : "SIMULATED DATA"}
                        </span>
                        <span className="font-mono text-[10px] text-slate-400">
                          {al.timestamp?.slice(11, 16) || al.timestamp}
                        </span>
                      </div>
                      <p className="text-slate-700">{al.message}</p>
                      {al.errorCode && (
                        <button
                          onClick={() => {
                            setShowNotifications(false);
                            onDiagnoseAlert?.(al.errorCode);
                            navigate("/ai-troubleshooting");
                          }}
                          className="mt-1.5 text-[11px] font-semibold text-blue-600 hover:underline"
                        >
                          Diagnose in AI Assistant →
                        </button>
                      )}
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </div>

        {/* User / Host Pill */}
        <div className="flex items-center gap-2 pl-2 border-l border-slate-200">
          <div className="w-8 h-8 rounded-full bg-slate-800 text-white flex items-center justify-center text-xs font-semibold">
            BA
          </div>
          <div className="hidden md:block text-left">
            <div className="text-xs font-semibold text-slate-800 leading-none">
              Basis Admin
            </div>
            <div className="text-[11px] font-mono text-slate-500 mt-0.5 truncate max-w-[130px]">
              {hostLabel}
            </div>
          </div>
        </div>
      </div>
    </header>
  );
}
