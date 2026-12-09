package com.hospital.controller;

import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AppointmentDtos;
import com.hospital.security.SessionManager;
import com.hospital.service.AppointmentService;
import org.springframework.format.annotation.DateTimeFormat;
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

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final SessionManager sessionManager;

    public AppointmentController(AppointmentService appointmentService, SessionManager sessionManager) {
        this.appointmentService = appointmentService;
        this.sessionManager = sessionManager;
    }

    /** Hasta kendi randevularını, doktor kendisine atanan randevuları görür. */
    @GetMapping("/my")
    public List<AppointmentDtos.AppointmentResponse> my(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        User user = sessionManager.requireRoles(token, Role.PATIENT, Role.DOCTOR);
        return appointmentService.getMyAppointments(user, startDate, endDate);
    }

    @PostMapping
    public AppointmentDtos.AppointmentResponse create(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestBody AppointmentDtos.CreateAppointmentRequest request) {
        User user = sessionManager.requireRoles(token, Role.PATIENT, Role.STAFF);
        return appointmentService.createAppointment(user, request);
    }

    @PutMapping("/{id}/reschedule")
    public AppointmentDtos.AppointmentResponse reschedule(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long id,
            @RequestBody AppointmentDtos.RescheduleRequest request) {
        User user = sessionManager.requireRoles(token, Role.PATIENT, Role.STAFF);
        return appointmentService.rescheduleAppointment(user, id, request);
    }

    @PutMapping("/{id}/cancel")
    public AppointmentDtos.AppointmentResponse cancel(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDtos.CancelRequest request) {
        User user = sessionManager.requireAuthenticated(token);
        return appointmentService.cancelAppointment(user, id, request);
    }

    @PutMapping("/{id}/complete")
    public AppointmentDtos.AppointmentResponse complete(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDtos.DoctorActionRequest request) {
        User user = sessionManager.requireRoles(token, Role.DOCTOR);
        return appointmentService.completeAppointment(user, id, request);
    }

    @PutMapping("/{id}/no-show")
    public AppointmentDtos.AppointmentResponse noShow(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDtos.DoctorActionRequest request) {
        User user = sessionManager.requireRoles(token, Role.DOCTOR);
        return appointmentService.markNoShow(user, id, request);
    }

    @PutMapping("/{id}/note")
    public AppointmentDtos.AppointmentResponse note(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long id,
            @RequestBody AppointmentDtos.DoctorActionRequest request) {
        User user = sessionManager.requireRoles(token, Role.DOCTOR);
        return appointmentService.updateDoctorNote(user, id, request);
    }
}
