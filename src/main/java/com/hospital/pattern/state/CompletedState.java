package com.hospital.pattern.state;

import com.hospital.domain.enums.AppointmentStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Somut Durum: TAMAMLANDI (COMPLETED)
 * Sonuçlanmış muayenedir; iptal edilemez, ertelenemez ve gelmedi olarak değiştirilemez.
 */
@Component
public class CompletedState implements AppointmentState {

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.COMPLETED;
    }

    @Override
    public void complete(AppointmentContext context, String doctorNote) {
        if (doctorNote != null && !doctorNote.isBlank()) {
            context.getAppointment().setDoctorNote(doctorNote.trim());
            return;
        }
        throw new IllegalStateException("Randevu zaten tamamlandı durumundadır.");
    }

    @Override
    public void markNoShow(AppointmentContext context, String doctorNote) {
        throw new IllegalStateException("Tamamlanmış bir randevu 'Gelmedi' olarak işaretlenemez.");
    }

    @Override
    public void cancel(AppointmentContext context, String reason) {
        throw new IllegalStateException("Tamamlanmış bir randevu iptal edilemez.");
    }

    @Override
    public void reschedule(AppointmentContext context, LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        throw new IllegalStateException("Tamamlanmış bir randevunun tarihi veya saati değiştirilemez.");
    }
}
