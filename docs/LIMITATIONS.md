# Known Limitations & Future SAP Integration

## Known Limitations

1. **No Live SAP Connection:** This platform does not connect to a live SAP NetWeaver, S/4HANA, or HANA database server. All SAP metrics (`SM50`, `SM37`, `SM59`, `S4H` instances, HANA DB memory) and built-in sample logs are **simulated**.
2. **Process CPU % on Single-Sample Polls:** `psutil.process_iter` computes instantaneous process CPU % per HTTP request without keeping a background per-PID state cache across requests; `memory_mb` is immediately accurate on every sample while `cpu_percent` may read `0.0%` for brief snapshots.
3. **Windows Service Visibility:** Enumerating Windows services via `psutil.win_service_iter()` depends on the current user's Windows permissions; restricted system services or access denials are skipped gracefully.
4. **Simulated SM59 Ping State:** `POST /api/sap/simulator/rfc-connections/{name}/test` updates simulated latency in memory for the running backend session, while the active scenario, `BackgroundJobHistory`, and `Alerts` persist in SQLite.
5. **AI Troubleshooting Without OpenAI Key:** When `OPENAI_API_KEY` is blank in `backend/.env`, troubleshooting uses the built-in 9-signature rule-based SAP Basis knowledge base (`engine_mode: "rule_based"`). Unmatched custom messages receive general Basis triage steps (`Low` confidence).
6. **Screenshots:** Automated Chrome screenshots require launching Chrome with remote debugging enabled (`chrome://inspect/#remote-debugging`); otherwise inspect the UI directly at `http://localhost:5173/`.

---

## Future Real SAP Integration Path

The backend is decoupled through the `SapProvider` abstract interface (`backend/app/services/sap_provider.py`). In a future authorized enterprise environment, `SimulatedSapProvider` can be replaced or supplemented with a live provider using:
* **SAPControl SOAP Web Service** (for instance status, `SM50` work processes, and system alerts)
* **SAP NetWeaver RFC SDK (`pyrfc`)** (for `SM37` job tables and `SM59` RFC destination tests)
* **SAP Gateway / OData Services** (subject to network access, SAP server credentials, SDK licensing, and SAP Basis authorizations)
