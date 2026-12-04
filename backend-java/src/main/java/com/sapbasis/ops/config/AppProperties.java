package com.sapbasis.ops.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly typed application properties bound from {@code application.properties}.
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String name = "SAP Basis Infrastructure & AI Operations Platform";
    private String version = "1.0.0";
    private String environment = "development";
    private String backendTechnology = "Java 17 / Spring Boot 3.3.6";
    private List<String> corsAllowedOrigins = List.of("http://localhost:5173", "http://127.0.0.1:5173");
    private Database database = new Database();
    private Monitoring monitoring = new Monitoring();
    private String sampleLogsDir = "src/main/resources/sample_logs";
    private long maxLogUploadBytes = 5L * 1024L * 1024L;
    private Ai ai = new Ai();
    private Automation automation = new Automation();

    /**
     * Nested SQLite database configuration properties.
     */
    public static class Database {
        private String path = "./data/sap_ops.db";

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }
    }

    /**
     * Nested Windows infrastructure monitoring persistence controls.
     */
    public static class Monitoring {
        private boolean persistSnapshots = true;
        private long minPersistIntervalSeconds = 10L;

        public boolean isPersistSnapshots() {
            return persistSnapshots;
        }

        public void setPersistSnapshots(boolean persistSnapshots) {
            this.persistSnapshots = persistSnapshots;
        }

        public long getMinPersistIntervalSeconds() {
            return minPersistIntervalSeconds;
        }

        public void setMinPersistIntervalSeconds(long minPersistIntervalSeconds) {
            this.minPersistIntervalSeconds = minPersistIntervalSeconds;
        }
    }

    /**
     * Nested AI diagnostic integration settings (API key stays out of SQLite/settings JSON).
     */
    public static class Ai {
        private String openAiApiKey = "";
        private String openAiModel = "gpt-4o-mini";
        private String openAiUrl = "https://api.openai.com/v1/chat/completions";

        public String getOpenAiApiKey() {
            return openAiApiKey;
        }

        public void setOpenAiApiKey(String openAiApiKey) {
            this.openAiApiKey = openAiApiKey;
        }

        public String getOpenAiModel() {
            return openAiModel;
        }

        public void setOpenAiModel(String openAiModel) {
            this.openAiModel = openAiModel;
        }

        public String getOpenAiUrl() {
            return openAiUrl;
        }

        public void setOpenAiUrl(String openAiUrl) {
            this.openAiUrl = openAiUrl;
        }
    }

    /**
     * Nested allowlisted Automation Center runtime settings.
     */
    public static class Automation {
        private long timeoutSeconds = 15L;

        public long getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(long timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public String getBackendTechnology() {
        return backendTechnology;
    }

    public void setBackendTechnology(String backendTechnology) {
        this.backendTechnology = backendTechnology;
    }

    public List<String> getCorsAllowedOrigins() {
        return corsAllowedOrigins;
    }

    public void setCorsAllowedOrigins(List<String> corsAllowedOrigins) {
        this.corsAllowedOrigins = corsAllowedOrigins;
    }

    public Database getDatabase() {
        return database;
    }

    public void setDatabase(Database database) {
        this.database = database;
    }

    public Monitoring getMonitoring() {
        return monitoring;
    }

    public void setMonitoring(Monitoring monitoring) {
        this.monitoring = monitoring;
    }

    public String getSampleLogsDir() {
        return sampleLogsDir;
    }

    public void setSampleLogsDir(String sampleLogsDir) {
        this.sampleLogsDir = sampleLogsDir;
    }

    public long getMaxLogUploadBytes() {
        return maxLogUploadBytes;
    }

    public void setMaxLogUploadBytes(long maxLogUploadBytes) {
        this.maxLogUploadBytes = maxLogUploadBytes;
    }

    public Ai getAi() {
        return ai;
    }

    public void setAi(Ai ai) {
        this.ai = ai;
    }

    public Automation getAutomation() {
        return automation;
    }

    public void setAutomation(Automation automation) {
        this.automation = automation;
    }
}
