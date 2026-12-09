package com.hospital.service;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.DoctorSchedule;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.User;
import com.hospital.domain.enums.AppointmentStatus;
import com.hospital.domain.enums.Role;
import com.hospital.dto.AppointmentDtos;
import com.hospital.dto.ManagementDtos;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.pattern.builder.AppointmentBuilder;
import com.hospital.pattern.observer.AppointmentEvent;
import com.hospital.pattern.observer.AppointmentEventPublisher;
import com.hospital.pattern.observer.AppointmentEventType;
import com.hospital.pattern.observer.ScheduleMetricsObserver;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import com.hospital.pattern.state.AppointmentContext;
import com.hospital.pattern.state.AppointmentStateRegistry;
import com.hospital.pattern.strategy.SlotGenerationStrategy;
import com.hospital.pattern.strategy.SlotStrategyContext;
import com.hospital.pattern.strategy.TimeSlot;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DepartmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.DoctorScheduleRepository;
import com.hospital.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final SlotStrategyContext slotStrategyContext;
    private final AppointmentStateRegistry stateRegistry;
    private final AppointmentEventPublisher eventPublisher;
    private final ScheduleMetricsObserver metricsObserver;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            DepartmentRepository departmentRepository,
            DoctorScheduleRepository scheduleRepository,
            SlotStrategyContext slotStrategyContext,
            AppointmentStateRegistry stateRegistry,
            AppointmentEventPublisher eventPublisher,
            ScheduleMetricsObserver metricsObserver
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.departmentRepository = departmentRepository;
        this.scheduleRepository = scheduleRepository;
        this.slotStrategyContext = slotStrategyContext;
        this.stateRegistry = stateRegistry;
        this.eventPublisher = eventPublisher;
        this.metricsObserver = metricsObserver;
    }

    public AppointmentDtos.AvailableSlotsResponse getAvailableSlots(Long doctorId, LocalDate date, String strategyKey) {
        if (doctorId == null || date == null) {
            throw new BusinessException("Doktor ve tarih seçilmelidir.");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doktor bulunamadı."));

        if (!doctor.isActive()) {
            throw new BusinessException("Seçilen doktor şu an aktif değildir.");
        }

        SlotGenerationStrategy strategy = slotStrategyContext.resolve(strategyKey);
        int duration = strategy.resolveSlotDurationMinutes(doctor);

        if (date.isBefore(LocalDate.now())) {
            return new AppointmentDtos.AvailableSlotsResponse(
                    doctor.getId(),
                    doctor.getTitledFullName(),
                    date,
                    strategy.getStrategyKey(),
                    duration,
                    false,
                    "Geçmiş tarihler için randevu oluşturulamaz.",
                    List.of()
            );
        }

        DoctorSchedule schedule = scheduleRepository
                .findByDoctorIdAndDayOfWeekAndActiveTrue(doctorId, date.getDayOfWeek())
                .orElse(null);

        if (schedule == null) {
            return new AppointmentDtos.AvailableSlotsResponse(
                    doctor.getId(),
                    doctor.getTitledFullName(),
                    date,
                    strategy.getStrategyKey(),
                    duration,
                    false,
                    "Doktor " + DtoMapper.toTurkishDay(date.getDayOfWeek()) + " günü çalışmamaktadır.",
                    List.of()
            );
        }

        List<Appointment> existingActive = appointmentRepository.findByDoctorIdAndAppointmentDateAndStatusIn(
                doctorId, date, List.of(AppointmentStatus.SCHEDULED));

        List<TimeSlot> slots = strategy.generateAvailableSlots(doctor, schedule, date, existingActive);
        List<AppointmentDtos.SlotResponse> slotResponses = slots.stream()
                .map(s -> new AppointmentDtos.SlotResponse(s.getStartTime().toString(), s.getEndTime().toString(), s.getLabel()))
                .toList();

        String breakInfo = (schedule.getBreakStartTime() != null && schedule.getBreakEndTime() != null)
                ? " (Öğle arası: " + schedule.getBreakStartTime() + "-" + schedule.getBreakEndTime() + ")"
                : "";
        String summary = DtoMapper.toTurkishDay(date.getDayOfWeek()) + " "
                + schedule.getStartTime() + " - " + schedule.getEndTime() + breakInfo;

        return new AppointmentDtos.AvailableSlotsResponse(
                doctor.getId(),
                doctor.getTitledFullName(),
                date,
                strategy.getStrategyKey(),
                duration,
                true,
                summary,
                slotResponses
        );
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse createAppointment(
            User actor,
            AppointmentDtos.CreateAppointmentRequest request
    ) {
        if (request == null || request.doctorId() == null || request.appointmentDate() == null || request.startTime() == null) {
            throw new BusinessException("Doktor, tarih ve başlangıç saati seçilmelidir.");
        }

        Patient patient = resolvePatientForBooking(actor, request.patientId());
        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Seçilen doktor bulunamadı."));

        if (!doctor.isActive()) {
            throw new BusinessException("Pasif durumdaki doktordan randevu alınamaz.");
        }

        // Singleton konfigürasyonundan maksimum aktif randevu sayısı kuralı kontrol edilir
        HospitalSystemConfig config = HospitalSystemConfig.getInstance();
        long currentActiveCount = appointmentRepository.countByPatientIdAndStatus(patient.getId(), AppointmentStatus.SCHEDULED);
        if (currentActiveCount >= config.getMaxActiveAppointmentsPerPatient()) {
            throw new BusinessException("Bir hasta aynı anda en fazla "
                    + config.getMaxActiveAppointmentsPerPatient() + " aktif randevuya sahip olabilir.");
        }

        SlotGenerationStrategy strategy = slotStrategyContext.resolve(request.strategyKey());
        int duration = strategy.resolveSlotDurationMinutes(doctor);
        LocalTime startTime = request.startTime();
        LocalTime endTime = startTime.plusMinutes(duration);

        validateSlotBusinessRules(doctor, patient, request.appointmentDate(), startTime, endTime, null);

        // Ek Desen #2 (Builder): Randevu nesnesi adım adım doğrulanarak inşa edilir
        Appointment appointment = AppointmentBuilder.builder()
                .patient(patient)
                .doctor(doctor)
                .appointmentDate(request.appointmentDate())
                .timeRange(startTime, endTime)
                .status(AppointmentStatus.SCHEDULED)
                .complaintNote(request.complaintNote())
                .build();

        Appointment saved = appointmentRepository.save(appointment);

        // Zorunlu Desen #3 (Observer): İlgili gözlemcilere (Bildirim, Denetim, Metrik) olay yayınlanır
        eventPublisher.publish(new AppointmentEvent(
                AppointmentEventType.CREATED,
                saved,
                actor.getUsername(),
                actor.getRole().name(),
                "Yeni randevu oluşturuldu (" + saved.getAppointmentDate() + " " + saved.getStartTime() + ")."
        ));

        return DtoMapper.toAppointment(saved);
    }

    public List<AppointmentDtos.AppointmentResponse> getMyAppointments(
            User actor,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (actor.getRole() == Role.PATIENT) {
            return appointmentRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(actor.getId())
                    .stream()
                    .map(DtoMapper::toAppointment)
                    .toList();
        }
        if (actor.getRole() == Role.DOCTOR) {
            List<Appointment> appointments;
            if (startDate != null && endDate != null) {
                appointments = appointmentRepository
                        .findByDoctorIdAndAppointmentDateBetweenOrderByAppointmentDateAscStartTimeAsc(
                                actor.getId(), startDate, endDate);
            } else if (startDate != null) {
                appointments = appointmentRepository
                        .findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(actor.getId(), startDate);
            } else {
                appointments = appointmentRepository.findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(actor.getId());
            }
            return appointments.stream().map(DtoMapper::toAppointment).toList();
        }
        throw new ForbiddenException("Bu uç nokta yalnızca hasta ve doktorlar içindir.");
    }

    public List<AppointmentDtos.AppointmentResponse> filterAllAppointmentsForStaff(
            Long doctorId,
            Long patientId,
            AppointmentStatus status,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return appointmentRepository.filterAppointments(doctorId, patientId, status, startDate, endDate)
                .stream()
                .map(DtoMapper::toAppointment)
                .toList();
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse rescheduleAppointment(
            User actor,
            Long appointmentId,
            AppointmentDtos.RescheduleRequest request
    ) {
        if (request == null || request.newDate() == null || request.newStartTime() == null) {
            throw new BusinessException("Yeni tarih ve saat seçilmelidir.");
        }
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        enforcePatientOrStaffModifyAccess(actor, appointment);

        SlotGenerationStrategy strategy = slotStrategyContext.resolve(request.strategyKey());
        int duration = strategy.resolveSlotDurationMinutes(appointment.getDoctor());
        LocalTime newStart = request.newStartTime();
        LocalTime newEnd = newStart.plusMinutes(duration);

        validateSlotBusinessRules(appointment.getDoctor(), appointment.getPatient(), request.newDate(), newStart, newEnd, appointment.getId());

        String oldSlot = appointment.getAppointmentDate() + " " + appointment.getStartTime();

        // Zorunlu Desen #4 (State): Mevcut durum sınıfı yeniden planlamaya izin veriyorsa geçiş yapılır
        AppointmentContext context = stateRegistry.createContext(appointment);
        context.reschedule(request.newDate(), newStart, newEnd);

        Appointment saved = appointmentRepository.save(appointment);

        eventPublisher.publish(new AppointmentEvent(
                AppointmentEventType.RESCHEDULED,
                saved,
                actor.getUsername(),
                actor.getRole().name(),
                "Randevu " + oldSlot + " tarihinden " + saved.getAppointmentDate() + " " + saved.getStartTime() + " tarihine güncellendi."
        ));

        return DtoMapper.toAppointment(saved);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse cancelAppointment(
            User actor,
            Long appointmentId,
            AppointmentDtos.CancelRequest request
    ) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        enforceCancelAccess(actor, appointment);

        // Hasta kendi randevusunu iptal ediyorsa Singleton minimum iptal süresi kuralı kontrol edilir
        if (actor.getRole() == Role.PATIENT) {
            int minHours = HospitalSystemConfig.getInstance().getMinCancelNoticeHours();
            LocalDateTime appointmentDateTime = LocalDateTime.of(appointment.getAppointmentDate(), appointment.getStartTime());
            if (LocalDateTime.now().plusHours(minHours).isAfter(appointmentDateTime)) {
                throw new BusinessException("Randevuya " + minHours
                        + " saatten az süre kaldığı için hasta tarafından iptal edilemez. Lütfen hastane personeline başvurunuz.");
            }
        }

        String reason = (request != null && request.reason() != null && !request.reason().isBlank())
                ? request.reason().trim()
                : actor.getRoleDisplayName() + " tarafından iptal edildi.";

        // Zorunlu Desen #4 (State): İptal geçişi polimorfik olarak durum nesnesine devredilir
        AppointmentContext context = stateRegistry.createContext(appointment);
        context.cancel(reason);

        Appointment saved = appointmentRepository.save(appointment);

        eventPublisher.publish(new AppointmentEvent(
                AppointmentEventType.CANCELLED,
                saved,
                actor.getUsername(),
                actor.getRole().name(),
                "Randevu iptal edildi. Neden: " + reason
        ));

        return DtoMapper.toAppointment(saved);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse completeAppointment(
            User actor,
            Long appointmentId,
            AppointmentDtos.DoctorActionRequest request
    ) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        enforceDoctorOwnership(actor, appointment);

        String note = request != null ? request.doctorNote() : null;

        // Zorunlu Desen #4 (State)
        AppointmentContext context = stateRegistry.createContext(appointment);
        context.complete(note);

        Appointment saved = appointmentRepository.save(appointment);

        eventPublisher.publish(new AppointmentEvent(
                AppointmentEventType.COMPLETED,
                saved,
                actor.getUsername(),
                actor.getRole().name(),
                "Muayene tamamlandı olarak işaretlendi."
        ));

        return DtoMapper.toAppointment(saved);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse markNoShow(
            User actor,
            Long appointmentId,
            AppointmentDtos.DoctorActionRequest request
    ) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        enforceDoctorOwnership(actor, appointment);

        String note = request != null ? request.doctorNote() : null;

        // Zorunlu Desen #4 (State)
        AppointmentContext context = stateRegistry.createContext(appointment);
        context.markNoShow(note);

        Appointment saved = appointmentRepository.save(appointment);

        eventPublisher.publish(new AppointmentEvent(
                AppointmentEventType.NO_SHOW,
                saved,
                actor.getUsername(),
                actor.getRole().name(),
                "Hasta randevuya gelmedi olarak işaretlendi."
        ));

        return DtoMapper.toAppointment(saved);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse updateDoctorNote(
            User actor,
            Long appointmentId,
            AppointmentDtos.DoctorActionRequest request
    ) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        enforceDoctorOwnership(actor, appointment);
        if (request == null || request.doctorNote() == null) {
            throw new BusinessException("Muayene notu boş olamaz.");
        }
        appointment.setDoctorNote(request.doctorNote().trim());
        return DtoMapper.toAppointment(appointmentRepository.save(appointment));
    }

    public ManagementDtos.StaffAnalyticsResponse getStaffWorkloadAnalytics() {
        List<Doctor> doctors = doctorRepository.findAll();
        List<Appointment> allAppointments = appointmentRepository.findAll();

        List<ManagementDtos.DoctorWorkloadResponse> workloads = new ArrayList<>();
        for (Doctor doctor : doctors) {
            List<DoctorSchedule> schedules = scheduleRepository.findByDoctorIdAndActiveTrueOrderByDayOfWeekAsc(doctor.getId());
            double weeklyHours = 0;
            for (DoctorSchedule s : schedules) {
                long totalMinutes = Duration.between(s.getStartTime(), s.getEndTime()).toMinutes();
                if (s.getBreakStartTime() != null && s.getBreakEndTime() != null) {
                    totalMinutes -= Duration.between(s.getBreakStartTime(), s.getBreakEndTime()).toMinutes();
                }
                weeklyHours += Math.max(0, totalMinutes) / 60.0;
            }

            List<Appointment> docAppts = allAppointments.stream()
                    .filter(a -> a.getDoctor().getId().equals(doctor.getId()))
                    .toList();

            long scheduled = docAppts.stream().filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED).count();
            long completed = docAppts.stream().filter(a -> a.getStatus() == AppointmentStatus.COMPLETED).count();
            long noShow = docAppts.stream().filter(a -> a.getStatus() == AppointmentStatus.NO_SHOW).count();
            long cancelled = docAppts.stream().filter(a -> a.getStatus() == AppointmentStatus.CANCELLED).count();

            workloads.add(new ManagementDtos.DoctorWorkloadResponse(
                    doctor.getId(),
                    doctor.getTitledFullName(),
                    doctor.getDepartment() != null ? doctor.getDepartment().getName() : "",
                    doctor.getPolyclinicRoom(),
                    schedules.size(),
                    Math.round(weeklyHours * 10.0) / 10.0,
                    docAppts.size(),
                    scheduled,
                    completed,
                    noShow,
                    cancelled
            ));
        }

        long activeScheduled = allAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED)
                .count();

        return new ManagementDtos.StaffAnalyticsResponse(
                patientRepository.count(),
                doctorRepository.count(),
                departmentRepository.count(),
                allAppointments.size(),
                activeScheduled,
                metricsObserver.getMetricsSnapshot(),
                workloads
        );
    }

    private void validateSlotBusinessRules(
            Doctor doctor,
            Patient patient,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Long excludeAppointmentId
    ) {
        LocalDateTime targetDateTime = LocalDateTime.of(date, startTime);
        if (!targetDateTime.isAfter(LocalDateTime.now())) {
            throw new BusinessException("Geçmiş bir tarih veya saat için randevu oluşturulamaz.");
        }

        DoctorSchedule schedule = scheduleRepository
                .findByDoctorIdAndDayOfWeekAndActiveTrue(doctor.getId(), date.getDayOfWeek())
                .orElseThrow(() -> new BusinessException(
                        doctor.getTitledFullName() + " " + DtoMapper.toTurkishDay(date.getDayOfWeek())
                                + " günleri çalışmamaktadır."));

        if (startTime.isBefore(schedule.getStartTime()) || endTime.isAfter(schedule.getEndTime())) {
            throw new BusinessException("Seçilen saat doktorun çalışma saatleri ("
                    + schedule.getStartTime() + " - " + schedule.getEndTime() + ") dışındadır.");
        }

        if (schedule.getBreakStartTime() != null && schedule.getBreakEndTime() != null
                && startTime.isBefore(schedule.getBreakEndTime())
                && endTime.isAfter(schedule.getBreakStartTime())) {
            throw new BusinessException("Seçilen saat doktorun mola aralığına ("
                    + schedule.getBreakStartTime() + " - " + schedule.getBreakEndTime() + ") denk gelmektedir.");
        }

        if (appointmentRepository.existsDoctorOverlap(doctor.getId(), date, startTime, endTime, excludeAppointmentId)) {
            throw new BusinessException("Seçilen doktorun " + date + " " + startTime
                    + " saatinde çakışan başka bir aktif randevusu bulunmaktadır.");
        }

        if (appointmentRepository.existsPatientOverlap(patient.getId(), date, startTime, endTime, excludeAppointmentId)) {
            throw new BusinessException("Aynı tarih ve saat aralığında zaten başka bir aktif randevunuz bulunmaktadır.");
        }
    }

    private Patient resolvePatientForBooking(User actor, Long requestedPatientId) {
        if (actor.getRole() == Role.PATIENT) {
            return patientRepository.findById(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hasta kaydı bulunamadı."));
        }
        if (actor.getRole() == Role.STAFF) {
            if (requestedPatientId == null) {
                throw new BusinessException("Personel randevu oluştururken hasta seçmelidir.");
            }
            return patientRepository.findById(requestedPatientId)
                    .orElseThrow(() -> new ResourceNotFoundException("Seçilen hasta bulunamadı."));
        }
        throw new ForbiddenException("Randevu oluşturma yetkiniz bulunmamaktadır.");
    }

    private Appointment findAppointmentOrThrow(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Randevu bulunamadı: " + id));
    }

    private void enforcePatientOrStaffModifyAccess(User actor, Appointment appointment) {
        if (actor.getRole() == Role.STAFF) {
            return;
        }
        if (actor.getRole() == Role.PATIENT && appointment.getPatient().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("Yalnızca kendi randevularınızı güncelleyebilirsiniz.");
    }

    private void enforceCancelAccess(User actor, Appointment appointment) {
        if (actor.getRole() == Role.STAFF) {
            return;
        }
        if (actor.getRole() == Role.PATIENT && appointment.getPatient().getId().equals(actor.getId())) {
            return;
        }
        if (actor.getRole() == Role.DOCTOR && appointment.getDoctor().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenException("Bu randevuyu iptal etme yetkiniz bulunmamaktadır.");
    }

    private void enforceDoctorOwnership(User actor, Appointment appointment) {
        if (actor.getRole() != Role.DOCTOR || !appointment.getDoctor().getId().equals(actor.getId())) {
            throw new ForbiddenException("Bu işlem yalnızca randevunun atanmış doktoru tarafından yapılabilir.");
        }
    }
}
