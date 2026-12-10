# PRJ-3: Hastane Randevu Yönetim Sistemi

Kırklareli Üniversitesi Mühendislik Fakültesi Yazılım Mühendisliği Bölümü **Yazılım Mimarisi ve Tasarımı** dersi dönem projesi kapsamında **Java**, **Spring Boot** ve **Microsoft SQL Server** kullanılarak geliştirilmiş web tabanlı Hastane Randevu Yönetim Sistemidir.

---

## 1. Proje Amacı ve Kapsamı
Hastaların branş, doktor, tarih ve yalnızca uygun saatleri seçerek randevu oluşturabildiği; doktorların günlük/haftalık takvimlerini, çalışma saatlerini ve muayene durumlarını yönetebildiği; hastane personelinin ise hasta, doktor, branş, takvim, randevu yoğunluğu ve sistem kurallarını yönetebildiği rol bazlı (RBAC) bir uygulamadır.

### Temel Özellikler
- **Hasta Paneli:** Özet ekranı (yaklaşan/geçmiş randevular + son bildirimler, `Facade`), kayıt/giriş, profil güncelleme, ad/soyad/branşa göre doktor arama, yalnızca doktorun uygun saatlerini görerek randevu alma, mevcut randevuyu iptal etme veya başka uygun saate güncelleme, geçmiş randevuları ve muayene notlarını görüntüleme, bildirimleri takip etme.
- **Doktor Paneli:** Günlük ve haftalık randevu takvimi, yalnızca kendi hastalarının randevularını ve temel hasta bilgilerini görme, randevu durumunu (`Planlandı` -> `Tamamlandı` / `Gelmedi` / `İptal Edildi`) güncelleme, muayene notu ekleme, kendi çalışma günlerini ve saat aralıklarını yönetme.
- **Personel Paneli:** Hasta, doktor ve branş CRUD işlemleri, doktor çalışma takvimi tanımlama, hasta adına randevu oluşturma, tarih/doktor/durum filtreli tüm randevu listesi, doktor iş yükü ve randevu yoğunluğu analizi, sistem ayarları (`Singleton` + `Strategy`), denetim kayıtları (`AuditLogObserver`).

---

## 2. Kullanılan Teknolojiler ve Mimari (C# / .NET Karşılıklarıyla)

| Katman | Bu Projede Kullanılan Java Teknolojisi | C# / .NET Karşılığı |
|---|---|---|
| Dil & Çalışma Zamanı | Java 21+ | C# / .NET 8+ |
| Web & REST API | Spring Boot 4.0.6 (`spring-boot-starter-webmvc`, gömülü Tomcat) | ASP.NET Core Web API + Kestrel |
| ORM & Veri Erişimi | Spring Data JPA + Hibernate (`JpaRepository`) | Entity Framework Core (`DbContext` / `DbSet<T>`) |
| Şema Oluşturma | `spring.jpa.hibernate.ddl-auto=update` + `database/01_create_database.sql` | EF Core Migrations (`Update-Database`) |
| Veritabanı & Sürücü | Microsoft SQL Server Express (`localhost\SQLEXPRESS`) + `mssql-jdbc` | MS SQL Server + `Microsoft.Data.SqlClient` |
| Paket Yönetimi | Apache Maven (`pom.xml`) | NuGet (`.csproj`) |
| Arayüz (Frontend) | HTML5, CSS3, Vanilla JavaScript (`src/main/resources/static/`) | Statik Web Frontend (Fetch API) |
| Test | JUnit 5 + Spring Boot Test + H2 (test profili) | xUnit / NUnit + InMemory DB |

