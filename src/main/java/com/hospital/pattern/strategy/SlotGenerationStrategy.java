package com.hospital.pattern.strategy;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.DoctorSchedule;

import java.time.LocalDate;
import java.util.List;

/**
 * EK TASARIM DESENİ #1: STRATEGY
 * Doktorun çalışma takvimi ve mevcut randevuları dikkate alınarak uygun randevu
 * saat dilimlerinin (slot) nasıl üretileceğini dinamik olarak değiştirilebilir kılar.
 */
public interface SlotGenerationStrategy {

    String getStrategyKey();

    String getDescription();

    int resolveSlotDurationMinutes(Doctor doctor);

    List<TimeSlot> generateAvailableSlots(
            Doctor doctor,
            DoctorSchedule schedule,
            LocalDate date,
            List<Appointment> existingActiveAppointments
    );
}
