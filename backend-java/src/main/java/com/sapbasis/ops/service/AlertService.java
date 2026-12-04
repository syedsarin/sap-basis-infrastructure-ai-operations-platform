package com.sapbasis.ops.service;

import com.sapbasis.ops.domain.AlertEntity;
import com.sapbasis.ops.dto.AlertItem;
import com.sapbasis.ops.dto.UnifiedAlertsResponse;
import com.sapbasis.ops.repository.AlertRepository;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service querying unified alerts persisted in SQLite across real Windows and simulated SAP sources.
 */
@Service
public class AlertService {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public UnifiedAlertsResponse getUnifiedAlerts(String source, int limit) {
        int clamped = Math.max(1, Math.min(100, limit));
        PageRequest page = PageRequest.of(0, clamped);
        String sourceFilter = source == null ? "ALL" : source.trim().toUpperCase(Locale.ROOT);

        List<AlertEntity> rows = "ALL".equals(sourceFilter)
                ? alertRepository.findByResolvedFalseOrderByCreatedAtDescIdDesc(page)
                : alertRepository.findBySourceTypeAndResolvedFalseOrderByCreatedAtDescIdDesc(sourceFilter, page);

        List<AlertItem> items = rows.stream()
                .map(row -> new AlertItem(
                        "ALT-" + row.getId(),
                        "REAL_WINDOWS_DATA".equals(row.getSourceType()) ? "local" : "simulated",
                        row.getSeverity(),
                        row.getTitle(),
                        row.getMessage(),
                        TIMESTAMP_FORMATTER.format(row.getCreatedAt()),
                        row.getErrorCode()
                ))
                .toList();

        return new UnifiedAlertsResponse("HYBRID", items);
    }
}
