package com.hospital.controller;

import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.dto.FacadeDtos;
import com.hospital.pattern.facade.HospitalOperationsFacade;
import com.hospital.security.SessionManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Hasta paneline özel birleşik ekran verileri (Facade üzerinden). */
@RestController
@RequestMapping("/api/patient")
public class PatientPortalController {

    private final HospitalOperationsFacade operationsFacade;
    private final SessionManager sessionManager;

    public PatientPortalController(HospitalOperationsFacade operationsFacade, SessionManager sessionManager) {
        this.operationsFacade = operationsFacade;
        this.sessionManager = sessionManager;
    }

    @GetMapping("/overview")
    public FacadeDtos.PatientOverviewResponse overview(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User patient = sessionManager.requireRoles(token, Role.PATIENT);
        return operationsFacade.getPatientOverview(patient);
    }
}
