package com.hospital.pattern.state;

import com.hospital.domain.enums.AppointmentStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Somut Durum: GELMEDİ (NO_SHOW)
 * Hasta randevuya katılmamıştır; iptal edilemez veya yeniden planlanamaz.
 */
@Component
public class NoShowState implements AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.NO_SHOW;
    }

    @Override
    public void complete(AppointmentContext context, String doctorNote) {
        throw new IllegalStateException("'Gelmedi' işaretlenen bir randevu 'Tamamlandı' durumuna geçirilemez.");
    }

    @Override
    public void markNoShow(AppointmentContext context, String doctorNote) {
        if (doctorNote != null && !doctorNote.isBlank()) {
            context.getAppointment().setDoctorNote(doctorNote.trim());
            return;
        }
        throw new IllegalStateException("Randevu zaten 'Gelmedi' durumundadır.");
    }

    @Override
    public void cancel(AppointmentContext context, String reason) {
        throw new IllegalStateException("'Gelmedi' durumundaki bir randevu iptal edilemez.");
    }

    @Override
    public void reschedule(AppointmentContext context, LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        throw new IllegalStateException("'Gelmedi' durumundaki bir randevu güncellenemez. Yeni randevu oluşturmalısınız.");
    }
}
