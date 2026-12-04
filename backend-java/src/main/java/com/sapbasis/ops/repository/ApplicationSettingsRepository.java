package com.sapbasis.ops.repository;

import com.sapbasis.ops.domain.ApplicationSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for singleton {@link ApplicationSettingsEntity}.
 */
public interface ApplicationSettingsRepository extends JpaRepository<ApplicationSettingsEntity, Integer> {
}
