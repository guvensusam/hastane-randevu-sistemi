package com.hospital.repository;

import com.hospital.domain.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    List<NotificationLog> findTop30ByRecipientUserIdOrderByCreatedAtDesc(Long userId);
    long countByRecipientUserIdAndReadFalse(Long userId);
}
