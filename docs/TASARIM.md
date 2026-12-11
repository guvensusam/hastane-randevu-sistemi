# Tasarım Dokümanı — PRJ-3 Hastane Randevu Yönetim Sistemi

Bu doküman, yönergenin 5.3, 5.4 ve 7. maddelerinde istenen UML diyagramlarını ve tasarım deseni açıklamalarını içerir.
Diyagramlar Mermaid formatındadır; GitHub bunları otomatik çizer.

---

## 1. Use-Case Diyagramı

> UML standardındaki aktör/sistem sınırı/`<<include>>`-`<<extend>>` gösterimli sürüm: [`docs/uml/use-case.puml`](uml/use-case.puml) (PlantUML). Aşağıdaki Mermaid sürümü GitHub'da hızlı önizleme içindir.

```mermaid
flowchart LR
    H((Hasta))
    D((Doktor))
    P((Personel))

    subgraph Sistem["Hastane Randevu Yönetim Sistemi"]
        UC1[Giriş yap / Kayıt ol]
        UC2[Profili görüntüle ve güncelle]
        UC3[Doktor ara - ad, soyad, branş]
        UC4[Uygun saatleri görüntüle]
        UC5[Randevu oluştur]
        UC6[Randevu güncelle / iptal et]
        UC7[Randevularını ve geçmişini listele]
        UC8[Günlük / haftalık takvimi görüntüle]
        UC9["Randevu durumunu güncelle (Tamamlandı / Gelmedi / İptal)"]
        UC10[Muayene notu gir]
        UC11[Çalışma günlerini ve saatlerini belirle]
        UC12[Hasta CRUD]
        UC13[Doktor CRUD]
        UC14[Branş CRUD]
        UC15[Randevuları tarih / doktor / hasta ile filtrele]
        UC16[Doktor iş yükünü görüntüle]
        UC17[Sistem ayarlarını yönet]
        UC18[Bildirimleri görüntüle]
        UC19[Özet ekranı - yaklaşan / geçmiş randevular]
        UC20[Randevu detayını görüntüle]
        UC21[Doktor / hasta pasifleştir - randevuları iptal ederek]
    end

    H --- UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC18 & UC19 & UC20
    D --- UC1 & UC2 & UC8 & UC9 & UC10 & UC11 & UC18 & UC20
    P --- UC1 & UC5 & UC6 & UC11 & UC12 & UC13 & UC14 & UC15 & UC16 & UC17 & UC20 & UC21
```

## 2. ER Diyagramı (MS SQL Server tabloları)

```mermaid
erDiagram
    users ||--o| patients : "JOINED kalıtım"
    users ||--o| doctors : "JOINED kalıtım"
    users ||--o| staff_members : "JOINED kalıtım"
    departments ||--o{ doctors : "has"
    doctors ||--o{ doctor_schedules : "works"
    doctors ||--o{ appointments : "examines"
    patients ||--o{ appointments : "books"
    users ||--o{ notification_logs : "receives"

    users {
        BIGINT id PK
        NVARCHAR username UK
        NVARCHAR password_hash
        NVARCHAR first_name
        NVARCHAR last_name
        NVARCHAR email UK
        NVARCHAR phone
        NVARCHAR role
        BIT is_active
        DATETIME2 created_at
        DATETIME2 updated_at
    }
    patients {
        BIGINT id PK,FK
        NVARCHAR patient_number UK
        NVARCHAR tc_no UK
        DATE birth_date
        NVARCHAR blood_type
        NVARCHAR address
    }
    doctors {
        BIGINT id PK,FK
        NVARCHAR title
        NVARCHAR license_number UK
        BIGINT department_id FK
        NVARCHAR polyclinic_room
        INT slot_duration_minutes
    }
    staff_members {
        BIGINT id PK,FK
        NVARCHAR employee_number UK
        NVARCHAR staff_department
    }
    departments {
        BIGINT id PK
        NVARCHAR name UK
        NVARCHAR description
        INT default_slot_minutes
        BIT is_active
    }
    doctor_schedules {
        BIGINT id PK
        BIGINT doctor_id FK
        NVARCHAR day_of_week
        TIME start_time
        TIME end_time
        TIME break_start_time
        TIME break_end_time
    }
    appointments {
        BIGINT id PK
        NVARCHAR appointment_code UK
        BIGINT patient_id FK
        BIGINT doctor_id FK
        DATE appointment_date
        TIME start_time
        TIME end_time
        NVARCHAR status
        NVARCHAR complaint_note
        NVARCHAR doctor_note
        NVARCHAR cancellation_reason
    }
    notification_logs {
        BIGINT id PK
        BIGINT user_id FK
        NVARCHAR channel
        NVARCHAR title
        NVARCHAR message
        BIT is_read
    }
    audit_logs {
        BIGINT id PK
        NVARCHAR event_type
        NVARCHAR actor_username
        NVARCHAR actor_role
        BIGINT appointment_id
        NVARCHAR details
    }
    system_config {
        BIGINT id PK
        NVARCHAR config_key UK
        NVARCHAR hospital_name
        INT default_slot_duration_minutes
        INT min_cancel_notice_hours
        INT max_active_appointments_per_patient
        NVARCHAR active_slot_strategy_key
    }
```

