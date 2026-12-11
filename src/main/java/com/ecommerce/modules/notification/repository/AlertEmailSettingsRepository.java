package com.ecommerce.modules.notification.repository;

import com.ecommerce.modules.notification.entity.AlertEmailSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AlertEmailSettingsRepository extends JpaRepository<AlertEmailSettings, Long> {
    Optional<AlertEmailSettings> findFirstByOrderByIdAsc();
}
