package com.hospital.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class AppointmentDtos {

    private AppointmentDtos() {}

    public record CreateAppointmentRequest(
            Long doctorId,
            Long patientId, // Personel oluşturuyorsa belirtilebilir; hasta kendi oturumundan alınır
            LocalDate appointmentDate,
            LocalTime startTime,
            String complaintNote,
            String strategyKey
    ) {}

    public record RescheduleRequest(
            LocalDate newDate,
            LocalTime newStartTime,
            String strategyKey
    ) {}

    public record CancelRequest(String reason) {}

    public record DoctorActionRequest(String doctorNote) {}

    public record SlotResponse(
            String startTime,
            String endTime,
            String label
    ) {}

    public record AvailableSlotsResponse(
            Long doctorId,
            String doctorName,
            LocalDate date,
            String strategyUsed,
            int slotDurationMinutes,
            boolean workingDay,
            String scheduleSummary,
            List<SlotResponse> availableSlots
    ) {}

    public record AppointmentResponse(
            Long id,
            String appointmentCode,
            Long patientId,
            String patientName,
            String patientNumber,
            String patientPhone,
            String patientBloodType,
            Long doctorId,
            String doctorName,
            String departmentName,
            String polyclinicRoom,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            String statusLabel,
            String complaintNote,
            String doctorNote,
            String cancellationReason,
            LocalDateTime createdAt
    ) {}
}