> `doctor_schedules` tablosunda `(doctor_id, day_of_week)` için UNIQUE kısıtı vardır. `system_config` tablosu `HospitalSystemConfig` Singleton ayarlarını MS SQL Server'da kalıcı tutar (`SystemConfigService` açılışta yükler, güncellemede kaydeder). Tüm tablolarda ayrıca `BaseEntity`'den gelen `created_at`, `updated_at`, `is_active` kolonları bulunur.

## 3. Class Diyagramı (Abstract Class'lar)

Projede **4 abstract class** vardır (yönerge en az 2 istiyor):

| Abstract Class | Ortak davranış | Somut alt sınıflar |
|---|---|---|
| `BaseEntity` | id, zaman damgaları, aktiflik, `getEntitySummary()` | `User`, `Department`, `DoctorSchedule`, `Appointment`, `NotificationLog`, `AuditLog`, `SystemConfigRecord` |
| `User` | kimlik, iletişim, rol, `getRoleDisplayName()`, `getAllowedPermissions()` | `Patient`, `Doctor`, `Staff` |
| `AbstractNotificationChannel` | Template Method: doğrula → biçimlendir → `dispatch()` | `DatabaseNotificationChannel`, `EmailSimulationChannel` |
| `BaseSlotStrategy` | Ortak slot üretim algoritması | `StandardSlotStrategy`, `DepartmentCustomSlotStrategy`, `UrgentShortSlotStrategy` |

