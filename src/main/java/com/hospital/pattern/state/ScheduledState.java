package com.hospital.pattern.state;

import com.hospital.domain.enums.AppointmentStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Somut Durum: PLANLANDI (SCHEDULED)
 * Aktif randevudur: Tamamlanabilir, Gelmedi işaretlenebilir, İptal edilebilir veya
 * başka bir uygun tarih/saate ertelenebilir.
 */
@Component
public class ScheduledState implements AppointmentState {

    private final CompletedState completedState;
    private final NoShowState noShowState;
    private final CancelledState cancelledState;

    public ScheduledState(CompletedState completedState, NoShowState noShowState, CancelledState cancelledState) {
        this.completedState = completedState;
        this.noShowState = noShowState;
        this.cancelledState = cancelledState;
    }

    @Override
    public AppointmentStatus getStatus() {
        return AppointmentStatus.SCHEDULED;
    }

    @Override
    public void complete(AppointmentContext context, String doctorNote) {
        if (doctorNote != null && !doctorNote.isBlank()) {
            context.getAppointment().setDoctorNote(doctorNote.trim());
        }
        context.transitionTo(completedState);
    }

    @Override
    public void markNoShow(AppointmentContext context, String doctorNote) {
        if (doctorNote != null && !doctorNote.isBlank()) {
            context.getAppointment().setDoctorNote(doctorNote.trim());
        }
        context.transitionTo(noShowState);
    }

    @Override
    public void cancel(AppointmentContext context, String reason) {
        context.getAppointment().setCancellationReason(
                (reason != null && !reason.isBlank()) ? reason.trim() : "Kullanıcı tarafından iptal edildi."
        );
        context.transitionTo(cancelledState);
    }

    @Override
    public void reschedule(AppointmentContext context, LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        if (newDate == null || newStart == null || newEnd == null || !newEnd.isAfter(newStart)) {
            throw new IllegalArgumentException("Yeni tarih ve saat aralığı geçersiz.");
        }
        context.getAppointment().setAppointmentDate(newDate);
        context.getAppointment().setStartTime(newStart);
        context.getAppointment().setEndTime(newEnd);
        // Randevu yeniden planlandığında SCHEDULED durumunda kalır.
    }
}
