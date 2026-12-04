package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.LogAnalysisEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link LogAnalysisEntity}.
 */
public interface LogAnalysisRepository extends JpaRepository<LogAnalysisEntity, Integer> {

    List<LogAnalysisEntity> findAllByOrderByAnalyzedAtDesc();

    List<LogAnalysisEntity> findAllByOrderByAnalyzedAtDescIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = "entries")
    Optional<LogAnalysisEntity> findWithEntriesById(Integer id);
}