```mermaid
classDiagram
    class BaseEntity {
        <<abstract>>
        -Long id
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        -boolean active
        +getEntitySummary()* String
    }
    class User {
        <<abstract>>
        -String username
        -String passwordHash
        -String firstName
        -String lastName
        -String email
        -Role role
        +getFullName() String
        +updateContactInfo(email, phone)
        +getRoleDisplayName()* String
        +getAllowedPermissions()* List~String~
    }
    class Patient {
        -String patientNumber
        -String tcNo
        -LocalDate birthDate
        -String bloodType
    }
    class Doctor {
        -String title
        -String licenseNumber
        -String polyclinicRoom
        -int slotDurationMinutes
        +getTitledFullName() String
    }
    class Staff {
        -String employeeNumber
        -String staffDepartment
    }
    class Department {
        -String name
        -int defaultSlotMinutes
    }
    class DoctorSchedule {
        -DayOfWeek dayOfWeek
        -LocalTime startTime
        -LocalTime endTime
    }
    class Appointment {
        -String appointmentCode
        -LocalDate appointmentDate
        -LocalTime startTime
        -AppointmentStatus status
    }
    class AbstractNotificationChannel {
        <<abstract>>
        +send(User, String, String)
        #isValidRecipient(User) boolean
        #formatMessage(...) String
        +getChannelName()* String
        #dispatch(...)*
    }
    class DatabaseNotificationChannel
    class EmailSimulationChannel
    class SlotGenerationStrategy {
        <<interface>>
        +resolveSlotDurationMinutes(Doctor) int
        +generateAvailableSlots(...) List~TimeSlot~
    }
    class BaseSlotStrategy {
        <<abstract>>
        +generateAvailableSlots(...) List~TimeSlot~
    }
    class StandardSlotStrategy
    class DepartmentCustomSlotStrategy
    class UrgentShortSlotStrategy

    BaseEntity <|-- User
    BaseEntity <|-- Department
    BaseEntity <|-- DoctorSchedule
    BaseEntity <|-- Appointment
    User <|-- Patient
    User <|-- Doctor
    User <|-- Staff
    Doctor "*" --> "1" Department
    DoctorSchedule "*" --> "1" Doctor
    Appointment "*" --> "1" Patient
    Appointment "*" --> "1" Doctor
    AbstractNotificationChannel <|-- DatabaseNotificationChannel
    AbstractNotificationChannel <|-- EmailSimulationChannel
    class HospitalOperationsFacade {
        +deactivateDoctor(User, Long) DeactivationResult
        +deactivatePatient(User, Long) DeactivationResult
        +getPatientOverview(User) PatientOverviewResponse
    }
    class AppointmentEventPublisher {
        +subscribe(AppointmentObserver)
        +unsubscribe(AppointmentObserver)
        +publish(AppointmentEvent)
    }
    class AppointmentObserver {
        <<interface>>
        +onAppointmentEvent(AppointmentEvent)
    }
    class NotificationObserver
    AppointmentEventPublisher o--> "*" AppointmentObserver
    AppointmentObserver <|.. NotificationObserver
    NotificationObserver --> "*" AbstractNotificationChannel
    SlotGenerationStrategy <|.. BaseSlotStrategy
    BaseSlotStrategy <|-- StandardSlotStrategy
    BaseSlotStrategy <|-- DepartmentCustomSlotStrategy
    BaseSlotStrategy <|-- UrgentShortSlotStrategy
```

## 4. Sequence Diyagramı — Hastanın randevu oluşturması

```mermaid
sequenceDiagram
    actor Hasta
    participant UI as Web Arayüzü
    participant AC as AppointmentController
    participant SM as SessionManager
    participant AS as AppointmentService
    participant SC as SlotStrategyContext
    participant CFG as HospitalSystemConfig
    participant AB as AppointmentBuilder
    participant AR as AppointmentRepository
    participant EP as AppointmentEventPublisher
    participant OBS as Observers

    Hasta->>UI: Branş, doktor, tarih ve saat seçer
    UI->>AC: POST /api/appointments (X-Auth-Token)
    AC->>SM: requireRoles(token, PATIENT, STAFF)
    SM-->>AC: Patient
    AC->>AS: createAppointment(patient, request)
    AS->>CFG: getInstance().getMaxActiveAppointmentsPerPatient()
    AS->>SC: resolve(strategyKey)
    SC-->>AS: SlotGenerationStrategy
    AS->>AS: validateSlotBusinessRules() - çalışma saati, mola, çakışma
    AS->>AB: builder().patient().doctor().timeRange().build()
    AB-->>AS: Appointment (SCHEDULED)
    AS->>AR: save(appointment)
    AR-->>AS: kaydedilen randevu
    AS->>EP: publish(AppointmentEvent CREATED)
    EP->>OBS: NotificationObserver, AuditLogObserver, ScheduleMetricsObserver
    AS-->>AC: AppointmentResponse
    AC-->>UI: 200 OK (JSON)
    UI-->>Hasta: "Randevu oluşturuldu" mesajı
```

---

## 5. Tasarım Desenleri (4 zorunlu + 2 ek + 1 bonus)

