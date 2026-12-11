package com.hospital.repository;

import com.hospital.domain.entity.SystemConfigRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SystemConfigRepository extends JpaRepository<SystemConfigRecord, Long> {
    Optional<SystemConfigRecord> findByConfigKey(String configKey);
}
