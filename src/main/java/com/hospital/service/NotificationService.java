package com.hospital.service;

import com.hospital.domain.entity.NotificationLog;
import com.hospital.domain.entity.User;
import com.hospital.dto.ManagementDtos;
import com.hospital.exception.ForbiddenException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.NotificationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationLogRepository notificationLogRepository;

    public NotificationService(NotificationLogRepository notificationLogRepository) {
        this.notificationLogRepository = notificationLogRepository;
    }

    public List<ManagementDtos.NotificationResponse> getMyNotifications(User actor) {
        return notificationLogRepository.findTop30ByRecipientUserIdOrderByCreatedAtDesc(actor.getId())
                .stream()
                .map(DtoMapper::toNotification)
                .toList();
    }

    public long countUnread(User actor) {
        return notificationLogRepository.countByRecipientUserIdAndReadFalse(actor.getId());
    }

    @Transactional
    public void markAsRead(User actor, Long notificationId) {
        NotificationLog log = notificationLogRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Bildirim bulunamadı."));
        if (!log.getRecipientUser().getId().equals(actor.getId())) {
            throw new ForbiddenException("Yalnızca kendi bildirimlerinizi okuyabilirsiniz.");
        }
        log.setRead(true);
        notificationLogRepository.save(log);
    }

    @Transactional
    public void markAllAsRead(User actor) {
        List<NotificationLog> logs = notificationLogRepository.findTop30ByRecipientUserIdOrderByCreatedAtDesc(actor.getId());
        for (NotificationLog log : logs) {
            if (!log.isRead()) {
                log.setRead(true);
                notificationLogRepository.save(log);
            }
        }
    }
}
