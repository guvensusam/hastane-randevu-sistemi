package com.hospital;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.enums.AppointmentStatus;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AppointmentDtos;
import com.hospital.dto.AuthDtos;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.pattern.facade.HospitalOperationsFacade;
import com.hospital.pattern.factory.UserCreationParams;
import com.hospital.pattern.factory.UserFactory;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import com.hospital.pattern.state.AppointmentContext;
import com.hospital.pattern.state.AppointmentStateRegistry;
import com.hospital.repository.AuditLogRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.NotificationLogRepository;
import com.hospital.security.SessionManager;
import com.hospital.service.AppointmentService;
import com.hospital.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class HospitalApplicationTests {

    @Autowired AuthService authService;
    @Autowired SessionManager sessionManager;
    @Autowired AppointmentService appointmentService;
    @Autowired DoctorRepository doctorRepository;
    @Autowired AppointmentStateRegistry stateRegistry;
    @Autowired UserFactory userFactory;
    @Autowired AuditLogRepository auditLogRepository;
    @Autowired NotificationLogRepository notificationLogRepository;
    @Autowired HospitalOperationsFacade operationsFacade;

    private LocalDate nextMonday() {
        LocalDate d = LocalDate.now().plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.MONDAY) d = d.plusDays(1);
        return d;
    }

    @Test
    void singletonReturnsSameInstance() {
        assertSame(HospitalSystemConfig.getInstance(), HospitalSystemConfig.getInstance());
    }

    @Test
    void factoryCreatesCorrectSubclass() {
        UserCreationParams p = new UserCreationParams();
        p.setRole(Role.STAFF);
        p.setUsername("x");
        p.setRawPassword("1234");
        p.setFirstName("A");
        p.setLastName("B");
        p.setEmail("x@y.com");
        assertEquals("Hastane Personeli", userFactory.createUser(p).getRoleDisplayName());
    }

    @Test
    void fullAppointmentFlowWithRulesStateAndObserver() {
        var patient = sessionManager.requireAuthenticated(
                authService.login(new AuthDtos.LoginRequest("hasta", "123456")).token());
        var doctor = sessionManager.requireAuthenticated(
                authService.login(new AuthDtos.LoginRequest("dr.elif", "123456")).token());
        LocalDate monday = nextMonday();
        long auditBefore = auditLogRepository.count();

        // Uygun saatler yalnızca çalışma saatleri içinde ve mola dışında listelenir
        var slots = appointmentService.getAvailableSlots(doctor.getId(), monday, null);
        assertTrue(slots.workingDay());
        assertTrue(slots.availableSlots().stream().noneMatch(s -> s.startTime().startsWith("12:")));

        var created = appointmentService.createAppointment(patient,
                new AppointmentDtos.CreateAppointmentRequest(doctor.getId(), null, monday, LocalTime.of(9, 0), "test", null));
        assertEquals("SCHEDULED", created.status());

        // Observer: denetim kaydı ve bildirim oluştu
        assertTrue(auditLogRepository.count() > auditBefore);
        assertTrue(notificationLogRepository.countByRecipientUserIdAndReadFalse(patient.getId()) > 0);

        // Çakışma engeli
        assertThrows(BusinessException.class, () -> appointmentService.createAppointment(patient,
                new AppointmentDtos.CreateAppointmentRequest(doctor.getId(), null, monday, LocalTime.of(9, 0), "", null)));

        // Çalışma saati dışı engeli
        assertThrows(BusinessException.class, () -> appointmentService.createAppointment(patient,
                new AppointmentDtos.CreateAppointmentRequest(doctor.getId(), null, monday, LocalTime.of(20, 0), "", null)));

        // Hasta, doktor işlemi yapamaz (RBAC)
        assertThrows(ForbiddenException.class, () -> appointmentService.completeAppointment(patient, created.id(), null));

        // State: tamamlanan randevu iptal edilemez
        appointmentService.completeAppointment(doctor, created.id(), new AppointmentDtos.DoctorActionRequest("ok"));
        assertThrows(IllegalStateException.class, () -> appointmentService.cancelAppointment(doctor, created.id(), null));
    }

    @Test
    void cancelledStateRejectsTransitions() {
        Appointment a = new Appointment();
        a.setStatus(AppointmentStatus.CANCELLED);
        AppointmentContext ctx = stateRegistry.createContext(a);
        assertThrows(IllegalStateException.class, () -> ctx.complete(null));
        assertThrows(IllegalStateException.class, () -> ctx.reschedule(LocalDate.now(), LocalTime.NOON, LocalTime.of(13, 0)));
    }

    @Test
    void facadeDeactivatesDoctorAndCancelsFutureAppointments() {
        var staff = sessionManager.requireAuthenticated(
                authService.login(new AuthDtos.LoginRequest("personel", "123456")).token());
        var patient = sessionManager.requireAuthenticated(
                authService.login(new AuthDtos.LoginRequest("zeynep.hasta", "123456")).token());
        var doctor = doctorRepository.findAll().stream()
                .filter(d -> d.getUsername().equals("dr.can")).findFirst().orElseThrow();

        var created = appointmentService.createAppointment(patient,
                new AppointmentDtos.CreateAppointmentRequest(doctor.getId(), null, nextMonday(), LocalTime.of(15, 0), "facade testi", null));

        // Hasta, Facade'in personel işlemini çağıramaz
        assertThrows(ForbiddenException.class, () -> operationsFacade.deactivateDoctor(patient, doctor.getId()));

        var result = operationsFacade.deactivateDoctor(staff, doctor.getId());

        assertTrue(result.cancelledAppointmentCodes().contains(created.appointmentCode()));
        assertFalse(doctorRepository.findById(doctor.getId()).orElseThrow().isActive());

        // Hastanın özet ekranında artık bu randevu "yaklaşan" değil, iptal edilmiş geçmiş kayıt olarak görünür
        var overview = operationsFacade.getPatientOverview(patient);
        assertTrue(overview.upcomingAppointments().stream().noneMatch(a -> a.id().equals(created.id())));
        assertTrue(overview.pastAppointments().stream()
                .anyMatch(a -> a.id().equals(created.id()) && a.status().equals("CANCELLED")));
    }
}
