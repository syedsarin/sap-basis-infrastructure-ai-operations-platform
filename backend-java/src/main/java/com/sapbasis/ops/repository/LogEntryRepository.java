package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.LogEntryEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link LogEntryEntity}.
 */
public interface LogEntryRepository extends JpaRepository<LogEntryEntity, Integer> {

    List<LogEntryEntity> findByAnalysisIdOrderByLineNumberAsc(Integer analysisId);

    List<LogEntryEntity> findByAnalysisIdAndSeverityOrderByLineNumberAsc(Integer analysisId, String severity);
}