| # | Desen | Tür | Sınıflar | Çözdüğü problem |
|---|---|---|---|---|
| 1 | **Singleton** | Zorunlu | `pattern/singleton/HospitalSystemConfig` | Randevu süresi, min. iptal süresi, maks. aktif randevu, aktif strateji gibi kurallar tüm sistemde **tek bir örnekten** okunur. Double-checked locking + `volatile` ile thread-safe'tir. Desen olmasa her servis kendi ayar kopyasını tutar, değerler tutarsızlaşırdı. |
| 2 | **Factory Method** | Zorunlu | `pattern/factory/UserFactory`, `UserCreationParams`, `PasswordHasher` | Role göre doğru `User` alt sınıfı (`Patient`/`Doctor`/`Staff`) üretilir; şifre hashleme ve hasta/sicil numarası üretimi tek yerde toplanır. `if/switch` yerine `EnumMap<Role, Function>` kullanılır. Yeni rol eklemek için yalnızca factory'ye bir kayıt eklenir. |
| 3 | **Observer** | Zorunlu | `pattern/observer/AppointmentEventPublisher` (Subject), `AppointmentObserver` (arayüz), `NotificationObserver`, `AuditLogObserver`, `ScheduleMetricsObserver` | Randevu oluşturma/güncelleme/iptal/tamamlama/gelmedi olaylarında hasta ve doktora bildirim gider, denetim kaydı yazılır, metrikler güncellenir. `AppointmentService` bu bileşenleri tanımaz; yeni bir dinleyici eklemek servisi değiştirmeyi gerektirmez. |
| 4 | **State** | Zorunlu | `pattern/state/AppointmentState` (arayüz), `ScheduledState`, `CompletedState`, `NoShowState`, `CancelledState`, `AppointmentContext`, `AppointmentStateRegistry` | Randevunun hangi işlemlere izin verdiği mevcut durumuna bağlıdır (ör. tamamlanmış randevu iptal edilemez). Her durum kendi geçiş kurallarını kendisi uygular; servis katmanında durum kontrolü için `if/switch` yoktur. |
| 5 | **Strategy** | Ek desen 1 | `pattern/strategy/SlotGenerationStrategy`, `BaseSlotStrategy`, `StandardSlotStrategy`, `DepartmentCustomSlotStrategy`, `UrgentShortSlotStrategy`, `SlotStrategyContext` | Yönergedeki "randevu süreleri sabit ya da doktor/branş bazında yapılandırılabilir" maddesini karşılar. Slot süresinin nasıl hesaplanacağı çalışma anında personel ayarından seçilir. |
| 6 | **Facade** | Ek desen 2 | `pattern/facade/HospitalOperationsFacade` (istemciler: `StaffController`, `PatientPortalController`) | Birden fazla servisi kapsayan süreçleri tek metotta toplar. Doktor/hasta pasifleştirilirken önce ileri tarihli aktif randevular iptal edilir (State geçişi + Observer bildirimi), sonra kayıt pasife alınır; tümü tek transaction'dır. Hasta "Özet" ekranı için `AppointmentService` ve `NotificationService` verisini tek yanıtta birleştirir. Desen olmasa controller bu sırayı kendisi bilmek zorunda kalır, unutulursa pasif doktora ait sahipsiz "Planlandı" randevular kalırdı. |
| 7 | **Builder** | Bonus | `pattern/builder/AppointmentBuilder` | Çok alanlı `Appointment` nesnesi adım adım, okunabilir şekilde kurulur; `build()` sırasında zorunlu alanlar ve saat aralığı doğrulanır, randevu kodu üretilir. |

> Ek olarak `AbstractNotificationChannel.send()` bir **Template Method** örneğidir (zorunlu sayıma dahil edilmemiştir).

### Desenlerin birlikte çalışması
`AppointmentService.createAppointment()` akışında: **Singleton** kuralları okunur → **Strategy** slot süresini belirler → **Builder** randevuyu kurar → **Observer** olayı yayınlar. İptal/tamamlama işlemlerinde **State** geçişi yapılır ve ardından yine **Observer** tetiklenir. Kullanıcı kaydında **Factory** kullanılır. Personel bir doktoru pasifleştirdiğinde **Facade** süreci yönetir: her randevu için **State** (Planlandı → İptal) ve **Observer** (hastaya bildirim + denetim kaydı) çalışır, en son doktor pasife alınır.

