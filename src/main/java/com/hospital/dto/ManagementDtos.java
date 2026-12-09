package com.hospital.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class ManagementDtos {

    private ManagementDtos() {}

    public record DepartmentRequest(String name, String description, Integer defaultSlotMinutes, Boolean active) {}

    public record DepartmentResponse(
            Long id,
            String name,
            String description,
            int defaultSlotMinutes,
            boolean active
    ) {}

    public record CreateDoctorRequest(
            String username,
            String password,
            String firstName,
            String lastName,
            String email,
            String phone,
            String title,
            String licenseNumber,
            Long departmentId,
            String polyclinicRoom,
            Integer slotDurationMinutes
    ) {}

    public record UpdateDoctorRequest(
            String firstName,
            String lastName,
            String email,
            String phone,
            String title,
            Long departmentId,
            String polyclinicRoom,
            Integer slotDurationMinutes,
            Boolean active
    ) {}

    public record DoctorResponse(
            Long id,
            String username,
            String title,
            String firstName,
            String lastName,
            String titledFullName,
            String email,
            String phone,
            String licenseNumber,
            Long departmentId,
            String departmentName,
            String polyclinicRoom,
            int slotDurationMinutes,
            boolean active,
            List<ScheduleResponse> schedules
    ) {}

    public record ScheduleRequest(
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            LocalTime breakStartTime,
            LocalTime breakEndTime,
            Boolean active
    ) {}

    public record ScheduleResponse(
            Long id,
            Long doctorId,
            String dayOfWeek,
            String dayTurkish,
            LocalTime startTime,
            LocalTime endTime,
            LocalTime breakStartTime,
            LocalTime breakEndTime,
            boolean active
    ) {}

    public record UpdatePatientByStaffRequest(
            String firstName,
            String lastName,
            String email,
            String phone,
            LocalDate birthDate,
            String bloodType,
            String address,
            Boolean active
    ) {}

    public record PatientSummaryResponse(
            Long id,
            String username,
            String patientNumber,
            String tcNo,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String phone,
            LocalDate birthDate,
            String bloodType,
            String address,
            boolean active
    ) {}

    public record DoctorWorkloadResponse(
            Long doctorId,
            String doctorName,
            String departmentName,
            String polyclinicRoom,
            int weeklyWorkingDays,
            double weeklyWorkingHours,
            long totalAppointments,
            long scheduledCount,
            long completedCount,
            long noShowCount,
            long cancelledCount
    ) {}

    public record StaffAnalyticsResponse(
            long totalPatients,
            long totalDoctors,
            long totalDepartments,
            long totalAppointments,
            long activeScheduledAppointments,
            Map<String, Long> observerEventMetrics,
            List<DoctorWorkloadResponse> doctorWorkloads
    ) {}

    public record SystemConfigRequest(
            String hospitalName,
            int defaultSlotDurationMinutes,
            int minCancelNoticeHours,
            int maxActiveAppointmentsPerPatient,
            String activeSlotStrategyKey
    ) {}

    public record SystemConfigResponse(
            String hospitalName,
            int defaultSlotDurationMinutes,
            int minCancelNoticeHours,
            int maxActiveAppointmentsPerPatient,
            String activeSlotStrategyKey,
            List<Map<String, String>> availableStrategies
    ) {}

    public record NotificationResponse(
            Long id,
            String channel,
            String title,
            String message,
            boolean read,
            LocalDateTime createdAt
    ) {}

    public record AuditLogResponse(
            Long id,
            String eventType,
            String actorUsername,
            String actorRole,
            Long appointmentId,
            String details,
            LocalDateTime createdAt
    ) {}
}
