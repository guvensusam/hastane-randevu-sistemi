package com.hospital.pattern.state;

import com.hospital.domain.enums.AppointmentStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Somut Durum: İPTAL EDİLDİ (CANCELLED)
 * Sonlandırılmış durumdur; herhangi bir durum geçişine izin vermez.
 */
@Component
public class CancelledState implements AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.CANCELLED;
    }

    @Override
    public void complete(AppointmentContext context, String doctorNote) {
        throw new IllegalStateException("İptal edilmiş bir randevu tamamlanamaz.");
    }

    @Override
    public void markNoShow(AppointmentContext context, String doctorNote) {
        throw new IllegalStateException("İptal edilmiş bir randevu 'Gelmedi' olarak işaretlenemez.");
    }

    @Override
    public void cancel(AppointmentContext context, String reason) {
        throw new IllegalStateException("Randevu zaten iptal edilmiş durumdadır.");
    }

    @Override
    public void reschedule(AppointmentContext context, LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        throw new IllegalStateException("İptal edilmiş bir randevu yeniden planlanamaz.");
    }
}
