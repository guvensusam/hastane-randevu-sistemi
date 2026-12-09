package com.hospital.pattern.factory;

import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.Staff;
import com.hospital.domain.entity.User;
import com.hospital.domain.enums.Role;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * TASARIM DESENİ #2 (ZORUNLU): FACTORY METHOD
 * Kullanıcı rolüne göre uygun somut User alt sınıfını (Patient, Doctor, Staff)
 * oluşturur, şifreyi hashler ve role özgü kurumsal kodları üretir.
 * İstemci servisler somut alt sınıf oluşturma ayrıntılarından tamamen yalıtılır.
 */
@Component
public class UserFactory {

    private final Map<Role, Function<UserCreationParams, User>> creators = new EnumMap<>(Role.class);

    public UserFactory() {
        creators.put(Role.PATIENT, this::createPatient);
        creators.put(Role.DOCTOR, this::createDoctor);
        creators.put(Role.STAFF, this::createStaff);
    }

    public User createUser(UserCreationParams params) {
        if (params == null || params.getRole() == null) {
            throw new IllegalArgumentException("Kullanıcı oluşturmak için rol belirtilmelidir.");
        }
        Function<UserCreationParams, User> creator = creators.get(params.getRole());
        if (creator == null) {
            throw new IllegalArgumentException("Desteklenmeyen kullanıcı rolü: " + params.getRole());
        }
        User user = creator.apply(params);
        populateCommonFields(user, params);
        return user;
    }

    private void populateCommonFields(User user, UserCreationParams params) {
        if (params.getUsername() == null || params.getUsername().isBlank()) {
            throw new IllegalArgumentException("Kullanıcı adı zorunludur.");
        }
        if (params.getFirstName() == null || params.getFirstName().isBlank()
                || params.getLastName() == null || params.getLastName().isBlank()) {
            throw new IllegalArgumentException("Ad ve soyad zorunludur.");
        }
        if (params.getEmail() == null || params.getEmail().isBlank()) {
            throw new IllegalArgumentException("E-posta adresi zorunludur.");
        }
        user.setUsername(params.getUsername().trim());
        user.setPasswordHash(PasswordHasher.hash(params.getRawPassword()));
        user.setFirstName(params.getFirstName().trim());
        user.setLastName(params.getLastName().trim());
        user.setEmail(params.getEmail().trim().toLowerCase());
        user.setPhone(params.getPhone() != null ? params.getPhone().trim() : "");
        user.setRole(params.getRole());
    }

    private Patient createPatient(UserCreationParams params) {
        if (params.getTcNo() == null || !params.getTcNo().matches("\\d{11}")) {
            throw new IllegalArgumentException("T.C. Kimlik Numarası 11 haneli rakamlardan oluşmalıdır.");
        }
        Patient patient = new Patient();
        String code = (params.getPatientNumber() != null && !params.getPatientNumber().isBlank())
                ? params.getPatientNumber().trim()
                : "HST-" + Year.now().getValue() + "-" + shortRandomCode();
        patient.setPatientNumber(code);
        patient.setTcNo(params.getTcNo().trim());
        patient.setBirthDate(params.getBirthDate());
        patient.setBloodType(params.getBloodType() != null ? params.getBloodType().trim() : "Bilinmiyor");
        patient.setAddress(params.getAddress() != null ? params.getAddress().trim() : "");
        return patient;
    }

    private Doctor createDoctor(UserCreationParams params) {
        if (params.getDepartment() == null) {
            throw new IllegalArgumentException("Doktor için branş (bölüm) seçilmelidir.");
        }
        Doctor doctor = new Doctor();
        doctor.setTitle((params.getTitle() != null && !params.getTitle().isBlank())
                ? params.getTitle().trim() : "Uzm. Dr.");
        String license = (params.getLicenseNumber() != null && !params.getLicenseNumber().isBlank())
                ? params.getLicenseNumber().trim()
                : "DR-" + shortRandomCode();
        doctor.setLicenseNumber(license);
        doctor.setDepartment(params.getDepartment());
        doctor.setPolyclinicRoom(params.getPolyclinicRoom() != null ? params.getPolyclinicRoom().trim() : "Poliklinik 101");
        int defaultDuration = HospitalSystemConfig.getInstance().getDefaultSlotDurationMinutes();
        doctor.setSlotDurationMinutes(params.getSlotDurationMinutes() != null && params.getSlotDurationMinutes() >= 10
                ? params.getSlotDurationMinutes() : defaultDuration);
        return doctor;
    }

    private Staff createStaff(UserCreationParams params) {
        Staff staff = new Staff();
        String empCode = (params.getEmployeeNumber() != null && !params.getEmployeeNumber().isBlank())
                ? params.getEmployeeNumber().trim()
                : "PRS-" + shortRandomCode();
        staff.setEmployeeNumber(empCode);
        staff.setStaffDepartment((params.getStaffDepartment() != null && !params.getStaffDepartment().isBlank())
                ? params.getStaffDepartment().trim() : "Hasta Kayıt ve Randevu Birimi");
        return staff;
    }

    private String shortRandomCode() {
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
