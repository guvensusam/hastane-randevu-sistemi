package com.hospital.pattern.facade;

import com.hospital.domain.entity.User;
import com.hospital.domain.enums.AppointmentStatus;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AppointmentDtos;
import com.hospital.dto.FacadeDtos;
import com.hospital.dto.ManagementDtos;
import com.hospital.exception.ForbiddenException;
import com.hospital.service.AppointmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.NotificationService;
import com.hospital.service.PatientService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * EK TASARIM DESENİ #2: FACADE
 *
 * Birden fazla servisi (DoctorService, PatientService, AppointmentService,
 * NotificationService) ilgilendiren karmaşık iş süreçlerini tek ve basit bir
 * arayüzün arkasında toplar. Controller'lar bu alt sistemlerin hangi sırayla
 * çağrılacağını bilmek zorunda kalmaz; yalnızca Facade'in tek metodunu çağırır.
 *
 * Desen olmasaydı: "Doktoru pasifleştir" işlemi için controller'ın önce doktorun
 * gelecekteki randevularını bulması, her birini State deseniyle iptal etmesi
 * (Observer bildirimleri de bu sırada tetiklenir) ve en son doktoru pasifleştirmesi
 * gerekirdi. Bu sıra her controller'da tekrar yazılır, unutulursa pasif doktora
 * ait "Planlandı" durumunda sahipsiz randevular kalırdı.
 */
@Component
public class HospitalOperationsFacade {

    private static final int RECENT_NOTIFICATION_LIMIT = 5;

    private final DoctorService doctorService;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;

    public HospitalOperationsFacade(
            DoctorService doctorService,
            PatientService patientService,
            AppointmentService appointmentService,
            NotificationService notificationService
    ) {
        this.doctorService = doctorService;
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
    }

    /**
     * Süreç: (1) doktorun ileri tarihli aktif randevularını bul,
     * (2) her birini iptal et (State geçişi + Observer bildirimi hastaya gider),
     * (3) doktoru pasif duruma al. Tek transaction: bir adım hata verirse hepsi geri alınır.
     */
    @Transactional
    public FacadeDtos.DeactivationResult deactivateDoctor(User actor, Long doctorId) {
        requireStaff(actor);
        ManagementDtos.DoctorResponse doctor = doctorService.getDoctor(doctorId);

        List<String> cancelledCodes = cancelFutureAppointments(
                actor,
                appointmentService.filterAllAppointmentsForStaff(
                        doctorId, null, AppointmentStatus.SCHEDULED, LocalDate.now(), null),
                doctor.titledFullName() + " pasif duruma alındığı için randevu hastane tarafından iptal edildi."
        );

        doctorService.deactivateDoctor(doctorId);

        return new FacadeDtos.DeactivationResult(
                doctorId,
                cancelledCodes.size(),
                cancelledCodes,
                doctor.titledFullName() + " pasif duruma alındı. İptal edilen randevu sayısı: " + cancelledCodes.size()
        );
    }

    /**
     * Süreç: (1) hastanın ileri tarihli aktif randevularını bul, (2) iptal et
     * (doktorun takviminde o saatler yeniden müsait olur ve doktora bildirim gider),
     * (3) hastayı pasif duruma al.
     */
    @Transactional
    public FacadeDtos.DeactivationResult deactivatePatient(User actor, Long patientId) {
        requireStaff(actor);

        List<String> cancelledCodes = cancelFutureAppointments(
                actor,
                appointmentService.filterAllAppointmentsForStaff(
                        null, patientId, AppointmentStatus.SCHEDULED, LocalDate.now(), null),
                "Hasta kaydı pasif duruma alındığı için randevu hastane tarafından iptal edildi."
        );

        patientService.deactivatePatient(patientId);

        return new FacadeDtos.DeactivationResult(
                patientId,
                cancelledCodes.size(),
                cancelledCodes,
                "Hasta pasif duruma alındı. İptal edilen randevu sayısı: " + cancelledCodes.size()
        );
    }

    /**
     * Hasta "Özet" ekranı için randevu servisi ve bildirim servisinden gelen verileri
     * tek yanıtta birleştirir: yaklaşan randevular, geçmiş randevular, okunmamış bildirimler.
     */
    public FacadeDtos.PatientOverviewResponse getPatientOverview(User patient) {
        if (patient == null || patient.getRole() != Role.PATIENT) {
            throw new ForbiddenException("Bu ekran yalnızca hastalar içindir.");
        }

        List<AppointmentDtos.AppointmentResponse> all = appointmentService.getMyAppointments(patient, null, null);
        LocalDateTime now = LocalDateTime.now();

        List<AppointmentDtos.AppointmentResponse> upcoming = all.stream()
                .filter(a -> AppointmentStatus.SCHEDULED.name().equals(a.status()) && startsAt(a).isAfter(now))
                .sorted((x, y) -> startsAt(x).compareTo(startsAt(y)))
                .toList();

        List<AppointmentDtos.AppointmentResponse> past = all.stream()
                .filter(a -> !upcoming.contains(a))
                .toList();

        List<ManagementDtos.NotificationResponse> recent = notificationService.getMyNotifications(patient)
                .stream()
                .limit(RECENT_NOTIFICATION_LIMIT)
                .toList();

        return new FacadeDtos.PatientOverviewResponse(
                upcoming,
                past,
                notificationService.countUnread(patient),
                recent
        );
    }

    // ------------------------------------------------------------------ yardımcılar

    private List<String> cancelFutureAppointments(
            User actor,
            List<AppointmentDtos.AppointmentResponse> scheduledAppointments,
            String reason
    ) {
        LocalDateTime now = LocalDateTime.now();
        List<String> cancelledCodes = new ArrayList<>();
        for (AppointmentDtos.AppointmentResponse appointment : scheduledAppointments) {
            if (startsAt(appointment).isAfter(now)) {
                // AppointmentService.cancelAppointment içinde State (Scheduled -> Cancelled)
                // ve Observer (bildirim + denetim kaydı) zaten çalışır; Facade sadece süreci yönetir.
                appointmentService.cancelAppointment(actor, appointment.id(), new AppointmentDtos.CancelRequest(reason));
                cancelledCodes.add(appointment.appointmentCode());
            }
        }
        return cancelledCodes;
    }

    private static LocalDateTime startsAt(AppointmentDtos.AppointmentResponse appointment) {
        return LocalDateTime.of(appointment.appointmentDate(), appointment.startTime());
    }

    private static void requireStaff(User actor) {
        if (actor == null || actor.getRole() != Role.STAFF) {
            throw new ForbiddenException("Bu işlem yalnızca hastane personeli tarafından yapılabilir.");
        }
    }
}
