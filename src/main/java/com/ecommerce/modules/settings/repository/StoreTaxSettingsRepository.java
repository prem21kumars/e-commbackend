package com.ecommerce.modules.settings.repository;

import com.ecommerce.modules.settings.entity.StoreTaxSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StoreTaxSettingsRepository extends JpaRepository<StoreTaxSettings, Long> {
    Optional<StoreTaxSettings> findFirstByOrderByIdAsc();
}