### Sequence Diyagramı 2 — Personelin doktoru pasifleştirmesi (Facade)

```mermaid
sequenceDiagram
    actor Personel
    participant UI as Web Arayüzü
    participant SC as StaffController
    participant SM as SessionManager
    participant F as HospitalOperationsFacade
    participant DS as DoctorService
    participant AS as AppointmentService
    participant CTX as AppointmentContext (State)
    participant EP as AppointmentEventPublisher

    Personel->>UI: Doktorlar > Pasifleştir
    UI->>SC: DELETE /api/staff/doctors/{id}
    SC->>SM: requireRoles(token, STAFF)
    SM-->>SC: Staff
    SC->>F: deactivateDoctor(staff, doctorId)
    F->>DS: getDoctor(doctorId)
    F->>AS: filterAllAppointmentsForStaff(doctorId, SCHEDULED, bugün)
    AS-->>F: ileri tarihli randevular
    loop her gelecek randevu için
        F->>AS: cancelAppointment(staff, id, neden)
        AS->>CTX: cancel(neden)  [ScheduledState -> CancelledState]
        AS->>EP: publish(CANCELLED)
        EP-->>EP: NotificationObserver (hastaya bildirim), AuditLogObserver, ScheduleMetricsObserver
    end
    F->>DS: deactivateDoctor(doctorId)
    F-->>SC: DeactivationResult (iptal sayısı, kodlar)
    SC-->>UI: 200 OK (JSON)
    UI-->>Personel: "Doktor pasif duruma alındı. İptal edilen randevu sayısı: N"
```

---

## 6. Rol Bazlı Yetkiler (RBAC)

| İşlem | Hasta | Doktor | Personel |
|---|:-:|:-:|:-:|
| Kendi profilini görme / güncelleme | ✅ | ✅ | ✅ |
| Doktor arama, uygun saatleri görme | ✅ | ✅ | ✅ |
| Randevu oluşturma | ✅ (kendine) | ❌ | ✅ (hasta adına) |
| Randevu güncelleme | ✅ (kendi) | ❌ | ✅ |
| Randevu iptal | ✅ (kendi, min. süre kuralıyla) | ✅ (kendine atanmış) | ✅ |
| Tamamlandı / Gelmedi / muayene notu | ❌ | ✅ (kendine atanmış) | ❌ |
| Kendi çalışma takvimi | ❌ | ✅ | ✅ (tüm doktorlar) |
| Hasta / Doktor / Branş CRUD | ❌ | ❌ | ✅ |
| Tüm randevular, iş yükü, denetim kayıtları, sistem ayarları | ❌ | ❌ | ✅ |

Yetki kontrolü sunucu tarafında `SessionManager.requireRoles(...)` ve servislerdeki sahiplik kontrolleriyle (`enforceDoctorOwnership` vb.) yapılır; arayüzde menüleri gizlemek tek başına yeterli sayılmaz.

## 7. Uygulanan İş Kuralları
- Aynı doktor için çakışan aktif randevu oluşturulamaz (`existsDoctorOverlap`).
- Hastanın aynı saatte iki randevusu olamaz (`existsPatientOverlap`).
- Çalışma saatleri ve öğle arası dışında randevu oluşturulamaz.
- Geçmiş tarih ve saate randevu verilemez.
- Hasta en fazla N aktif randevuya sahip olabilir (Singleton ayarı).
- Hasta, randevuya X saatten az kalmışsa iptal edemez (Singleton ayarı).
- Randevu süresi strateji ile doktor/branş/sabit 15 dk olarak belirlenir.
- İptal edilen randevunun saati otomatik olarak yeniden müsait hale gelir (slot sorgusu yalnızca `SCHEDULED` randevuları dikkate alır).
- T.C. no 11 hane, kullanıcı adı/e-posta/T.C./sicil no benzersizdir.
- Silme işlemleri ilişkili kayıtları korumak için **soft-delete** (pasifleştirme) olarak yapılır.
