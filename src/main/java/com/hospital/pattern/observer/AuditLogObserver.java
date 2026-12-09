package com.hospital.pattern.observer;

import com.hospital.domain.entity.AuditLog;
import com.hospital.repository.AuditLogRepository;
import org.springframework.stereotype.Component;

/**
 * Somut Observer #2: Her randevu olayını kalıcı olarak MS SQL Server'daki
 * audit_logs tablosuna işler (denetim izi).
 */
@Component
public class AuditLogObserver implements AppointmentObserver {

    private final AuditLogRepository auditLogRepository;

    public AuditLogObserver(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        AuditLog log = new AuditLog();
        log.setEventType(event.getEventType().name());
        log.setActorUsername(event.getActorUsername());
        log.setActorRole(event.getActorRole());
        log.setAppointmentId(event.getAppointment().getId());
        log.setDetails(event.getAppointment().getAppointmentCode() + " -> " + event.getDetails());
        auditLogRepository.save(log);
    }
}
