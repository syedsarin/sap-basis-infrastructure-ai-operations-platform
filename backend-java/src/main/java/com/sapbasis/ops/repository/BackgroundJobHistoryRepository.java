package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.BackgroundJobHistoryEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link BackgroundJobHistoryEntity}.
 */
public interface BackgroundJobHistoryRepository extends JpaRepository<BackgroundJobHistoryEntity, Integer> {

    List<BackgroundJobHistoryEntity> findAllByOrderByIdAsc();

    List<BackgroundJobHistoryEntity> findByStatusOrderByIdAsc(String status);

    List<BackgroundJobHistoryEntity> findBySimulatedTrueOrderByIdAsc();
}
