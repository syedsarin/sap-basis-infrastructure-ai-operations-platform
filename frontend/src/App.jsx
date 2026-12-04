import { useCallback, useEffect, useState } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { platformApi } from "./api/platformApi";
import AppShell from "./components/layout/AppShell";
import AiTroubleshootingPage from "./pages/AiTroubleshootingPage";
import AutomationCenterPage from "./pages/AutomationCenterPage";
import BackgroundJobsPage from "./pages/BackgroundJobsPage";
import InfrastructurePage from "./pages/InfrastructurePage";
import LogAnalyzerPage from "./pages/LogAnalyzerPage";
import OverviewPage from "./pages/OverviewPage";
import ReportsPage from "./pages/ReportsPage";
import RfcConnectionsPage from "./pages/RfcConnectionsPage";
import SettingsPage from "./pages/SettingsPage";
import SimulatorPage from "./pages/SimulatorPage";
import WorkProcessesPage from "./pages/WorkProcessesPage";

function App() {
  const [backendHealth, setBackendHealth] = useState(null);
  const [simScenarioKey, setSimScenarioKey] = useState("healthy");
  const [aiErrorContext, setAiErrorContext] = useState(
    "TSV_TNEW_PAGE_ALLOC_FAILED"
  );
  const [hostLabel, setHostLabel] = useState("Local Windows 11");
  const [pollingIntervalSeconds, setPollingIntervalSeconds] = useState(10);
  const [headerAlerts, setHeaderAlerts] = useState([]);
  const [toastMessage, setToastMessage] = useState("");
  const [activeConsoleItem, setActiveConsoleItem] = useState(null);

  const triggerToast = useCallback((msg) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(""), 3500);
  }, []);

  const checkHealth = useCallback(async () => {
    try {
      const res = await platformApi.getHealth();
      setBackendHealth(res);
    } catch {
      setBackendHealth(null);
    }
  }, []);

  const refreshSettingsAndAlerts = useCallback(async () => {
    try {
      const [cfg, alertRes, sapOv] = await Promise.all([
        platformApi.getSettings(),
        platformApi.getAlerts(),
        platformApi.getSapOverview(),
      ]);
      if (cfg?.host_label) setHostLabel(cfg.host_label);
      if (cfg?.polling_interval_seconds) {
        setPollingIntervalSeconds(cfg.polling_interval_seconds);
      }
      if (sapOv?.scenario_id) {
        setSimScenarioKey(sapOv.scenario_id);
      } else if (cfg?.default_sap_scenario) {
        setSimScenarioKey(cfg.default_sap_scenario);
      }
      if (Array.isArray(alertRes?.alerts)) {
        setHeaderAlerts(alertRes.alerts);
      }
    } catch {
      // Fallback values remain active if backend is offline
    }
  }, []);

  useEffect(() => {
    checkHealth();
    refreshSettingsAndAlerts();
  }, [checkHealth, refreshSettingsAndAlerts]);

  const handleScenarioChange = async (scenarioId) => {
    setSimScenarioKey(scenarioId);
    try {
      const updated = await platformApi.setSapScenario(scenarioId);
      const alertRes = await platformApi.getAlerts();
      if (Array.isArray(alertRes?.alerts)) {
        setHeaderAlerts(alertRes.alerts);
      }
      return updated;
    } catch {
      return null;
    }
  };

  return (
    <BrowserRouter>
      <AppShell
        backendHealth={backendHealth}
        onRefreshHealth={() => {
          checkHealth();
          refreshSettingsAndAlerts();
          triggerToast("Checked backend health (/api/health)");
        }}
        alerts={headerAlerts}
        hostLabel={hostLabel}
        onDiagnoseAlert={(err) => setAiErrorContext(err)}
        toastMessage={toastMessage}
        activeConsoleItem={activeConsoleItem}
        onCloseConsole={() => setActiveConsoleItem(null)}
      >
        <Routes>
          <Route
            path="/"
            element={
              <OverviewPage
                simScenarioKey={simScenarioKey}
                onChangeScenario={handleScenarioChange}
                onDiagnoseError={setAiErrorContext}
                pollingIntervalSeconds={pollingIntervalSeconds}
                onAlertsUpdated={setHeaderAlerts}
              />
            }
          />
          <Route
            path="/infrastructure"
            element={
              <InfrastructurePage
                pollingIntervalSeconds={pollingIntervalSeconds}
              />
            }
          />
          <Route
            path="/simulator"
            element={
              <SimulatorPage
                simScenarioKey={simScenarioKey}
                onChangeScenario={handleScenarioChange}
                onToast={triggerToast}
              />
            }
          />
          <Route
            path="/work-processes"
            element={<WorkProcessesPage onToast={triggerToast} />}
          />
          <Route
            path="/background-jobs"
            element={
              <BackgroundJobsPage
                onDiagnoseError={setAiErrorContext}
                onOpenConsole={setActiveConsoleItem}
              />
            }
          />
          <Route
            path="/rfc-connections"
            element={
              <RfcConnectionsPage
                onDiagnoseError={setAiErrorContext}
                onToast={triggerToast}
              />
            }
          />
          <Route
            path="/log-analyzer"
            element={
              <LogAnalyzerPage
                onDiagnoseError={setAiErrorContext}
                onToast={triggerToast}
              />
            }
          />
          <Route
            path="/ai-troubleshooting"
            element={
              <AiTroubleshootingPage
                initialErrorText={aiErrorContext}
                onToast={triggerToast}
              />
            }
          />
          <Route
            path="/automation"
            element={
              <AutomationCenterPage
                onOpenConsole={setActiveConsoleItem}
                onToast={triggerToast}
              />
            }
          />
          <Route
            path="/reports"
            element={<ReportsPage onToast={triggerToast} />}
          />
          <Route
            path="/settings"
            element={
              <SettingsPage
                hostLabel={hostLabel}
                onUpdateHostLabel={setHostLabel}
                onUpdatePollingInterval={setPollingIntervalSeconds}
                onToast={triggerToast}
              />
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AppShell>
    </BrowserRouter>
  );
}

export default App;
