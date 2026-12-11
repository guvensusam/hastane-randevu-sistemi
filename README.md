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

### Adım 1: SQL Server'ı Ayarlayın (ilk kurulumda bir kez)
Uygulama SQL Server'a **`localhost:1433`** üzerinden, **kullanıcı adı / şifre** ile bağlanır. SQL Server Express varsayılan olarak bu ikisine de kapalı geldiği için aşağıdaki iki ayar gereklidir.

**a) SQL Server Kimlik Doğrulamasını açın (SSMS)**
1. SSMS ile `localhost\SQLEXPRESS` sunucusuna **Windows Authentication** ile bağlanın.
2. Object Explorer'da sunucuya sağ tıklayın → **Properties (Özellikler) → Security (Güvenlik)**.
3. **SQL Server and Windows Authentication mode** (SQL Server ve Windows Kimlik Doğrulaması modu) seçeneğini işaretleyip **OK** deyin.
4. Sunucuya tekrar sağ tıklayıp **Restart (Yeniden Başlat)** ile servisi yeniden başlatın.

**b) TCP/IP'yi açıp 1433 portunu sabitleyin (SQL Server Configuration Manager)**
1. **SQL Server Configuration Manager**'ı açın (Başlat menüsünde bulunamazsa `Win + R` → `SQLServerManager<sürüm>.msc`, ör. SQL Server 2025 için `SQLServerManager17.msc`).
2. **SQL Server Network Configuration → Protocols for SQLEXPRESS** altında **TCP/IP**'ye sağ tıklayıp **Enable** deyin.
3. **TCP/IP**'ye çift tıklayın → **IP Addresses** sekmesi → en alttaki **IPAll** bölümünde:
   - **TCP Dynamic Ports**: boş bırakın (içindeki `0` dahil silin)
   - **TCP Port**: `1433`
4. **SQL Server Services** altında **SQL Server (SQLEXPRESS)**'e sağ tıklayıp **Restart** deyin.

### Adım 2: Veritabanını Oluşturun
`database/01_create_database.sql` dosyasını SSMS'te açıp **F5** ile çalıştırın (veya komut satırından):
```powershell
sqlcmd -S localhost\SQLEXPRESS -E -i database\01_create_database.sql
```
Bu betik `HastaneRandevuDB` veritabanını ve `hastane_app` (`Hastane.2026!`) kullanıcısını oluşturur.
> **Not:** Tablolar ve örnek veriler uygulama ilk açıldığında Hibernate (`ddl-auto=update`) ve `DataSeeder` tarafından otomatik olarak oluşturulur. Veritabanında kayıt varsa örnek veriler tekrar eklenmez; uygulama kapatılıp açıldığında veriler korunur.

### Adım 3: Bağlantı Ayarları (`src/main/resources/application.properties`)
- **SQL Server Kimlik Doğrulaması (Varsayılan):** Bağlantı adresi `jdbc:sqlserver://localhost:1433;databaseName=HastaneRandevuDB;...;sendTimeAsDatetime=false`, kullanıcı `hastane_app`, şifre `Hastane.2026!` olarak hazırdır; Adım 1 ve 2 yapıldıysa değişiklik gerekmez. Farklı bir kullanıcı/şifre için `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` ortam değişkenleri kullanılabilir.
- **Windows Kimlik Doğrulaması (Integrated Security):** Uygulamayı `--spring.profiles.active=winauth` profili ile başlatabilirsiniz (Java library path içinde uygun `mssql-jdbc_auth-*.x64.dll` bulunmalıdır).
- **Önemli:** Bağlantı adresindeki `sendTimeAsDatetime=false` silinmemelidir. Bu ayar olmadan JDBC sürücüsü saat değerlerini `datetime` olarak gönderir ve randevu çakışma kontrolü *"The data types time and datetime are incompatible"* hatası verir.

### Adım 4: Uygulamayı Çalıştırın
- **IntelliJ IDEA ile:** Proje klasörünü açın → sağ alttaki **Load Maven Project** bildirimine tıklayın → bağımlılıkların inmesini bekleyin → `HospitalApplication.java` sınıfındaki `main` metodunu çalıştırın.
- **Komut satırı ile:**
  ```powershell
  mvn spring-boot:run
  ```
- Konsolda `Started HospitalApplication` yazısı görüldükten sonra tarayıcıdan **`http://localhost:8080`** adresini açın.

### Sık Karşılaşılan Hatalar
| Hata | Sebep ve Çözüm |
|---|---|
| `The TCP/IP connection to the host localhost, port 1433 has failed` | TCP/IP kapalı veya 1433 portu tanımlı değil → Adım 1-b |
| `Login failed for user 'hastane_app'` | SQL Server Kimlik Doğrulaması kapalı (Adım 1-a) veya betik çalıştırılmamış (Adım 2) |
| `Cannot open database "HastaneRandevuDB"` | Veritabanı oluşturulmamış → Adım 2 |
| `The data types time and datetime are incompatible` | Bağlantı adresinden `sendTimeAsDatetime=false` silinmiş → Adım 3 |
| `Port 8080 was already in use` | Uygulama zaten çalışıyor veya portu başka bir program kullanıyor; açık olanı kapatın |

### Demo Giriş Bilgileri (Tüm hesaplarda şifre: `123456`)
| Rol | Kullanıcı Adı | E-posta |
|---|---|---|
| Hasta | `hasta` | `hasta@mail.com` |
| Hasta 2 | `zeynep.hasta` | `zeynep.sahin@mail.com` |
| Doktor (Kardiyoloji) | `dr.ahmet` | `ahmet.yilmaz@hastane.edu.tr` |
| Doktor (Dahiliye) | `dr.elif` | `elif.kaya@hastane.edu.tr` |
| Doktor (Göz) | `dr.mehmet` | `mehmet.arslan@hastane.edu.tr` |
| Doktor (Ortopedi) | `dr.zeynep` | `zeynep.celik@hastane.edu.tr` |
| Doktor (Nöroloji) | `dr.can` | `can.ozturk@hastane.edu.tr` |
| Hastane Personeli | `personel` | `personel@hastane.edu.tr` |

### Otomatik Testleri Çalıştırma
```powershell
mvn test
```

---

## 5. Ekip Üyeleri ve Sorumluluklar

| Ad Soyad | Sorumluluk Alanı | Tasarım Desenleri | GitHub Profili |
|---|---|---|---|
| Selin Avcı | Sistem analizi, veritabanı, kullanıcı yönetimi (ER Diagram) | Singleton, Factory | [github.com/seliavci](https://github.com/seliavci) |
| Güven Susam | Yazılım mimarisi, backend, temel iş süreçleri (Class Diagram) | State, Strategy | [github.com/guvensusam](https://github.com/guvensusam) |
| Hilal Başkut | Kullanıcı arayüzü, bildirim sistemi, entegrasyon (Use-Case ve Sequence Diagram) | Observer, Facade | [github.com/hilalbaskut](https://github.com/hilalbaskut) |
