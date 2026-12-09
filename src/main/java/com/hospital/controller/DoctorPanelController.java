package com.hospital.controller;

import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.dto.ManagementDtos;
import com.hospital.security.SessionManager;
import com.hospital.service.DoctorService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Doktorun kendi çalışma takvimini yönettiği uç noktalar. */
@RestController
@RequestMapping("/api/doctor")
public class DoctorPanelController {

    private final DoctorService doctorService;
    private final SessionManager sessionManager;

    public DoctorPanelController(DoctorService doctorService, SessionManager sessionManager) {
        this.doctorService = doctorService;
        this.sessionManager = sessionManager;
    }

    @GetMapping("/schedules")
    public List<ManagementDtos.ScheduleResponse> mySchedules(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User doctor = sessionManager.requireRoles(token, Role.DOCTOR);
        return doctorService.getDoctorSchedules(doctor.getId());
    }

    @PostMapping("/schedules")
    public ManagementDtos.ScheduleResponse saveSchedule(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestBody ManagementDtos.ScheduleRequest request) {
        User doctor = sessionManager.requireRoles(token, Role.DOCTOR);
        return doctorService.saveOrUpdateSchedule(doctor, doctor.getId(), request);
    }

    @DeleteMapping("/schedules/{scheduleId}")
    public Map<String, String> deleteSchedule(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long scheduleId) {
        User doctor = sessionManager.requireRoles(token, Role.DOCTOR);
        doctorService.deleteSchedule(doctor, doctor.getId(), scheduleId);
        return Map.of("message", "Çalışma günü silindi.");
    }
}
