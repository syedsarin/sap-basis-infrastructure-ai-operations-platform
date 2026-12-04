package com.sapbasis.ops.service;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import com.sapbasis.ops.dto.SettingsResponse;
import com.sapbasis.ops.dto.SettingsUpdateRequest;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Non-secret singleton application settings service backed by SQLite {@code application_settings}.
 */
@Service
public class SettingsService {

    private final ApplicationSettingsRepository settingsRepository;
    private final AppProperties appProperties;

    public SettingsService(ApplicationSettingsRepository settingsRepository, AppProperties appProperties) {
        this.settingsRepository = settingsRepository;
        this.appProperties = appProperties;
    }

    @Transactional
    public SettingsResponse getSettings() {
        ApplicationSettingsEntity row = getOrCreateSettings();
        return serialize(row);
    }

    @Transactional
    public SettingsResponse updateSettings(SettingsUpdateRequest request) {
        ApplicationSettingsEntity row = getOrCreateSettings();
        row.setHostLabel(request.hostLabel().trim());
        row.setPollingIntervalSeconds(request.pollingIntervalSeconds());
        row.setCpuWarnThreshold(request.cpuWarnThreshold());
        row.setRamWarnThreshold(request.ramWarnThreshold());
        row.setDiskWarnThreshold(request.diskWarnThreshold());
        row.setDefaultSapScenario(request.defaultSapScenario());
        row.setUpdatedAt(Instant.now());
        ApplicationSettingsEntity saved = settingsRepository.save(row);
        return serialize(saved);
    }

    private ApplicationSettingsEntity getOrCreateSettings() {
        return settingsRepository.findById(1).orElseGet(() -> {
            ApplicationSettingsEntity created = new ApplicationSettingsEntity();
            created.setId(1);
            created.setHostLabel("Local Windows 11");
            created.setPollingIntervalSeconds(10);
            created.setCpuWarnThreshold(75);
            created.setRamWarnThreshold(80);
            created.setDiskWarnThreshold(85);
            created.setDefaultSapScenario("healthy");
            created.setUpdatedAt(Instant.now());
            return settingsRepository.save(created);
        });
    }

    private SettingsResponse serialize(ApplicationSettingsEntity row) {
        String apiKey = appProperties.getAi().getOpenAiApiKey();
        boolean openAiConfigured = apiKey != null && !apiKey.isBlank();
        return new SettingsResponse(
                row.getHostLabel(),
                row.getPollingIntervalSeconds(),
                row.getCpuWarnThreshold(),
                row.getRamWarnThreshold(),
                row.getDiskWarnThreshold(),
                row.getDefaultSapScenario(),
                openAiConfigured
        );
    }
}