### Katmanlı Mimari Yapısı
```text
src/main/java/com/hospital/
├── HospitalApplication.java       # Uygulama giriş noktası
├── domain/
│   ├── entity/                    # JPA Entity sınıfları (BaseEntity, User, Patient, Doctor, Staff, ...)
│   └── enums/                     # Role, AppointmentStatus
├── repository/                    # Spring Data JPA Repository arayüzleri (MS SQL Server sorguları)
├── pattern/                       # GoF Tasarım Desenleri (her biri kendi paketinde)
│   ├── singleton/                 # HospitalSystemConfig
│   ├── factory/                   # UserFactory, UserCreationParams, PasswordHasher
│   ├── observer/                  # AppointmentEventPublisher, AppointmentObserver, 3 somut observer + AbstractNotificationChannel
│   ├── state/                     # AppointmentState, AppointmentContext, 4 somut durum, AppointmentStateRegistry
│   ├── strategy/                  # SlotGenerationStrategy, BaseSlotStrategy, 3 somut strateji, SlotStrategyContext
│   ├── facade/                    # HospitalOperationsFacade
│   └── builder/                   # AppointmentBuilder (ek/bonus desen)
├── security/                      # SessionManager (Token tabanlı RBAC oturum yönetimi)
├── service/                       # İş kuralları, DtoMapper, DataSeeder
├── controller/                    # REST API uç noktaları
├── dto/                           # Request/Response Java Record DTO'ları
└── exception/                     # GlobalExceptionHandler ve özel istisnalar
```

---

## 3. Tasarım Desenleri ve Abstract Class Özeti

Detaylı UML diyagramları (Use-Case, ER, Class, Sequence) ve desen ilişkileri için: **[docs/TASARIM.md](docs/TASARIM.md)**

1. **Singleton (Zorunlu):** `HospitalSystemConfig` — Varsayılan randevu süresi, minimum iptal süresi, hasta başına maksimum aktif randevu sayısı ve aktif slot stratejisi tek bir thread-safe örnek üzerinden yönetilir.
2. **Factory Method (Zorunlu):** `UserFactory` — `Patient`, `Doctor` ve `Staff` nesnelerinin oluşturulması, şifre hashleme ve kurumsal numara üretimini `EnumMap` kayıt defteriyle kapsüller.
3. **Observer (Zorunlu):** `AppointmentEventPublisher` + `NotificationObserver`, `AuditLogObserver`, `ScheduleMetricsObserver` — Randevu olayları gerçekleştiğinde bildirim gönderimi, MS SQL denetim günlüğü ve canlı metrik güncellemesi gevşek bağlı (loosely coupled) olarak tetiklenir.
4. **State (Zorunlu):** `AppointmentState` + `ScheduledState`, `CompletedState`, `NoShowState`, `CancelledState` — Randevu durum geçişleri `if-else`/`switch-case` kullanılmadan polimorfik durum sınıfları ile yönetilir.
5. **Strategy (Ek Desen 1):** `SlotGenerationStrategy` + `StandardSlotStrategy`, `DepartmentCustomSlotStrategy`, `UrgentShortSlotStrategy` — Uygun randevu saat aralıkları doktor süresine, branş süresine veya hızlı 15 dakikalık poliklinik kuralına göre çalışma zamanında değiştirilebilir.
6. **Facade (Ek Desen 2):** `HospitalOperationsFacade` — Birden fazla servisi ilgilendiren süreçleri tek arayüzde toplar: doktor/hasta pasifleştirilirken ileri tarihli randevuların iptal edilip (State + Observer) ardından kaydın pasife alınması ve hasta "Özet" ekranı için randevu + bildirim verisinin birleştirilmesi.
7. **Builder (Bonus):** `AppointmentBuilder` — Çok parametreli `Appointment` nesnesinin doğrulama kurallarıyla adım adım kurulmasını sağlar.

**Abstract Class'lar (4 adet — yönerge en az 2 istiyor):**
- `BaseEntity` (`id`, `createdAt`, `updatedAt`, `active`, `getEntitySummary()`)
- `User` (`Patient`, `Doctor`, `Staff` üst sınıfı; `getRoleDisplayName()`, `getAllowedPermissions()`)
- `AbstractNotificationChannel` (`DatabaseNotificationChannel`, `EmailSimulationChannel` üst sınıfı; Template Method)
- `BaseSlotStrategy` (`StandardSlotStrategy`, `DepartmentCustomSlotStrategy`, `UrgentShortSlotStrategy` üst sınıfı)

