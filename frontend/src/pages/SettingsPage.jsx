import { useEffect, useState } from "react";
import { CheckCircle2, Lock, Sliders } from "lucide-react";
import { platformApi } from "../api/platformApi";
import DataSourceBadge from "../components/common/DataSourceBadge";
import SectionHeader from "../components/common/SectionHeader";

export default function SettingsPage({
  hostLabel,
  onUpdateHostLabel,
  onUpdatePollingInterval,
  onToast,
}) {
  const [localHostLabel, setLocalHostLabel] = useState(hostLabel);
  const [pollingInterval, setPollingInterval] = useState("10");
  const [cpuWarnThreshold, setCpuWarnThreshold] = useState(75);
  const [ramWarnThreshold, setRamWarnThreshold] = useState(80);
  const [diskWarnThreshold, setDiskWarnThreshold] = useState(85);
  const [openaiConfigured, setOpenaiConfigured] = useState(false);
  const [settingsSaved, setSettingsSaved] = useState(false);

  useEffect(() => {
    let active = true;
    platformApi
      .getSettings()
      .then((res) => {
        if (!active) return;
        if (res.host_label) setLocalHostLabel(res.host_label);
        if (res.polling_interval_seconds)
          setPollingInterval(String(res.polling_interval_seconds));
        if (res.cpu_warn_threshold) setCpuWarnThreshold(res.cpu_warn_threshold);
        if (res.ram_warn_threshold) setRamWarnThreshold(res.ram_warn_threshold);
        if (res.disk_warn_threshold)
          setDiskWarnThreshold(res.disk_warn_threshold);
        setOpenaiConfigured(Boolean(res.openai_configured));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  async function handleSave() {
    const payload = {
      host_label: localHostLabel.trim() || "Local Windows 11",
      polling_interval_seconds: Number(pollingInterval),
      cpu_warn_threshold: cpuWarnThreshold,
      ram_warn_threshold: ramWarnThreshold,
      disk_warn_threshold: diskWarnThreshold,
    };

    try {
      await platformApi.updateSettings(payload);
      onToast("Settings saved to SQLite database");
    } catch {
      onToast("Settings applied in browser session (backend persistence starts Stage 6)");
    }

    onUpdateHostLabel(payload.host_label);
    onUpdatePollingInterval?.(payload.polling_interval_seconds);
    setSettingsSaved(true);
    setTimeout(() => setSettingsSaved(false), 3000);
  }

  return (
    <div className="space-y-6">
      <SectionHeader
        title="Platform & Lab Settings"
        subtitle="Configure local Windows monitoring thresholds, polling interval, and verify backend AI engine status."
        sourceType="system"
      />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Local Environment Configuration */}
        <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
          <div className="flex items-center justify-between border-b border-slate-100 pb-2.5">
            <h3 className="text-sm font-bold text-slate-900">
              Local Windows Agent Configuration
            </h3>
            <DataSourceBadge type="local" compact />
          </div>
          <div className="space-y-3 text-xs">
            <div>
              <label className="block font-semibold text-slate-700 mb-1">
                Local Lab Host Label
              </label>
              <input
                type="text"
                value={localHostLabel}
                onChange={(e) => setLocalHostLabel(e.target.value)}
                className="w-full rounded-md border border-slate-300 px-3 py-1.5 font-mono text-slate-800 focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-700 mb-1">
                Telemetry Polling Interval
              </label>
              <select
                value={pollingInterval}
                onChange={(e) => setPollingInterval(e.target.value)}
                className="w-full rounded-md border border-slate-300 px-3 py-1.5 text-slate-800 focus:outline-none focus:ring-2 focus:ring-blue-500"
              >
                <option value="5">Every 5 seconds (High Resolution)</option>
                <option value="10">Every 10 seconds (Balanced Default)</option>
                <option value="30">Every 30 seconds (Low Overhead)</option>
              </select>
            </div>
            <div className="p-3 rounded-md bg-slate-50 border border-slate-200 flex items-start gap-2.5">
              <Lock className="w-4 h-4 text-slate-500 shrink-0 mt-0.5" />
              <div>
                <div className="font-semibold text-slate-800">
                  AI Engine Status:{" "}
                  <span className="font-mono text-blue-700">
                    {openaiConfigured
                      ? "OpenAI API Configured (OPENAI_API_KEY)"
                      : "Rule-Based Fallback Active"}
                  </span>
                </div>
                <p className="text-[11px] text-slate-500 mt-0.5">
                  API keys are never stored in SQLite or exposed to the React frontend. Configure optional keys via the{" "}
                  <code className="font-mono">OPENAI_API_KEY</code> environment variable.
                </p>
              </div>
            </div>
          </div>
        </div>

        {/* Alert Thresholds */}
        <div className="bg-white p-5 rounded-lg border border-slate-200 space-y-4">
          <div className="flex items-center justify-between border-b border-slate-100 pb-2.5">
            <h3 className="text-sm font-bold text-slate-900">
              Monitoring &amp; Alert Thresholds
            </h3>
            <Sliders className="w-4 h-4 text-slate-400" />
          </div>
          <div className="space-y-4 text-xs">
            <div>
              <div className="flex justify-between font-semibold text-slate-700 mb-1">
                <span>Windows CPU Warning Threshold</span>
                <span className="font-mono text-blue-600">
                  {cpuWarnThreshold}%
                </span>
              </div>
              <input
                type="range"
                min="50"
                max="95"
                value={cpuWarnThreshold}
                onChange={(e) => setCpuWarnThreshold(Number(e.target.value))}
                className="w-full accent-blue-600"
              />
            </div>

            <div>
              <div className="flex justify-between font-semibold text-slate-700 mb-1">
                <span>Windows RAM Warning Threshold</span>
                <span className="font-mono text-blue-600">
                  {ramWarnThreshold}%
                </span>
              </div>
              <input
                type="range"
                min="50"
                max="95"
                value={ramWarnThreshold}
                onChange={(e) => setRamWarnThreshold(Number(e.target.value))}
                className="w-full accent-blue-600"
              />
            </div>

            <div>
              <div className="flex justify-between font-semibold text-slate-700 mb-1">
                <span>Windows Disk Warning Threshold</span>
                <span className="font-mono text-blue-600">
                  {diskWarnThreshold}%
                </span>
              </div>
              <input
                type="range"
                min="50"
                max="95"
                value={diskWarnThreshold}
                onChange={(e) => setDiskWarnThreshold(Number(e.target.value))}
                className="w-full accent-blue-600"
              />
            </div>
          </div>
        </div>
      </div>

      <div className="flex items-center justify-end gap-3">
        {settingsSaved && (
          <span className="text-xs font-semibold text-emerald-700 flex items-center gap-1">
            <CheckCircle2 className="w-4 h-4" /> Settings updated
          </span>
        )}
        <button
          onClick={handleSave}
          className="px-4 py-2 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold"
        >
          Save Configuration
        </button>
      </div>
    </div>
  );
}
