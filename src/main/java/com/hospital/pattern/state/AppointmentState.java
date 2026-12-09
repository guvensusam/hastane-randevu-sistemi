package com.hospital.pattern.state;

import com.hospital.domain.enums.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * TASARIM DESENİ #4 (ZORUNLU): STATE
 * Randevunun mevcut durumuna göre izin verilen/verilmeyen işlemleri polimorfik
 * olarak yönetir. Durum geçişleri if-else / switch-case yerine somut durum
 * sınıflarına devredilir.
 */
public interface AppointmentState {

    AppointmentStatus getStatus();

    void complete(AppointmentContext context, String doctorNote);

    void markNoShow(AppointmentContext context, String doctorNote);

    void cancel(AppointmentContext context, String reason);

    void reschedule(AppointmentContext context, LocalDate newDate, LocalTime newStart, LocalTime newEnd);
}
