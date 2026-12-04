package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.AlertEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link AlertEntity}.
 */
public interface AlertRepository extends JpaRepository<AlertEntity, Integer> {

    List<AlertEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<AlertEntity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    List<AlertEntity> findByResolvedFalseOrderByCreatedAtDescIdDesc(Pageable pageable);

    List<AlertEntity> findBySourceTypeOrderByCreatedAtDesc(String sourceType, Pageable pageable);

    List<AlertEntity> findBySourceTypeOrderByCreatedAtDescIdDesc(String sourceType, Pageable pageable);

    List<AlertEntity> findBySourceTypeAndResolvedFalseOrderByCreatedAtDesc(String sourceType);

    List<AlertEntity> findBySourceTypeAndResolvedFalseOrderByCreatedAtDescIdDesc(String sourceType, Pageable pageable);

    List<AlertEntity> findBySourceType(String sourceType);
}
