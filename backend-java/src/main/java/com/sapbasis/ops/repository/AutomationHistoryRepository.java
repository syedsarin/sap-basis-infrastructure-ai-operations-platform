package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.AutomationHistoryEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link AutomationHistoryEntity}.
 */
public interface AutomationHistoryRepository extends JpaRepository<AutomationHistoryEntity, Integer> {

    List<AutomationHistoryEntity> findAllByOrderByExecutedAtDesc(Pageable pageable);

    List<AutomationHistoryEntity> findAllByOrderByExecutedAtDescIdDesc(Pageable pageable);

    Optional<AutomationHistoryEntity> findTopByScriptIdOrderByExecutedAtDesc(String scriptId);
}
