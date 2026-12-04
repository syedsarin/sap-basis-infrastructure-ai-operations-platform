import { useState } from "react";
import { Info } from "lucide-react";
import Sidebar from "./Sidebar";
import TopHeader from "./TopHeader";
import ToastNotification from "../common/ToastNotification";
import ConsoleModal from "../common/ConsoleModal";

export default function AppShell({
  children,
  backendHealth,
  onRefreshHealth,
  alerts,
  hostLabel,
  onDiagnoseAlert,
  toastMessage,
  activeConsoleItem,
  onCloseConsole,
}) {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex font-sans antialiased">
      <Sidebar
        mobileMenuOpen={mobileMenuOpen}
        onCloseMobile={() => setMobileMenuOpen(false)}
        backendHealth={backendHealth}
        onRefreshHealth={onRefreshHealth}
      />

      {mobileMenuOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/50 lg:hidden"
          onClick={() => setMobileMenuOpen(false)}
        />
      )}

      <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
        <TopHeader
          onOpenMobile={() => setMobileMenuOpen(true)}
          alerts={alerts}
          hostLabel={hostLabel}
          onDiagnoseAlert={onDiagnoseAlert}
        />

        {/* Data Provenance Strip */}
        <div className="bg-slate-100 border-b border-slate-200 px-4 sm:px-6 py-2 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
          <div className="flex items-center gap-2">
            <Info className="w-3.5 h-3.5 text-blue-600 shrink-0" />
            <span>
              <strong>Local Operations Lab:</strong> Strict separation between{" "}
              <span className="text-blue-700 font-semibold">
                REAL WINDOWS DATA
              </span>{" "}
              and{" "}
              <span className="text-amber-800 font-semibold">
                SIMULATED DATA (SAP S4H)
              </span>
              .
            </span>
          </div>
          <span className="font-mono text-[11px] text-slate-500">
            Backend:{" "}
            {backendHealth?.status === "ok"
              ? `Connected (${backendHealth.version})`
              : "Checking / Offline"}
          </span>
        </div>

        <main className="flex-1 p-4 sm:p-6 max-w-[1440px] w-full mx-auto space-y-6">
          {children}
        </main>
      </div>

      <ConsoleModal item={activeConsoleItem} onClose={onCloseConsole} />
      <ToastNotification message={toastMessage} />
    </div>
  );
}
