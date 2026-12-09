package com.hospital.dto;

import java.time.LocalDate;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(String usernameOrEmail, String password) {}

    public record PatientRegisterRequest(
            String username,
            String password,
            String firstName,
            String lastName,
            String email,
            String phone,
            String tcNo,
            LocalDate birthDate,
            String bloodType,
            String address
    ) {}

    public record ProfileUpdateRequest(
            String firstName,
            String lastName,
            String email,
            String phone,
            String address,
            String bloodType,
            LocalDate birthDate,
            String newPassword
    ) {}

    public record UserProfileResponse(
            Long id,
            String username,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String phone,
            String role,
            String roleDisplayName,
            List<String> permissions,
            boolean active,
            // Patient-specific
            String patientNumber,
            String tcNo,
            LocalDate birthDate,
            String bloodType,
            String address,
            // Doctor-specific
            String title,
            String licenseNumber,
            Long departmentId,
            String departmentName,
            String polyclinicRoom,
            Integer slotDurationMinutes,
            // Staff-specific
            String employeeNumber,
            String staffDepartment
    ) {}

    public record AuthResponse(String token, UserProfileResponse user) {}
}
