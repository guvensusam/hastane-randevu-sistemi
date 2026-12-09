package com.hospital.service;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AuditLog;
import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.DoctorSchedule;
import com.hospital.domain.entity.NotificationLog;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.Staff;
import com.hospital.domain.entity.User;
import com.hospital.dto.AppointmentDtos;
import com.hospital.dto.AuthDtos;
import com.hospital.dto.ManagementDtos;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;

public final class DtoMapper {

    private static final Map<DayOfWeek, String> TURKISH_DAYS = Map.of(
            DayOfWeek.MONDAY, "Pazartesi",
            DayOfWeek.TUESDAY, "Salı",
            DayOfWeek.WEDNESDAY, "Çarşamba",
            DayOfWeek.THURSDAY, "Perşembe",
            DayOfWeek.FRIDAY, "Cuma",
            DayOfWeek.SATURDAY, "Cumartesi",
            DayOfWeek.SUNDAY, "Pazar"
    );

    private DtoMapper() {}

    public static String toTurkishDay(DayOfWeek day) {
        return TURKISH_DAYS.getOrDefault(day, day.name());
    }

    public static AuthDtos.UserProfileResponse toUserProfile(User user) {
        String patientNumber = null, tcNo = null, bloodType = null, address = null;
        java.time.LocalDate birthDate = null;
        String title = null, licenseNumber = null, departmentName = null, polyclinicRoom = null;
        Long departmentId = null;
        Integer slotDuration = null;
        String employeeNumber = null, staffDepartment = null;

        if (user instanceof Patient p) {
            patientNumber = p.getPatientNumber();
            tcNo = p.getTcNo();
            birthDate = p.getBirthDate();
            bloodType = p.getBloodType();
            address = p.getAddress();
        } else if (user instanceof Doctor d) {
            title = d.getTitle();
            licenseNumber = d.getLicenseNumber();
            departmentId = d.getDepartment() != null ? d.getDepartment().getId() : null;
            departmentName = d.getDepartment() != null ? d.getDepartment().getName() : null;
            polyclinicRoom = d.getPolyclinicRoom();
            slotDuration = d.getSlotDurationMinutes();
        } else if (user instanceof Staff s) {
            employeeNumber = s.getEmployeeNumber();
            staffDepartment = s.getStaffDepartment();
        }

        return new AuthDtos.UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.getRoleDisplayName(),
                user.getAllowedPermissions(),
                user.isActive(),
                patientNumber,
                tcNo,
                birthDate,
                bloodType,
                address,
                title,
                licenseNumber,
                departmentId,
                departmentName,
                polyclinicRoom,
                slotDuration,
                employeeNumber,
                staffDepartment
        );
    }

    public static ManagementDtos.DepartmentResponse toDepartment(Department d) {
        return new ManagementDtos.DepartmentResponse(
                d.getId(),
                d.getName(),
                d.getDescription(),
                d.getDefaultSlotMinutes(),
                d.isActive()
        );
    }

    public static ManagementDtos.ScheduleResponse toSchedule(DoctorSchedule s) {
        return new ManagementDtos.ScheduleResponse(
                s.getId(),
                s.getDoctor().getId(),
                s.getDayOfWeek().name(),
                toTurkishDay(s.getDayOfWeek()),
                s.getStartTime(),
                s.getEndTime(),
                s.getBreakStartTime(),
                s.getBreakEndTime(),
                s.isActive()
        );
    }

    public static ManagementDtos.DoctorResponse toDoctor(Doctor d, List<DoctorSchedule> schedules) {
        List<ManagementDtos.ScheduleResponse> scheduleResponses = schedules == null
                ? List.of()
                : schedules.stream().map(DtoMapper::toSchedule).toList();
        return new ManagementDtos.DoctorResponse(
                d.getId(),
                d.getUsername(),
                d.getTitle(),
                d.getFirstName(),
                d.getLastName(),
                d.getTitledFullName(),
                d.getEmail(),
                d.getPhone(),
                d.getLicenseNumber(),
                d.getDepartment() != null ? d.getDepartment().getId() : null,
                d.getDepartment() != null ? d.getDepartment().getName() : "",
                d.getPolyclinicRoom(),
                d.getSlotDurationMinutes(),
                d.isActive(),
                scheduleResponses
        );
    }

    public static ManagementDtos.PatientSummaryResponse toPatientSummary(Patient p) {
        return new ManagementDtos.PatientSummaryResponse(
                p.getId(),
                p.getUsername(),
                p.getPatientNumber(),
                p.getTcNo(),
                p.getFirstName(),
                p.getLastName(),
                p.getFullName(),
                p.getEmail(),
                p.getPhone(),
                p.getBirthDate(),
                p.getBloodType(),
                p.getAddress(),
                p.isActive()
        );
    }

    public static AppointmentDtos.AppointmentResponse toAppointment(Appointment a) {
        return new AppointmentDtos.AppointmentResponse(
                a.getId(),
                a.getAppointmentCode(),
                a.getPatient().getId(),
                a.getPatient().getFullName(),
                a.getPatient().getPatientNumber(),
                a.getPatient().getPhone(),
                a.getPatient().getBloodType(),
                a.getDoctor().getId(),
                a.getDoctor().getTitledFullName(),
                a.getDoctor().getDepartment() != null ? a.getDoctor().getDepartment().getName() : "",
                a.getDoctor().getPolyclinicRoom(),
                a.getAppointmentDate(),
                a.getStartTime(),
                a.getEndTime(),
                a.getStatus().name(),
                a.getStatus().getTurkishLabel(),
                a.getComplaintNote(),
                a.getDoctorNote(),
                a.getCancellationReason(),
                a.getCreatedAt()
        );
    }

    public static ManagementDtos.NotificationResponse toNotification(NotificationLog n) {
        return new ManagementDtos.NotificationResponse(
                n.getId(),
                n.getChannel(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                n.getCreatedAt()
        );
    }

    public static ManagementDtos.AuditLogResponse toAuditLog(AuditLog a) {
        return new ManagementDtos.AuditLogResponse(
                a.getId(),
                a.getEventType(),
                a.getActorUsername(),
                a.getActorRole(),
                a.getAppointmentId(),
                a.getDetails(),
                a.getCreatedAt()
        );
    }
}
