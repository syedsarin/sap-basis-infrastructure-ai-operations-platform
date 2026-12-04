import { apiRequest, fetchBlobDownload } from "./client";

export const platformApi = {
  getHealth: (signal) => apiRequest("/api/health", { signal }),

  // Real Windows Infrastructure (Stage 5 & 7)
  getInfraOverview: (signal) => apiRequest("/api/infrastructure/overview", { signal }),
  getInfraCpu: (range = "1H", signal) =>
    apiRequest(`/api/infrastructure/cpu?range=${encodeURIComponent(range)}`, { signal }),
  getInfraMemory: (range = "1H", signal) =>
    apiRequest(`/api/infrastructure/memory?range=${encodeURIComponent(range)}`, { signal }),
  getInfraDisk: (signal) => apiRequest("/api/infrastructure/disk", { signal }),
  getInfraProcesses: (search = "", limit = 50, signal) =>
    apiRequest(
      `/api/infrastructure/processes?search=${encodeURIComponent(search)}&limit=${limit}`,
      { signal }
    ),
  getInfraServices: (search = "", signal) =>
    apiRequest(`/api/infrastructure/services?search=${encodeURIComponent(search)}`, {
      signal,
    }),

  // Simulated SAP Environment (Stage 5 & 8)
  getSapOverview: (signal) => apiRequest("/api/sap/simulator/overview", { signal }),
  setSapScenario: (scenarioId) =>
    apiRequest("/api/sap/simulator/scenario", {
      method: "POST",
      body: JSON.stringify({ scenario_id: scenarioId }),
    }),
  getSapWorkProcesses: (type = "ALL", status = "ALL", signal) =>
    apiRequest(
      `/api/sap/simulator/work-processes?type=${encodeURIComponent(type)}&status=${encodeURIComponent(status)}`,
      { signal }
    ),
  getSapBackgroundJobs: (status = "ALL", signal) =>
    apiRequest(`/api/sap/simulator/background-jobs?status=${encodeURIComponent(status)}`, {
      signal,
    }),
  getSapRfcConnections: (signal) =>
    apiRequest("/api/sap/simulator/rfc-connections", { signal }),
  testSapRfcConnection: (name) =>
    apiRequest(`/api/sap/simulator/rfc-connections/${encodeURIComponent(name)}/test`, {
      method: "POST",
    }),
  getSapAlerts: (signal) => apiRequest("/api/sap/simulator/alerts", { signal }),

  // SAP Log Analyzer (Stage 5 & 9)
  getLogPresets: (signal) => apiRequest("/api/logs/presets", { signal }),
  uploadLogFile: (file) => {
    const formData = new FormData();
    formData.append("file", file);
    return apiRequest("/api/logs/upload", {
      method: "POST",
      body: formData,
    });
  },
  analyzeLog: (payload) =>
    apiRequest("/api/logs/analyze", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  getLogHistory: (signal) => apiRequest("/api/logs/history", { signal }),
  getLogAnalysisDetail: (id, severity = "ALL", search = "", signal) =>
    apiRequest(
      `/api/logs/history/${id}?severity=${encodeURIComponent(severity)}&search=${encodeURIComponent(search)}`,
      { signal }
    ),
  exportLogAnalysis: (id, format = "csv") =>
    fetchBlobDownload(
      `/api/logs/history/${id}/export?format=${encodeURIComponent(format)}`,
      `log-analysis-${id}.${format}`
    ),

  // AI Troubleshooting Assistant (Stage 5 & 9)
  getAiCases: (signal) => apiRequest("/api/ai/cases", { signal }),
  troubleshootError: (errorText, context = "") =>
    apiRequest("/api/ai/troubleshoot", {
      method: "POST",
      body: JSON.stringify({ error_text: errorText, context }),
    }),

  // Automation Center (Stage 5 & 10)
  getAutomationScripts: (signal) => apiRequest("/api/automation/scripts", { signal }),
  executeAutomationScript: (scriptId, presetId = "dev_w0") =>
    apiRequest("/api/automation/execute", {
      method: "POST",
      body: JSON.stringify({ script_id: scriptId, preset_id: presetId }),
    }),
  getAutomationHistory: (limit = 20, signal) =>
    apiRequest(`/api/automation/history?limit=${limit}`, { signal }),

  // Reports, Alerts & Settings (Stage 5 & 10)
  getReports: (category = "ALL", signal) =>
    apiRequest(`/api/reports?category=${encodeURIComponent(category)}`, { signal }),
  generateReport: (category) =>
    apiRequest("/api/reports/generate", {
      method: "POST",
      body: JSON.stringify({ category }),
    }),
  exportReport: (reportId, format = "csv") =>
    fetchBlobDownload(
      `/api/reports/${encodeURIComponent(reportId)}/export?format=${encodeURIComponent(format)}`,
      `${reportId}.${format}`
    ),
  getAlerts: (signal) => apiRequest("/api/alerts", { signal }),
  getSettings: (signal) => apiRequest("/api/settings", { signal }),
  updateSettings: (payload) =>
    apiRequest("/api/settings", {
      method: "PUT",
      body: JSON.stringify(payload),
    }),
};
