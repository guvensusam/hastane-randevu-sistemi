package com.hospital.controller;

import com.hospital.domain.entity.User;
import com.hospital.dto.ManagementDtos;
import com.hospital.security.SessionManager;
import com.hospital.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final SessionManager sessionManager;

    public NotificationController(NotificationService notificationService, SessionManager sessionManager) {
        this.notificationService = notificationService;
        this.sessionManager = sessionManager;
    }

    @GetMapping
    public List<ManagementDtos.NotificationResponse> list(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User user = sessionManager.requireAuthenticated(token);
        return notificationService.getMyNotifications(user);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User user = sessionManager.requireAuthenticated(token);
        return Map.of("count", notificationService.countUnread(user));
    }

    @PutMapping("/{id}/read")
    public Map<String, String> read(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @PathVariable Long id) {
        User user = sessionManager.requireAuthenticated(token);
        notificationService.markAsRead(user, id);
        return Map.of("message", "Okundu.");
    }

    @PutMapping("/read-all")
    public Map<String, String> readAll(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        User user = sessionManager.requireAuthenticated(token);
        notificationService.markAllAsRead(user);
        return Map.of("message", "Tümü okundu.");
    }
}
