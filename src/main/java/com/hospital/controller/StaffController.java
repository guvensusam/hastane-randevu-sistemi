package com.hospital.controller;

import com.hospital.domain.entity.User;
import com.hospital.domain.enums.AppointmentStatus;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AppointmentDtos;
import com.hospital.dto.AuthDtos;
import com.hospital.dto.FacadeDtos;
import com.hospital.dto.ManagementDtos;
import com.hospital.pattern.facade.HospitalOperationsFacade;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import com.hospital.pattern.strategy.SlotStrategyContext;
import com.hospital.repository.AuditLogRepository;
import com.hospital.security.SessionManager;
import com.hospital.service.AppointmentService;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.DtoMapper;
import com.hospital.service.PatientService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Hastane personeline (STAFF) özel yönetim uç noktaları. */
@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private static final String H = "X-Auth-Token";

    private final SessionManager sessionManager;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DepartmentService departmentService;
    private final AppointmentService appointmentService;
    private final SlotStrategyContext slotStrategyContext;
    private final AuditLogRepository auditLogRepository;
    private final HospitalOperationsFacade operationsFacade;

    public StaffController(SessionManager sessionManager, PatientService patientService,
                           DoctorService doctorService, DepartmentService departmentService,
                           AppointmentService appointmentService, SlotStrategyContext slotStrategyContext,
                           AuditLogRepository auditLogRepository,
                           HospitalOperationsFacade operationsFacade) {
        this.sessionManager = sessionManager;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        this.appointmentService = appointmentService;
        this.slotStrategyContext = slotStrategyContext;
        this.auditLogRepository = auditLogRepository;
        this.operationsFacade = operationsFacade;
    }

    private User staff(String token) {
        return sessionManager.requireRoles(token, Role.STAFF);
    }

    // ---------- Hastalar ----------
    @GetMapping("/patients")
    public List<ManagementDtos.PatientSummaryResponse> patients(@RequestHeader(value = H, required = false) String token,
                                                                @RequestParam(required = false) String q) {
        staff(token);
        return patientService.searchPatients(q);
    }

    @PostMapping("/patients")
    public ManagementDtos.PatientSummaryResponse createPatient(@RequestHeader(value = H, required = false) String token,
                                                               @RequestBody AuthDtos.PatientRegisterRequest req) {
        staff(token);
        return patientService.createPatientByStaff(req);
    }

    @PutMapping("/patients/{id}")
    public ManagementDtos.PatientSummaryResponse updatePatient(@RequestHeader(value = H, required = false) String token,
                                                               @PathVariable Long id,
                                                               @RequestBody ManagementDtos.UpdatePatientByStaffRequest req) {
        User actor = staff(token);
        // Düzenleme ekranından "Pasif" seçilirse de randevular Facade üzerinden iptal edilir
        if (Boolean.FALSE.equals(req.active())) {
            operationsFacade.deactivatePatient(actor, id);
        }
        return patientService.updatePatientByStaff(id, req);
    }

    /** Facade: hastanın ileri tarihli randevularını iptal eder, ardından hastayı pasifleştirir. */
    @DeleteMapping("/patients/{id}")
    public FacadeDtos.DeactivationResult deletePatient(@RequestHeader(value = H, required = false) String token,
                                                       @PathVariable Long id) {
        return operationsFacade.deactivatePatient(staff(token), id);
    }

    // ---------- Doktorlar ----------
    @GetMapping("/doctors")
    public List<ManagementDtos.DoctorResponse> doctors(@RequestHeader(value = H, required = false) String token,
                                                       @RequestParam(required = false) String q,
                                                       @RequestParam(required = false) Long departmentId) {
        staff(token);
        return doctorService.searchDoctors(q, departmentId, true);
    }

    @PostMapping("/doctors")
    public ManagementDtos.DoctorResponse createDoctor(@RequestHeader(value = H, required = false) String token,
                                                      @RequestBody ManagementDtos.CreateDoctorRequest req) {
        staff(token);
        return doctorService.createDoctor(req);
    }

    @PutMapping("/doctors/{id}")
    public ManagementDtos.DoctorResponse updateDoctor(@RequestHeader(value = H, required = false) String token,
                                                      @PathVariable Long id,
                                                      @RequestBody ManagementDtos.UpdateDoctorRequest req) {
        User actor = staff(token);
        // Düzenleme ekranından "Pasif" seçilirse de randevular Facade üzerinden iptal edilir
        if (Boolean.FALSE.equals(req.active())) {
            operationsFacade.deactivateDoctor(actor, id);
        }
        return doctorService.updateDoctor(id, req);
    }

    /** Facade: doktorun ileri tarihli randevularını iptal eder (hastalara bildirim gider), ardından doktoru pasifleştirir. */
    @DeleteMapping("/doctors/{id}")
    public FacadeDtos.DeactivationResult deleteDoctor(@RequestHeader(value = H, required = false) String token,
                                                      @PathVariable Long id) {
        return operationsFacade.deactivateDoctor(staff(token), id);
    }

    @GetMapping("/doctors/{id}/schedules")
    public List<ManagementDtos.ScheduleResponse> doctorSchedules(@RequestHeader(value = H, required = false) String token,
                                                                 @PathVariable Long id) {
        staff(token);
        return doctorService.getDoctorSchedules(id);
    }

    @PostMapping("/doctors/{id}/schedules")
    public ManagementDtos.ScheduleResponse saveDoctorSchedule(@RequestHeader(value = H, required = false) String token,
                                                              @PathVariable Long id,
                                                              @RequestBody ManagementDtos.ScheduleRequest req) {
        return doctorService.saveOrUpdateSchedule(staff(token), id, req);
    }

    @DeleteMapping("/doctors/{id}/schedules/{scheduleId}")
    public Map<String, String> deleteDoctorSchedule(@RequestHeader(value = H, required = false) String token,
                                                    @PathVariable Long id, @PathVariable Long scheduleId) {
        doctorService.deleteSchedule(staff(token), id, scheduleId);
        return Map.of("message", "Çalışma günü silindi.");
    }

    // ---------- Branşlar ----------
    @GetMapping("/departments")
    public List<ManagementDtos.DepartmentResponse> departments(@RequestHeader(value = H, required = false) String token) {
        staff(token);
        return departmentService.listDepartments(false);
    }

    @PostMapping("/departments")
    public ManagementDtos.DepartmentResponse createDepartment(@RequestHeader(value = H, required = false) String token,
                                                              @RequestBody ManagementDtos.DepartmentRequest req) {
        staff(token);
        return departmentService.createDepartment(req);
    }

    @PutMapping("/departments/{id}")
    public ManagementDtos.DepartmentResponse updateDepartment(@RequestHeader(value = H, required = false) String token,
                                                              @PathVariable Long id,
                                                              @RequestBody ManagementDtos.DepartmentRequest req) {
        staff(token);
        return departmentService.updateDepartment(id, req);
    }

    @DeleteMapping("/departments/{id}")
    public Map<String, String> deleteDepartment(@RequestHeader(value = H, required = false) String token, @PathVariable Long id) {
        staff(token);
        departmentService.deleteDepartment(id);
        return Map.of("message", "Branş pasif duruma alındı.");
    }

    // ---------- Randevular, analiz, konfigürasyon ----------
    @GetMapping("/appointments")
    public List<AppointmentDtos.AppointmentResponse> appointments(
            @RequestHeader(value = H, required = false) String token,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        staff(token);
        return appointmentService.filterAllAppointmentsForStaff(doctorId, patientId, status, startDate, endDate);
    }

    @GetMapping("/analytics")
    public ManagementDtos.StaffAnalyticsResponse analytics(@RequestHeader(value = H, required = false) String token) {
        staff(token);
        return appointmentService.getStaffWorkloadAnalytics();
    }

    @GetMapping("/audit-logs")
    public List<ManagementDtos.AuditLogResponse> auditLogs(@RequestHeader(value = H, required = false) String token) {
        staff(token);
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc().stream().map(DtoMapper::toAuditLog).toList();
    }

    @GetMapping("/config")
    public ManagementDtos.SystemConfigResponse config(@RequestHeader(value = H, required = false) String token) {
        staff(token);
        return buildConfig();
    }

    @PutMapping("/config")
    public ManagementDtos.SystemConfigResponse updateConfig(@RequestHeader(value = H, required = false) String token,
                                                            @RequestBody ManagementDtos.SystemConfigRequest req) {
        staff(token);
        HospitalSystemConfig.getInstance().updateConfig(req.hospitalName(), req.defaultSlotDurationMinutes(),
                req.minCancelNoticeHours(), req.maxActiveAppointmentsPerPatient(), req.activeSlotStrategyKey());
        return buildConfig();
    }

    private ManagementDtos.SystemConfigResponse buildConfig() {
        HospitalSystemConfig c = HospitalSystemConfig.getInstance();
        return new ManagementDtos.SystemConfigResponse(c.getHospitalName(), c.getDefaultSlotDurationMinutes(),
                c.getMinCancelNoticeHours(), c.getMaxActiveAppointmentsPerPatient(), c.getActiveSlotStrategyKey(),
                slotStrategyContext.listAvailableStrategies());
    }
}
