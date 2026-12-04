package com.sapbasis.ops.service;

import com.sapbasis.ops.config.AppProperties;
import com.sapbasis.ops.domain.AutomationHistoryEntity;
import com.sapbasis.ops.dto.AutomationExecutionRecord;
import com.sapbasis.ops.exception.AppException;
import com.sapbasis.ops.repository.ApplicationSettingsRepository;
import com.sapbasis.ops.repository.AutomationHistoryRepository;
import com.sapbasis.ops.security.ScriptAllowlistValidator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AutomationService} covering allowlisting, exception safety, and timeouts.
 */
@ExtendWith(MockitoExtension.class)
class AutomationServiceTest {

    @Mock
    private WindowsMonitorService windowsMonitorService;
    @Mock
    private LogAnalyzerService logAnalyzerService;
    @Mock
    private ApplicationSettingsRepository settingsRepository;
    @Mock
    private AutomationHistoryRepository historyRepository;

    private AppProperties appProperties;
    private AutomationService service;
    private final AtomicInteger idSeq = new AtomicInteger(1);

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getAutomation().setTimeoutSeconds(2L);
        lenient().when(settingsRepository.findById(1)).thenReturn(Optional.empty());
        lenient().when(historyRepository.save(any(AutomationHistoryEntity.class))).thenAnswer(inv -> {
            AutomationHistoryEntity e = inv.getArgument(0);
            e.setId(idSeq.getAndIncrement());
            return e;
        });

        service = new AutomationService(
                appProperties,
                new ScriptAllowlistValidator(),
                windowsMonitorService,
                logAnalyzerService,
                settingsRepository,
                historyRepository
        );
    }

    @Test
    void rejectsDisallowedScriptIdsAndInvalidPresetsBeforeExecution() {
        assertThatThrownBy(() -> service.executeScript("rm -rf / && calc.exe", null))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(appEx.getCode()).isEqualTo("DISALLOWED_SCRIPT_ID");
                });

        verify(historyRepository, never()).save(any());

        when(logAnalyzerService.hasPreset("unknown_preset")).thenReturn(false);
        assertThatThrownBy(() -> service.executeScript("SCR-04", "unknown_preset"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getCode()).isEqualTo("INVALID_PRESET_ID"));
    }

    @Test
    void persistsFailedRecordSafelyWhenHandlerThrowsOrTimesOut() {
        when(windowsMonitorService.getOverview()).thenThrow(new RuntimeException("Simulated WMI read timeout"));

        AutomationExecutionRecord failed = service.executeScript("SCR-01", null);
        assertThat(failed.status()).isEqualTo("Failed");
        assertThat(failed.errorMessage()).contains("Simulated WMI read timeout");

        AutomationService slowService = new AutomationService(
                appProperties,
                new ScriptAllowlistValidator(),
                windowsMonitorService,
                logAnalyzerService,
                settingsRepository,
                historyRepository
        ) {
            @Override
            protected ScriptOutcome runAllowlistedHandler(String validatedId, String presetId) {
                try {
                    Thread.sleep(2500L);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                return new ScriptOutcome("Success", "done", "done", Map.of());
            }
        };
        appProperties.getAutomation().setTimeoutSeconds(1L);

        AutomationExecutionRecord timedOut = slowService.executeScript("SCR-02", null);
        assertThat(timedOut.status()).isEqualTo("Failed");
        assertThat(timedOut.errorMessage()).contains("timed out");
    }
}