---

## 4. Kurulum ve Çalıştırma

### Ön Koşullar
- **JDK 21 veya üzeri** (IntelliJ IDEA üzerinden indirilebilir)
- **Microsoft SQL Server Express (`localhost\SQLEXPRESS`)** ve isteğe bağlı SSMS (SQL Server Management Studio)
- **IntelliJ IDEA** (Maven dahili gelir) veya Maven 3.9+

### Adım 1: MS SQL Server Veritabanını Oluşturun
1. SQL Server Configuration Manager üzerinden **TCP/IP** protokolünün açık olduğundan emin olun (`SQLEXPRESS` servisi çalışır durumda olmalıdır).
2. `database/01_create_database.sql` dosyasını SSMS içinde açıp çalıştırın (veya komut satırından):
   ```powershell
   sqlcmd -S localhost\SQLEXPRESS -E -i database\01_create_database.sql
   ```
   Bu betik `HastaneRandevuDB` veritabanını ve `hastane_app` (`Hastane.2026!`) kullanıcısını oluşturur.
   > **Not:** Tablolar ve örnek veriler uygulama ilk açıldığında Hibernate (`ddl-auto=update`) ve `DataSeeder` tarafından otomatik olarak oluşturulur.

### Adım 2: Bağlantı Ayarları (`src/main/resources/application.properties`)
- **SQL Server Kimlik Doğrulaması (Varsayılan):** `application.properties` dosyası `localhost\SQLEXPRESS`, `HastaneRandevuDB`, kullanıcı `hastane_app` / şifre `Hastane.2026!` ile hazırdır. Kendi `sa` şifrenizle bağlanmak isterseniz dosyadaki `username` ve `password` değerlerini güncelleyebilirsiniz.
- **Windows Kimlik Doğrulaması (Integrated Security):** Uygulamayı `--spring.profiles.active=winauth` profili ile başlatabilirsiniz (Java library path içinde uygun `mssql-jdbc_auth-*.x64.dll` bulunmalıdır).

### Adım 3: Uygulamayı Çalıştırın
- **IntelliJ IDEA ile:** Proje klasörünü açın -> `pom.xml` dosyasını Maven projesi olarak yükleyin -> `HospitalApplication.java` sınıfındaki `main` metodunu çalıştırın.
- **Komut satırı ile:**
  ```powershell
  mvn spring-boot:run
  ```
- Tarayıcıdan **`http://localhost:8080`** adresini açın.

### Demo Giriş Bilgileri (Tüm hesaplarda şifre: `123456`)
| Rol | Kullanıcı Adı | E-posta |
|---|---|---|
| Hasta | `hasta` | `hasta@mail.com` |
| Hasta 2 | `zeynep.hasta` | `zeynep.sahin@mail.com` |
| Doktor (Kardiyoloji) | `dr.ahmet` | `ahmet.yilmaz@hastane.edu.tr` |
| Doktor (Dahiliye) | `dr.elif` | `elif.kaya@hastane.edu.tr` |
| Doktor (Göz) | `dr.mehmet` | `mehmet.arslan@hastane.edu.tr` |
| Hastane Personeli | `personel` | `personel@hastane.edu.tr` |

### Otomatik Testleri Çalıştırma
```powershell
mvn test
```

---

## 5. Ekip Üyeleri ve Sorumluluklar

| Ad Soyad | Sorumluluk Alanı | Tasarım Desenleri | GitHub Profili |
|---|---|---|---|
| Selin *[Soyad]* | Sistem analizi, veritabanı, kullanıcı yönetimi (ER Diagram) | Singleton, Factory | https://github.com/*[kullanici-adi]* |
| Güven Susam | Yazılım mimarisi, backend, temel iş süreçleri (Class Diagram) | State, Strategy | https://github.com/*[kullanici-adi]* |
| Hilal Başkut | Kullanıcı arayüzü, bildirim sistemi, entegrasyon (Use-Case ve Sequence Diagram) | Observer, Facade | https://github.com/*[kullanici-adi]* |
