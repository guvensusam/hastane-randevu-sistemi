package com.hospital.dto;

import java.util.List;

/**
 * HospitalOperationsFacade'in döndürdüğü birleşik (birden fazla servisten derlenen) yanıtlar.
 */
public final class FacadeDtos {

    private FacadeDtos() {}

    /** Doktor/hasta pasifleştirme sürecinin özeti: kaç randevu iptal edildi, hangileri. */
    public record DeactivationResult(
            Long userId,
            int cancelledAppointmentCount,
            List<String> cancelledAppointmentCodes,
            String message
    ) {}

    /** Hastanın "Özet" ekranı: yaklaşan randevular, geçmiş randevular ve bildirim durumu tek yanıtta. */
    public record PatientOverviewResponse(
            List<AppointmentDtos.AppointmentResponse> upcomingAppointments,
            List<AppointmentDtos.AppointmentResponse> pastAppointments,
            long unreadNotificationCount,
            List<ManagementDtos.NotificationResponse> recentNotifications
    ) {}
}
