package com.hospital.controller;

import com.hospital.domain.entity.User;
import com.hospital.dto.AuthDtos;
import com.hospital.security.SessionManager;
import com.hospital.service.AuthService;
import com.hospital.service.DtoMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SessionManager sessionManager;

    public AuthController(AuthService authService, SessionManager sessionManager) {
        this.authService = authService;
        this.sessionManager = sessionManager;
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    public AuthDtos.AuthResponse register(@RequestBody AuthDtos.PatientRegisterRequest request) {
        return authService.registerPatient(request);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.logout(token);
        return Map.of("message", "Çıkış yapıldı.");
    }

    @GetMapping("/me")
    public AuthDtos.UserProfileResponse me(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User user = sessionManager.requireAuthenticated(token);
        return DtoMapper.toUserProfile(user);
    }

    @PutMapping("/me")
    public AuthDtos.UserProfileResponse updateMe(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestBody AuthDtos.ProfileUpdateRequest request) {
        User user = sessionManager.requireAuthenticated(token);
        return authService.updateOwnProfile(user, request);
    }
}
