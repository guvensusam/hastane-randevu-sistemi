package com.hospital.service;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.DoctorSchedule;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.entity.Staff;
import com.hospital.domain.enums.AppointmentStatus;
import com.hospital.domain.enums.Role;
import com.hospital.pattern.builder.AppointmentBuilder;
import com.hospital.pattern.factory.UserCreationParams;
import com.hospital.pattern.factory.UserFactory;
import com.hospital.pattern.observer.AppointmentEvent;
import com.hospital.pattern.observer.AppointmentEventPublisher;
import com.hospital.pattern.observer.AppointmentEventType;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.DepartmentRepository;
import com.hospital.repository.DoctorRepository;
import com.hospital.repository.DoctorScheduleRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.StaffRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Uygulama ilk kez boş bir MS SQL Server veritabanında çalıştırıldığında
 * örnek branşlar, doktorlar, çalışma takvimleri, hastalar, personel ve
 * demo randevular otomatik olarak oluşturulur.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final StaffRepository staffRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserFactory userFactory;
    private final AppointmentEventPublisher eventPublisher;

    public DataSeeder(
            DepartmentRepository departmentRepository,
            StaffRepository staffRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            DoctorScheduleRepository scheduleRepository,
            AppointmentRepository appointmentRepository,
            UserFactory userFactory,
            AppointmentEventPublisher eventPublisher
    ) {
        this.departmentRepository = departmentRepository;
        this.staffRepository = staffRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.scheduleRepository = scheduleRepository;
        this.appointmentRepository = appointmentRepository;
        this.userFactory = userFactory;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            return;
        }

        // 1. Branşlar (Poliklinikler)
        Department kardiyoloji = saveDept("Kardiyoloji", "Kalp ve damar hastalıkları polikliniği", 30);
        Department dahiliye = saveDept("Dahiliye (İç Hastalıkları)", "Genel dahiliye muayene ve takip", 20);
        Department goz = saveDept("Göz Hastalıkları", "Göz muayenesi ve retina polikliniği", 20);
        Department ortopedi = saveDept("Ortopedi ve Travmatoloji", "Kas-iskelet sistemi polikliniği", 30);
        Department noroloji = saveDept("Nöroloji", "Sinir sistemi hastalıkları polikliniği", 45);

        // 2. Personel Hesabı (Factory Method ile)
        UserCreationParams staffParams = new UserCreationParams();
        staffParams.setRole(Role.STAFF);
        staffParams.setUsername("personel");
        staffParams.setRawPassword("123456");
        staffParams.setFirstName("Ayşe");
        staffParams.setLastName("Demir");
        staffParams.setEmail("personel@hastane.edu.tr");
        staffParams.setPhone("0532 100 00 01");
        staffParams.setEmployeeNumber("PRS-1001");
        staffParams.setStaffDepartment("Hasta Kayıt ve Randevu Yönetimi");
        staffRepository.save((Staff) userFactory.createUser(staffParams));

        // 3. Doktorlar (Factory Method ile)
        Doctor drAhmet = createDoctor("dr.ahmet", "123456", "Prof. Dr.", "Ahmet", "Yılmaz",
                "ahmet.yilmaz@hastane.edu.tr", "0532 200 00 01", "DR-1001", kardiyoloji, "Poliklinik A-101", 30);
        Doctor drElif = createDoctor("dr.elif", "123456", "Uzm. Dr.", "Elif", "Kaya",
                "elif.kaya@hastane.edu.tr", "0532 200 00 02", "DR-1002", dahiliye, "Poliklinik B-203", 20);
        Doctor drMehmet = createDoctor("dr.mehmet", "123456", "Doç. Dr.", "Mehmet", "Arslan",
                "mehmet.arslan@hastane.edu.tr", "0532 200 00 03", "DR-1003", goz, "Poliklinik C-105", 20);
        Doctor drZeynep = createDoctor("dr.zeynep", "123456", "Uzm. Dr.", "Zeynep", "Çelik",
                "zeynep.celik@hastane.edu.tr", "0532 200 00 04", "DR-1004", ortopedi, "Poliklinik A-204", 30);
        Doctor drCan = createDoctor("dr.can", "123456", "Prof. Dr.", "Can", "Öztürk",
                "can.ozturk@hastane.edu.tr", "0532 200 00 05", "DR-1005", noroloji, "Poliklinik D-301", 45);

        // 4. Hafta içi çalışma takvimleri (Pazartesi - Cuma, 09:00-17:00, 12:00-13:00 öğle arası)
        List<DayOfWeek> weekdays = List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        for (Doctor doctor : List.of(drAhmet, drElif, drMehmet, drZeynep, drCan)) {
            for (DayOfWeek day : weekdays) {
                DoctorSchedule s = new DoctorSchedule();
                s.setDoctor(doctor);
                s.setDayOfWeek(day);
                s.setStartTime(LocalTime.of(9, 0));
                s.setEndTime(LocalTime.of(17, 0));
                s.setBreakStartTime(LocalTime.of(12, 0));
                s.setBreakEndTime(LocalTime.of(13, 0));
                scheduleRepository.save(s);
            }
        }
        // Dr. Ahmet cumartesi yarım gün de çalışsın
        DoctorSchedule satSchedule = new DoctorSchedule();
        satSchedule.setDoctor(drAhmet);
        satSchedule.setDayOfWeek(DayOfWeek.SATURDAY);
        satSchedule.setStartTime(LocalTime.of(9, 0));
        satSchedule.setEndTime(LocalTime.of(13, 0));
        scheduleRepository.save(satSchedule);

        // 5. Örnek Hastalar (Factory Method ile)
        Patient hasta1 = createPatient("hasta", "123456", "Güven", "Aydın",
                "hasta@mail.com", "0533 300 00 01", "HST-2026-1001", "10000000146",
                LocalDate.of(2002, 5, 14), "A+", "Kırklareli Merkez, Karakaş Mah.");
        Patient hasta2 = createPatient("zeynep.hasta", "123456", "Zeynep", "Şahin",
                "zeynep.sahin@mail.com", "0533 300 00 02", "HST-2026-1002", "20000000282",
                LocalDate.of(1998, 9, 22), "0+", "Kırklareli Lüleburgaz");

        // 6. Örnek Randevular (Builder + Observer ile)
        LocalDate nextWorkday = nextWeekday(LocalDate.now().plusDays(1));
        LocalDate pastWorkday = previousWeekday(LocalDate.now().minusDays(3));

        Appointment upcoming1 = AppointmentBuilder.builder()
                .appointmentCode("RND-2026-1001")
                .patient(hasta1)
                .doctor(drAhmet)
                .appointmentDate(nextWorkday)
                .timeRange(LocalTime.of(10, 0), LocalTime.of(10, 30))
                .status(AppointmentStatus.SCHEDULED)
                .complaintNote("Rutin kardiyoloji kontrolü ve EKG değerlendirmesi.")
                .build();
        appointmentRepository.save(upcoming1);
        eventPublisher.publish(new AppointmentEvent(
                AppointmentEventType.CREATED, upcoming1, "system", "STAFF",
                "Başlangıç demo randevusu oluşturuldu."));

        Appointment upcoming2 = AppointmentBuilder.builder()
                .appointmentCode("RND-2026-1002")
                .patient(hasta2)
                .doctor(drElif)
                .appointmentDate(nextWorkday)
                .timeRange(LocalTime.of(11, 0), LocalTime.of(11, 20))
                .status(AppointmentStatus.SCHEDULED)
                .complaintNote("Genel kan tahlili sonuçlarının incelenmesi.")
                .build();
        appointmentRepository.save(upcoming2);

        Appointment completedPast = AppointmentBuilder.builder()
                .appointmentCode("RND-2026-0990")
                .patient(hasta1)
                .doctor(drMehmet)
                .appointmentDate(pastWorkday)
                .timeRange(LocalTime.of(14, 0), LocalTime.of(14, 20))
                .status(AppointmentStatus.COMPLETED)
                .complaintNote("Göz yorgunluğu ve numara kontrolü.")
                .doctorNote("Göz numaraları stabil. 6 ay sonra rutin kontrol önerildi.")
                .build();
        appointmentRepository.save(completedPast);
    }

    private Department saveDept(String name, String description, int defaultMinutes) {
        Department d = new Department();
        d.setName(name);
        d.setDescription(description);
        d.setDefaultSlotMinutes(defaultMinutes);
        return departmentRepository.save(d);
    }

    private Doctor createDoctor(
            String username, String password, String title, String firstName, String lastName,
            String email, String phone, String license, Department dept, String room, int slotMinutes
    ) {
        UserCreationParams p = new UserCreationParams();
        p.setRole(Role.DOCTOR);
        p.setUsername(username);
        p.setRawPassword(password);
        p.setTitle(title);
        p.setFirstName(firstName);
        p.setLastName(lastName);
        p.setEmail(email);
        p.setPhone(phone);
        p.setLicenseNumber(license);
        p.setDepartment(dept);
        p.setPolyclinicRoom(room);
        p.setSlotDurationMinutes(slotMinutes);
        return doctorRepository.save((Doctor) userFactory.createUser(p));
    }

    private Patient createPatient(
            String username, String password, String firstName, String lastName,
            String email, String phone, String patientNo, String tcNo,
            LocalDate birthDate, String bloodType, String address
    ) {
        UserCreationParams p = new UserCreationParams();
        p.setRole(Role.PATIENT);
        p.setUsername(username);
        p.setRawPassword(password);
        p.setFirstName(firstName);
        p.setLastName(lastName);
        p.setEmail(email);
        p.setPhone(phone);
        p.setPatientNumber(patientNo);
        p.setTcNo(tcNo);
        p.setBirthDate(birthDate);
        p.setBloodType(bloodType);
        p.setAddress(address);
        return patientRepository.save((Patient) userFactory.createUser(p));
    }

    private LocalDate nextWeekday(LocalDate date) {
        LocalDate d = date;
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }

    private LocalDate previousWeekday(LocalDate date) {
        LocalDate d = date;
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.minusDays(1);
        }
        return d;
    }
}
