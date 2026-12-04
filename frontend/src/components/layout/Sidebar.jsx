import { NavLink } from "react-router-dom";
import { X, Server } from "lucide-react";
import { NAV_GROUPS, NAV_ITEMS } from "../../data/navigation";

export default function Sidebar({
  mobileMenuOpen,
  onCloseMobile,
  backendHealth,
  onRefreshHealth,
}) {
  const isHealthy = backendHealth?.status === "ok";

  return (
    <aside
      className={`fixed inset-y-0 left-0 z-40 w-64 bg-slate-900 text-slate-200 border-r border-slate-800 flex flex-col transition-transform duration-200 lg:translate-x-0 ${
        mobileMenuOpen ? "translate-x-0" : "-translate-x-full"
      }`}
    >
      {/* Brand Header */}
      <div className="h-16 px-4 flex items-center justify-between border-b border-slate-800 shrink-0">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-md bg-blue-600 flex items-center justify-center text-white font-bold text-sm shadow-sm">
            SB
          </div>
          <div>
            <div className="text-sm font-bold text-white leading-tight tracking-tight">
              SAP Basis Ops
            </div>
            <div className="text-[11px] text-slate-400 font-mono">
              AI &amp; Infra Lab v0.1
            </div>
          </div>
        </div>
        <button
          onClick={onCloseMobile}
          className="lg:hidden p-1.5 text-slate-400 hover:text-white rounded"
          aria-label="Close navigation menu"
        >
          <X className="w-4 h-4" />
        </button>
      </div>

      {/* Navigation Links */}
      <nav className="flex-1 overflow-y-auto py-4 px-3 space-y-5">
        {NAV_GROUPS.map((group) => (
          <div key={group}>
            <div className="px-2.5 mb-1.5 text-[10px] font-semibold tracking-wider text-slate-400 uppercase flex items-center justify-between">
              <span>{group}</span>
              {group.includes("SIM") && (
                <span className="text-[9px] px-1.5 py-0.5 rounded bg-amber-500/15 text-amber-300 border border-amber-500/30">
                  SIMULATED
                </span>
              )}
            </div>
            <div className="space-y-0.5">
              {NAV_ITEMS.filter((item) => item.group === group).map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.id}
                    to={item.path}
                    end={item.path === "/"}
                    onClick={onCloseMobile}
                    className={({ isActive }) =>
                      `w-full flex items-center justify-between px-2.5 py-2 rounded-md text-xs font-medium transition-colors ${
                        isActive
                          ? "bg-blue-600 text-white shadow-sm"
                          : "text-slate-300 hover:bg-slate-800/80 hover:text-white"
                      }`
                    }
                  >
                    {({ isActive }) => (
                      <>
                        <span className="flex items-center gap-2.5 truncate">
                          <Icon
                            className={`w-4 h-4 shrink-0 ${
                              isActive ? "text-white" : "text-slate-400"
                            }`}
                          />
                          <span className="truncate">{item.label}</span>
                        </span>
                        {item.tcode && (
                          <span
                            className={`font-mono text-[10px] px-1.5 py-0.5 rounded ${
                              isActive
                                ? "bg-blue-700 text-blue-100"
                                : "bg-slate-800 text-slate-400"
                            }`}
                          >
                            {item.tcode}
                          </span>
                        )}
                      </>
                    )}
                  </NavLink>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      {/* Live Backend Status Footer */}
      <div className="p-3 border-t border-slate-800 bg-slate-950/50 shrink-0">
        <button
          onClick={onRefreshHealth}
          className="w-full flex items-center justify-between px-3 py-2 rounded-md bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-medium border border-slate-700 transition-colors"
          title="Click to re-check Spring Boot backend health"
        >
          <span className="flex items-center gap-2">
            <Server
              className={`w-3.5 h-3.5 ${
                isHealthy ? "text-emerald-400" : "text-amber-400"
              }`}
            />
            <span>Spring Boot API</span>
          </span>
          <span
            className={`font-mono text-[10px] px-1.5 py-0.5 rounded ${
              isHealthy
                ? "bg-emerald-500/15 text-emerald-300"
                : "bg-amber-500/15 text-amber-300"
            }`}
          >
            {isHealthy ? "ONLINE" : "CHECK"}
          </span>
        </button>
      </div>
    </aside>
  );
}
