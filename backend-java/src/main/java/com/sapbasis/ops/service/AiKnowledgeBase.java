package com.sapbasis.ops.service;

import com.sapbasis.ops.dto.RootCauseItem;
import com.sapbasis.ops.dto.TcodeRecommendation;
import java.util.List;

/**
 * Rule-based SAP Basis knowledge base containing the 9 fault signatures preserved from Python.
 */
public final class AiKnowledgeBase {

    public static final String DISCLAIMER =
            "AI and rule-based recommendations are advisory only and require verification by a qualified "
                    + "SAP Basis administrator before applying changes. Never execute commands from logs automatically.";

    public static final List<String> FACT_TOKENS = List.of(
            "TSV_TNEW_PAGE_ALLOC_FAILED",
            "TIME_OUT",
            "RFC_COMMUNICATION_FAILURE",
            "SQL ERROR 129",
            "-10709",
            "CPIC RETURN CODE 020",
            "NIECONN_REFUSED",
            "BKPF",
            "ACDOCA",
            "PRIV",
            "S_RFC",
            "S_TABU_DIS"
    );

    public static final List<KnowledgeCase> CASES = List.of(
            new KnowledgeCase(
                    "TSV_TNEW_PAGE_ALLOC_FAILED",
                    List.of("TSV_TNEW", "ALLOC_FAILED", "EXTENDED MEMORY", "HEAP", "PRIV MODE"),
                    "High",
                    "TSV_TNEW_PAGE_ALLOC_FAILED — Extended & Heap Memory Exhaustion",
                    "An ABAP program tried to grow an internal table larger than the Extended Memory (EM) and Heap Memory allowed for a single work process. When EM fills up, the work process switches to PRIV mode (reserving exclusive host RAM) and eventually dumps if it hits the heap limit.",
                    "Affected user dialog or batch job aborts; if multiple work processes enter PRIV mode simultaneously, application server RAM can saturate and degrade all users.",
                    List.of(
                            new RootCauseItem("Unbounded SELECT or missing WHERE filter reading massive tables (e.g., ACDOCA, BKPF, MSEG).", "94%"),
                            new RootCauseItem("Profile parameter ztta/roll_extension or abap/heap_area_dia too small for analytical custom reports.", "81%"),
                            new RootCauseItem("Heavy background jobs running concurrently with large foreground data extracts.", "67%")
                    ),
                    List.of(
                            "Open ST22 and inspect the short dump header, \"Active Calls/Events\", and \"Memory Consumption\" sections.",
                            "Check SM50 and SM66 across all application servers to see if any work processes remain in PRIV mode.",
                            "Review memory buffer and heap usage trends in ST02 (Tune Summary).",
                            "Schedule large custom reports in background (SM36/SM37) during off-peak hours or refine selection parameters."
                    ),
                    List.of(
                            "Ask the ABAP owner to paginate queries with PACKAGE SIZE or narrow selection screen filters.",
                            "Only adjust em/initial_size_MB or abap/heap_area_* in RZ10 after confirming host physical RAM headroom."
                    ),
                    List.of(
                            new TcodeRecommendation("ST22", "ABAP Dump Analysis", "Shows exact failing program, line of code, and memory consumption at dump time."),
                            new TcodeRecommendation("SM50", "Work Process Overview", "Identifies work processes currently stuck in PRIV mode on the local instance."),
                            new TcodeRecommendation("SM66", "Global Work Process Overview", "Checks PRIV mode and memory bottlenecks across all SAP application servers."),
                            new TcodeRecommendation("ST02", "Setups/Tune Buffers", "Displays Extended Memory and Heap usage peaks and swap activity.")
                    ),
                    List.of(
                            "Confirm no DIA work processes remain stuck in PRIV mode in SM50/SM66.",
                            "Verify host free physical RAM before proposing any RZ10 memory parameter increase.",
                            "Confirm whether the report runs cleanly with narrowed selection filters."
                    )
            ),
            new KnowledgeCase(
                    "RFC_COMMUNICATION_FAILURE",
                    List.of("RFC_COMMUNICATION_FAILURE", "CPIC", "020", "SAPGW", "NIECONN", "S4H_TO_BW", "GATEWAY", "SM59"),
                    "High",
                    "RFC_COMMUNICATION_FAILURE / CPIC Return Code 020 (Gateway Timeout)",
                    "SAP could not open or keep a network connection to the target RFC partner through the SAP Gateway (sapgwXX) within the allowed timeout.",
                    "Cross-system interfaces, BW delta extractions, IDoc/tRFC queues, and external tax/API calls fail or queue up.",
                    List.of(
                            new RootCauseItem("Target SAP instance or Gateway service is stopped, overloaded, or reached gw/max_conn.", "91%"),
                            new RootCauseItem("Firewall rule, DNS resolution issue, or network drop blocking gateway port 33XX.", "78%"),
                            new RootCauseItem("Incorrect target host, system number, or gateway settings in SM59.", "62%")
                    ),
                    List.of(
                            "Open SM59, select the destination, and run \"Connection Test\" and \"Authorization Test\".",
                            "Check SMGW (Gateway Monitor) -> Logged on Clients to inspect active gateway connections and errors.",
                            "Inspect SM21 (System Log) and ST11 traces (dev_rd, dev_rfc*) around the timestamp of failure.",
                            "Verify TCP reachability from OS level using niping or Test-NetConnection on the gateway port."
                    ),
                    List.of(
                            "Confirm target application server and gateway are running before retrying queued jobs.",
                            "Fix DNS/host/gateway configuration in SM59 and verify with Connection Test."
                    ),
                    List.of(
                            new TcodeRecommendation("SM59", "RFC Destinations", "Tests destination connectivity, target host, system number, and gateway settings."),
                            new TcodeRecommendation("SMGW", "Gateway Monitor", "Shows active gateway connections, registered server programs, and gateway errors."),
                            new TcodeRecommendation("SM21", "Online System Log", "Correlates CPIC return codes (e.g., 020/223) with instance-wide system events."),
                            new TcodeRecommendation("ST11", "Error Log Files", "Provides low-level dev_rd and dev_rfc* socket trace details.")
                    ),
                    List.of(
                            "Confirm target SAP instance and Gateway service are online.",
                            "Verify SM59 Connection Test succeeds with acceptable latency.",
                            "Re-check SM58 (tRFC) or SM37 jobs impacted by the outage."
                    )
            ),
            new KnowledgeCase(
                    "HANA_DB_CONNECTION_FAILURE",
                    List.of("SQLDBC", "-10709", "DATABASE CONNECTION FAILURE", "R3TRANS", "30015", "CONNECTION FAILED TO HANA"),
                    "High",
                    "HANA Database Connectivity Failure (SQLDBC -10709)",
                    "The SAP application server lost or could not establish its SQLDBC database connection to the SAP HANA database indexserver/nameserver port.",
                    "Work processes cannot read or write database tables, causing dialog sessions and batch jobs to fail or hang.",
                    List.of(
                            new RootCauseItem("SAP HANA database service stopped, restarting, or tenant database is offline.", "90%"),
                            new RootCauseItem("Network/firewall interruption or TLS certificate mismatch on HANA SQL port (3XX15).", "75%"),
                            new RootCauseItem("hdbuserstore key credentials expired or pointing to wrong HANA host.", "64%")
                    ),
                    List.of(
                            "Check SM21 and ST11 (dev_w* / dev_d* traces) for SQLDBC error codes such as -10709.",
                            "Open DBACOCKPIT (if system accessible) or SAP HANA Cockpit to verify tenant & indexserver status.",
                            "Validate database connectivity from the application server OS using R3trans -d (read-only check)."
                    ),
                    List.of(
                            "Coordinate with the HANA DBA to confirm tenant DB health and log-full status before restarting SAP.",
                            "Verify hdbuserstore DEFAULT key configuration if credential errors appear."
                    ),
                    List.of(
                            new TcodeRecommendation("DBACOCKPIT", "DB Performance Monitor", "Shows HANA DB availability, alerts, and connection status."),
                            new TcodeRecommendation("SM21", "Online System Log", "Logs database disconnect/reconnect events across work processes."),
                            new TcodeRecommendation("ST11", "Developer Traces", "Contains exact SQLDBC error numbers and HANA host/port targets.")
                    ),
                    List.of(
                            "Confirm HANA nameserver and indexserver services are active.",
                            "Verify R3trans -d returns rc=0000.",
                            "Confirm SM50 work processes have reconnected cleanly."
                    )
            ),
            new KnowledgeCase(
                    "SQL_ERROR_129_HANA_ALLOC",
                    List.of("SQL ERROR 129", "129", "STATEMENT MEMORY LIMIT", "ACDOCA", "ALLOCATION FAILED"),
                    "High",
                    "HANA SQL Error 129 — Statement Memory Limit / Allocation Failed",
                    "SAP HANA cancelled a running SQL query because it consumed more memory than the configured per-statement limit or global HANA allocation limit.",
                    "Long-running financial/analytical queries roll back and batch jobs fail with DBIF_RSQL_SQL_ERROR or SQL 129.",
                    List.of(
                            new RootCauseItem("Expensive SQL execution plan performing large column-store joins or aggregations on ACDOCA.", "92%"),
                            new RootCauseItem("Missing table filters or outdated HANA table statistics causing suboptimal query plans.", "74%")
                    ),
                    List.of(
                            "Open DBACOCKPIT or ST04 -> SQL Plan Cache to locate the expensive SQL statement.",
                            "Inspect expensive statements and OOM trace files in HANA Cockpit.",
                            "Review statement_memory_limit settings with the HANA DBA."
                    ),
                    List.of(
                            "Optimize the calling ABAP CDS view or SELECT statement to add selective filters.",
                            "Refresh table statistics rather than raising global memory limits prematurely."
                    ),
                    List.of(
                            new TcodeRecommendation("DBACOCKPIT", "DB Performance Monitor", "Identifies memory-heavy SQL statements and HANA memory alerts."),
                            new TcodeRecommendation("ST04", "DB Performance Analysis", "Inspects SQL Plan Cache and expensive database reads."),
                            new TcodeRecommendation("DB02", "Tables and Indexes Monitor", "Checks table sizes and growth on large tables like ACDOCA.")
                    ),
                    List.of(
                            "Capture SQL statement hash and calling ABAP program.",
                            "Confirm HANA memory headroom before modifying statement_memory_limit."
                    )
            ),
            new KnowledgeCase(
                    "DB_LOCK_CONTENTION",
                    List.of("LOCK WAIT", "BKPF", "ENQUEUE", "SM12", "SM13", "V1 UPDATE"),
                    "High",
                    "Database & Enqueue Lock Contention (SM12 / SM13)",
                    "A transaction or batch job is holding an exclusive SAP enqueue lock or database row lock for too long, causing other users and update tasks to wait.",
                    "Update work processes (UPD) back up, postings slow down, and concurrent financial batches wait or time out.",
                    List.of(
                            new RootCauseItem("Long-running batch job holding locks without regular COMMIT WORK checkpoints.", "88%"),
                            new RootCauseItem("Orphaned lock entry left behind after an abrupt client or work process disconnect.", "70%")
                    ),
                    List.of(
                            "Check SM12 (Lock Entries) to identify the user, lock argument, and age of the lock.",
                            "Check SM50 / SM66 to verify whether the lock-holding work process is still actively running.",
                            "Inspect SM13 (Update Records) for any failed or queued V1/V2 update requests."
                    ),
                    List.of(
                            "Never delete active locks in SM12 while the holding work process is still running—wait for completion or coordinate with the user.",
                            "Reprocess suspended updates in SM13 only after resolving the underlying lock."
                    ),
                    List.of(
                            new TcodeRecommendation("SM12", "Display and Delete Locks", "Shows which user and table hold SAP enqueue locks and for how long."),
                            new TcodeRecommendation("SM13", "Administrate Update Records", "Checks whether V1/V2 update tasks are blocked or terminated."),
                            new TcodeRecommendation("SM50", "Work Process Overview", "Confirms if the lock holder's work process is still active before taking action.")
                    ),
                    List.of(
                            "Confirm the lock holder is genuinely orphaned in SM50/SM66 before deleting any lock.",
                            "Verify SM13 shows zero pending/erroneous update records afterward."
                    )
            ),
            new KnowledgeCase(
                    "WP_TERMINATION_OR_TIMEOUT",
                    List.of("STOP WORKPROCESS", "TIME_OUT", "MAX_WPRUN_TIME", "WORK PROCESS TERMINATED", "WP"),
                    "Medium",
                    "Work Process Termination or Dialog Timeout (SM50 / ST22)",
                    "An ABAP work process either exceeded the maximum allowed foreground runtime (rdisp/max_wprun_time) or stopped unexpectedly due to an external signal, memory exhaustion, or gateway error.",
                    "Active user session loses unsaved work; repeated restarts can exhaust available work processes.",
                    List.of(
                            new RootCauseItem("Long-running report executed interactively instead of in background (exceeded rdisp/max_wprun_time).", "85%"),
                            new RootCauseItem("Underlying database lock, RFC hang, or OS memory limit forced process termination.", "73%")
                    ),
                    List.of(
                            "Inspect SM50 and SM66 to observe current runtime and status of remaining work processes.",
                            "Review ST22 for TIME_OUT dumps and SM21 for Stop Workprocess entries.",
                            "Check dev_w* trace in ST11 for the stopped work process number."
                    ),
                    List.of("Move long-running extracts to SM36 background jobs instead of increasing dialog timeout globally."),
                    List.of(
                            new TcodeRecommendation("SM50", "Work Process Overview", "Monitors live work process status, runtime, and restart counts."),
                            new TcodeRecommendation("SM66", "Global Work Process Overview", "Compares work process load across all instances."),
                            new TcodeRecommendation("ST22", "ABAP Dump Analysis", "Shows TIME_OUT dump program and execution point."),
                            new TcodeRecommendation("SM21", "Online System Log", "Records work process stop/restart reasons.")
                    ),
                    List.of(
                            "Verify all work processes are back in Running or Waiting state in SM50.",
                            "Confirm user re-scheduled heavy report as a background job."
                    )
            ),
            new KnowledgeCase(
                    "BACKGROUND_JOB_CANCELLED",
                    List.of("SM37", "JOB", "CANCELLED", "BTC", "BATCH"),
                    "Medium",
                    "Background Job Cancellation Analysis (SM37)",
                    "A scheduled SAP background job aborted before completion due to an ABAP runtime error, RFC timeout, database issue, or missing authorization.",
                    "Dependent downstream jobs in the batch chain may be delayed or skipped, affecting business postings or extracts.",
                    List.of(
                            new RootCauseItem("ABAP short dump (memory/timeout/data error) raised during job step execution.", "86%"),
                            new RootCauseItem("External RFC failure, DB lock, or missing batch user authorization (SU53).", "72%")
                    ),
                    List.of(
                            "Open SM37, locate the cancelled job, and inspect the Job Log for the exact error message.",
                            "Correlate the job timestamp with ST22 (short dumps) and SM21 (system log).",
                            "Verify BTC work process availability in SM50/SM66."
                    ),
                    List.of("Resolve the root error (RFC/DB/memory/auth) before copying and re-releasing the cancelled job in SM37."),
                    List.of(
                            new TcodeRecommendation("SM37", "Simple Job Selection", "Displays job steps, job log, spool list, and cancellation reason."),
                            new TcodeRecommendation("ST22", "ABAP Dump Analysis", "Captures runtime dumps triggered by the background job."),
                            new TcodeRecommendation("SM50", "Work Process Overview", "Checks if BTC work processes are free or blocked.")
                    ),
                    List.of(
                            "Confirm root error in Job Log / ST22 is resolved.",
                            "Verify whether partial updates rolled back cleanly before re-running the job."
                    )
            ),
            new KnowledgeCase(
                    "AUTHORIZATION_FAILURE",
                    List.of("AUTHORIZATION", "S_RFC", "S_TABU_DIS", "SU53", "NO_AUTH", "MISSING AUTH"),
                    "High",
                    "SAP Authorization Failure (SU53 / ST01)",
                    "A dialog user, RFC service user, or batch job attempted an action without the required SAP authorization object and field values in its assigned PFCG roles.",
                    "Specific transaction, table read, or RFC call fails with authorization error while rest of system works normally.",
                    List.of(
                            new RootCauseItem("Missing authorization object (e.g., S_RFC, S_TABU_DIS) or missing activity value in user role.", "92%"),
                            new RootCauseItem("User master comparison (PFCG) not executed after recent role update.", "68%")
                    ),
                    List.of(
                            "Ask the user to execute SU53 immediately after the error (or inspect SU53 for the failing user).",
                            "If background/RFC user is affected, run an authorization trace in ST01 / STAUTHTRACE.",
                            "Review role assignments in SU01 and PFCG with the Security/GRC team."
                    ),
                    List.of("Follow least-privilege change control—never assign SAP_ALL in production."),
                    List.of(
                            new TcodeRecommendation("SU53", "Evaluate Authorization Check", "Shows the exact failed authorization object and required field values."),
                            new TcodeRecommendation("ST01", "System Trace", "Captures real-time authorization checks for background and RFC users."),
                            new TcodeRecommendation("PFCG", "Role Maintenance", "Updates and generates role profiles once approved by Security.")
                    ),
                    List.of(
                            "Confirm exact missing authorization object in SU53/ST01.",
                            "Obtain security approval before modifying PFCG roles."
                    )
            ),
            new KnowledgeCase(
                    "SYSTEM_STARTUP_SHUTDOWN_ERROR",
                    List.of("STARTUP", "SHUTDOWN", "DISPATCHER", "MESSAGE SERVER", "ASCS", "SIGNAL"),
                    "Medium",
                    "SAP Instance Startup or Shutdown Error (SM21 / ST11)",
                    "The SAP dispatcher, message server, or enqueue server reported an error during instance startup or shutdown.",
                    "Affected application instance may fail to start or stop accepting user logons.",
                    List.of(
                            new RootCauseItem("Database unavailable or unreachable during instance startup.", "84%"),
                            new RootCauseItem("Port conflict, invalid profile parameter in RZ10, or stale shared memory segment.", "71%")
                    ),
                    List.of(
                            "Inspect dev_disp, dev_ms, and stderr* logs in the work directory (ST11 / AL11).",
                            "Check SM21 for instance startup/shutdown sequence messages.",
                            "Confirm database readiness before attempting instance restart."
                    ),
                    List.of("Validate profile syntax with sappfpar before restarting after RZ10 edits."),
                    List.of(
                            new TcodeRecommendation("SM21", "Online System Log", "Shows instance start/stop events and dispatcher messages."),
                            new TcodeRecommendation("ST11", "Developer Traces", "Provides dev_disp and dev_ms startup failure traces."),
                            new TcodeRecommendation("AL11", "SAP Directories", "Navigates DIR_HOME/work trace directory safely.")
                    ),
                    List.of(
                            "Confirm database is online before starting PAS.",
                            "Verify ASCS and PAS processes show GREEN in SAPControl / SM51."
                    )
            )
    );

    private AiKnowledgeBase() {
    }

    public record KnowledgeCase(
            String key,
            List<String> keywords,
            String confidenceLevel,
            String title,
            String explanation,
            String potentialImpact,
            List<RootCauseItem> possibleRootCauses,
            List<String> recommendedSteps,
            List<String> safeCorrectiveActions,
            List<TcodeRecommendation> relevantTcodes,
            List<String> verificationChecklist
    ) {
    }
}
