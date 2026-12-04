package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.SystemMetricEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link SystemMetricEntity}.
 */
public interface SystemMetricRepository extends JpaRepository<SystemMetricEntity, Integer> {

    Optional<SystemMetricEntity> findTopByOrderByRecordedAtDesc();

    List<SystemMetricEntity> findByRecordedAtGreaterThanEqualOrderByRecordedAtAsc(Instant cutoff);

    List<SystemMetricEntity> findAllByOrderByRecordedAtDesc(Pageable pageable);
}
