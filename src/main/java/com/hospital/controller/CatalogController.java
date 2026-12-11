package com.hospital.controller;

import com.hospital.domain.enums.Role;
import com.hospital.dto.AppointmentDtos;
import com.hospital.dto.ManagementDtos;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import com.hospital.security.SessionManager;
import com.hospital.service.AppointmentService;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Giriş yapmış tüm roller için ortak okuma uç noktaları (branş listesi, doktor arama, uygun saatler).
 */
@RestController
@RequestMapping("/api/public")
public class CatalogController {

    private final DepartmentService departmentService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final SessionManager sessionManager;

    public CatalogController(DepartmentService departmentService, DoctorService doctorService,
                             AppointmentService appointmentService, SessionManager sessionManager) {
        this.departmentService = departmentService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.sessionManager = sessionManager;
    }

    /** Giriş yapmadan da erişilebilen genel hastane bilgisi (üst başlık kalıcılığı için). */
    @GetMapping("/info")
    public Map<String, Object> info() {
        HospitalSystemConfig cfg = HospitalSystemConfig.getInstance();
        return Map.of(
                "hospitalName", cfg.getHospitalName(),
                "defaultSlotDurationMinutes", cfg.getDefaultSlotDurationMinutes()
        );
    }

    @GetMapping("/departments")
    public List<ManagementDtos.DepartmentResponse> departments(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        sessionManager.requireAuthenticated(token);
        return departmentService.listDepartments(true);
    }

    @GetMapping("/doctors")
    public List<ManagementDtos.DoctorResponse> doctors(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId) {
        sessionManager.requireAuthenticated(token);
        return doctorService.searchDoctors(q, departmentId, false);
    }

    @GetMapping("/doctors/{doctorId}/slots")
    public AppointmentDtos.AvailableSlotsResponse slots(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String strategy) {
        sessionManager.requireRoles(token, Role.PATIENT, Role.STAFF, Role.DOCTOR);
        return appointmentService.getAvailableSlots(doctorId, date, strategy);
    }
}
