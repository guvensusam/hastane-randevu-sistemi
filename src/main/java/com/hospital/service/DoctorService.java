package com.hospital.service;

import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.DoctorSchedule;
import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.dto.ManagementDtos;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.pattern.factory.UserCreationParams;
import com.hospital.pattern.factory.UserFactory;
import com.hospital.repository.DepartmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.DoctorScheduleRepository;
import com.hospital.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final UserFactory userFactory;

    public DoctorService(
            DoctorRepository doctorRepository,
            DepartmentRepository departmentRepository,
            DoctorScheduleRepository scheduleRepository,
            UserRepository userRepository,
            UserFactory userFactory
    ) {
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
        this.userFactory = userFactory;
    }

    public List<ManagementDtos.DoctorResponse> searchDoctors(String query, Long departmentId, boolean includeInactive) {
        List<Doctor> doctors = includeInactive
                ? doctorRepository.searchAllDoctors(query, departmentId)
                : doctorRepository.searchActiveDoctors(query, departmentId);

        return doctors.stream()
                .map(d -> DtoMapper.toDoctor(d, scheduleRepository.findByDoctorIdAndActiveTrueOrderByDayOfWeekAsc(d.getId())))
                .toList();
    }

    public ManagementDtos.DoctorResponse getDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doktor bulunamadı: " + doctorId));
        return DtoMapper.toDoctor(doctor, scheduleRepository.findByDoctorIdAndActiveTrueOrderByDayOfWeekAsc(doctorId));
    }

    @Transactional
    public ManagementDtos.DoctorResponse createDoctor(ManagementDtos.CreateDoctorRequest request) {
        if (request == null) {
            throw new BusinessException("Doktor bilgileri boş olamaz.");
        }
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new BusinessException("Bu kullanıcı adı zaten kayıtlıdır.");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Bu e-posta adresi zaten kayıtlıdır.");
        }
        if (request.licenseNumber() != null && !request.licenseNumber().isBlank()
                && doctorRepository.existsByLicenseNumberIgnoreCase(request.licenseNumber().trim())) {
            throw new BusinessException("Bu sicil/lisans numarasına sahip doktor zaten kayıtlıdır.");
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Seçilen branş bulunamadı."));

        UserCreationParams params = new UserCreationParams();
        params.setRole(Role.DOCTOR);
        params.setUsername(request.username());
        params.setRawPassword(request.password());
        params.setFirstName(request.firstName());
        params.setLastName(request.lastName());
        params.setEmail(request.email());
        params.setPhone(request.phone());
        params.setTitle(request.title());
        params.setLicenseNumber(request.licenseNumber());
        params.setDepartment(department);
        params.setPolyclinicRoom(request.polyclinicRoom());
        params.setSlotDurationMinutes(request.slotDurationMinutes());

        // Factory Method deseni ile Doctor nesnesi oluşturulur
        Doctor doctor = (Doctor) userFactory.createUser(params);
        Doctor saved = doctorRepository.save(doctor);
        return DtoMapper.toDoctor(saved, List.of());
    }

    @Transactional
    public ManagementDtos.DoctorResponse updateDoctor(Long doctorId, ManagementDtos.UpdateDoctorRequest request) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doktor bulunamadı: " + doctorId));

        if (request.firstName() != null && !request.firstName().isBlank()) {
            doctor.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null && !request.lastName().isBlank()) {
            doctor.setLastName(request.lastName().trim());
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().equalsIgnoreCase(doctor.getEmail())
                && userRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new BusinessException("Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }
        doctor.updateContactInfo(request.email(), request.phone());

        if (request.title() != null && !request.title().isBlank()) {
            doctor.setTitle(request.title().trim());
        }
        if (request.departmentId() != null) {
            Department dept = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Seçilen branş bulunamadı."));
            doctor.setDepartment(dept);
        }
        if (request.polyclinicRoom() != null) {
            doctor.setPolyclinicRoom(request.polyclinicRoom().trim());
        }
        if (request.slotDurationMinutes() != null && request.slotDurationMinutes() >= 10) {
            doctor.setSlotDurationMinutes(request.slotDurationMinutes());
        }
        if (request.active() != null) {
            doctor.setActive(request.active());
        }

        Doctor saved = doctorRepository.save(doctor);
        return DtoMapper.toDoctor(saved, scheduleRepository.findByDoctorIdAndActiveTrueOrderByDayOfWeekAsc(doctorId));
    }

    @Transactional
    public void deactivateDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doktor bulunamadı: " + doctorId));
        doctor.setActive(false);
        doctorRepository.save(doctor);
    }

    public List<ManagementDtos.ScheduleResponse> getDoctorSchedules(Long doctorId) {
        return scheduleRepository.findByDoctorIdAndActiveTrueOrderByDayOfWeekAsc(doctorId)
                .stream()
                .map(DtoMapper::toSchedule)
                .toList();
    }

    @Transactional
    public ManagementDtos.ScheduleResponse saveOrUpdateSchedule(
            User actor,
            Long doctorId,
            ManagementDtos.ScheduleRequest request
    ) {
        enforceDoctorOrStaffOwnership(actor, doctorId);
        if (request == null || request.dayOfWeek() == null || request.startTime() == null || request.endTime() == null) {
            throw new BusinessException("Gün, başlangıç saati ve bitiş saati zorunludur.");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessException("Bitiş saati başlangıç saatinden sonra olmalıdır.");
        }
        if ((request.breakStartTime() != null) != (request.breakEndTime() != null)) {
            throw new BusinessException("Mola başlangıç ve bitiş saati birlikte girilmelidir.");
        }
        if (request.breakStartTime() != null && request.breakEndTime() != null) {
            if (!request.breakEndTime().isAfter(request.breakStartTime())
                    || request.breakStartTime().isBefore(request.startTime())
                    || request.breakEndTime().isAfter(request.endTime())) {
                throw new BusinessException("Mola saatleri çalışma saatleri aralığında geçerli olmalıdır.");
            }
        }

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doktor bulunamadı: " + doctorId));

        DoctorSchedule schedule = scheduleRepository
                .findByDoctorIdAndDayOfWeek(doctorId, request.dayOfWeek())
                .orElseGet(DoctorSchedule::new);

        schedule.setDoctor(doctor);
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setBreakStartTime(request.breakStartTime());
        schedule.setBreakEndTime(request.breakEndTime());
        schedule.setActive(request.active() == null || request.active());

        return DtoMapper.toSchedule(scheduleRepository.save(schedule));
    }

    @Transactional
    public void deleteSchedule(User actor, Long doctorId, Long scheduleId) {
        enforceDoctorOrStaffOwnership(actor, doctorId);
        DoctorSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Çalışma takvimi kaydı bulunamadı."));
        if (!schedule.getDoctor().getId().equals(doctorId)) {
            throw new ForbiddenException("Bu çalışma takvimi kaydı seçilen doktora ait değil.");
        }
        scheduleRepository.delete(schedule);
    }

    private void enforceDoctorOrStaffOwnership(User actor, Long doctorId) {
        if (actor.getRole() == Role.STAFF) {
            return;
        }
        if (actor.getRole() == Role.DOCTOR && actor.getId().equals(doctorId)) {
            return;
        }
        throw new ForbiddenException("Yalnızca kendi çalışma takviminizi veya personel yetkisiyle tüm takvimleri yönetebilirsiniz.");
    }
}
