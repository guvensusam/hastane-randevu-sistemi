package com.hospital.pattern.strategy;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.DoctorSchedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public abstract class BaseSlotStrategy implements SlotGenerationStrategy {

    @Override
    public List<TimeSlot> generateAvailableSlots(
            Doctor doctor,
            DoctorSchedule schedule,
            LocalDate date,
            List<Appointment> existingActiveAppointments
    ) {
        List<TimeSlot> availableSlots = new ArrayList<>();
        if (schedule == null || !schedule.isActive()) {
            return availableSlots;
        }

        int durationMinutes = Math.max(10, resolveSlotDurationMinutes(doctor));
        LocalTime cursor = schedule.getStartTime();
        LocalTime nowTime = LocalTime.now();
        boolean isToday = LocalDate.now().equals(date);

        while (!cursor.plusMinutes(durationMinutes).isAfter(schedule.getEndTime())) {
            LocalTime slotEnd = cursor.plusMinutes(durationMinutes);

            boolean overlapsBreak = schedule.getBreakStartTime() != null
                    && schedule.getBreakEndTime() != null
                    && cursor.isBefore(schedule.getBreakEndTime())
                    && slotEnd.isAfter(schedule.getBreakStartTime());

            boolean inPastToday = isToday && !cursor.isAfter(nowTime);

            boolean overlapsExisting = isOverlappingAny(cursor, slotEnd, existingActiveAppointments);

            if (!overlapsBreak && !inPastToday && !overlapsExisting) {
                availableSlots.add(new TimeSlot(cursor, slotEnd));
            }
            cursor = cursor.plusMinutes(durationMinutes);
        }

        return availableSlots;
    }

    private boolean isOverlappingAny(LocalTime start, LocalTime end, List<Appointment> appointments) {
        if (appointments == null) {
            return false;
        }
        for (Appointment appt : appointments) {
            if (start.isBefore(appt.getEndTime()) && end.isAfter(appt.getStartTime())) {
                return true;
            }
        }
        return false;
    }
}
