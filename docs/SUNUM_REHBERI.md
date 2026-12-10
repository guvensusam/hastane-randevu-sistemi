# Sunum Hazırlık Rehberi (Hocanın Muhtemel Soruları ve Kısa Cevaplar)

## 1. C# / EF Core Bilen Biri İçin Java / Spring Boot Özeti
- **Spring Boot** = ASP.NET Core (uygulamayı başlatır, gömülü Tomcat sunucusuyla `localhost:8080` üzerinden web ve API sunar).
- **Entity (`@Entity`)** = EF Core'daki Model sınıfları (`Patient`, `Doctor`, `Appointment` vb.).
- **Repository (`JpaRepository`)** = EF Core `DbSet<T>` (SQL yazmadan `save`, `findById`, `findAll`, `delete` sağlar).
- **`spring.jpa.hibernate.ddl-auto=update`** = EF Core `Update-Database` (Entity sınıflarına göre MS SQL Server tablolarını otomatik oluşturur ve günceller).
- **Controller (`@RestController`)** = ASP.NET Core Controller (HTTP `GET/POST/PUT/DELETE` isteklerini karşılar ve JSON döndürür).
- **`pom.xml`** = `.csproj` (Maven bağımlılık ve derleme dosyası).

---

## 2. Hocanın Tasarım Deseni Sorularına Net Cevaplar

### "Singleton desenini nerede kullandınız? Neden?"
- **Sınıf:** `com.hospital.pattern.singleton.HospitalSystemConfig`
- **Nasıl:** `private` constructor, `private static volatile` instance ve double-checked locking `getInstance()`.
- **Neden:** Hastane adı, varsayılan randevu süresi, minimum iptal süresi (saat), hasta başına maksimum aktif randevu sayısı ve aktif slot stratejisi tüm servislerde aynı tutarlı değerden okunmalıdır.
- **Olmazsa ne olurdu?** Farklı servisler kendi ayar nesnesini oluşturur, personel panelinden yapılan bir kural değişikliği randevu servisine yansımazdı.

### "Factory desenini nerede kullandınız? Neden?"
- **Sınıf:** `com.hospital.pattern.factory.UserFactory`
- **Nasıl:** `EnumMap<Role, Function<UserCreationParams, User>>` ile `if/switch` yazmadan role göre `Patient`, `Doctor` veya `Staff` üretir; şifreyi SHA-256 ile hashler ve hasta/sicil/personel kodunu otomatik üretir.
- **Olmazsa ne olurdu?** `AuthService`, `DoctorService`, `PatientService` içinde her yerde `new Patient()` / `new Doctor()` ve tekrarlayan kod/validasyon karmaşası olurdu.

### "Observer desenini nerede kullandınız? Neden?"
- **Sınıflar:** `AppointmentEventPublisher` (Subject), `AppointmentObserver` (arayüz) ve 3 somut gözlemci: `NotificationObserver` (hasta+doktor bildirimi), `AuditLogObserver` (MS SQL `audit_logs` kaydı), `ScheduleMetricsObserver` (canlı sayaçlar).
- **Olmazsa ne olurdu?** `AppointmentService` içine bildirim, loglama ve istatistik kodları gömülürdü; yeni bir kanal (ör. SMS) eklemek için randevu servisini değiştirmek gerekirdi (Open/Closed ilkesi bozulurdu).

### "State desenini if-else olmadan nasıl uyguladınız?"
- **Sınıflar:** `AppointmentState` arayüzü, `AppointmentContext`, `AppointmentStateRegistry` ve 4 somut durum sınıfı: `ScheduledState`, `CompletedState`, `NoShowState`, `CancelledState`.
- **Nasıl:** Her durum sınıfı `complete`, `markNoShow`, `cancel`, `reschedule` metodlarını kendi kurallarına göre uygular. Örneğin `CompletedState.cancel()` doğrudan `IllegalStateException` fırlatır; `ScheduledState.cancel()` ise `CancelledState`'e geçirir. Servis katmanında tek bir `if (status == ...)` yoktur.

### "Ek tasarım desenleriniz neler?"
1. **Strategy (`SlotGenerationStrategy`):** Doktorun uygun randevu saatlerini üretme algoritmasını (`StandardSlotStrategy`, `DepartmentCustomSlotStrategy`, `UrgentShortSlotStrategy`) çalışma zamanında değiştirilebilir kılar. Personel "Sistem Ayarları" ekranından stratejiyi değiştirdiğinde randevu saat aralıkları anında değişir.
2. **Facade (`HospitalOperationsFacade`):** Birden fazla servisi ilgilendiren süreçleri tek metodun arkasına saklar.
   - *Örnek:* Personel doktoru pasifleştirdiğinde `deactivateDoctor()` önce doktorun ileri tarihli randevularını bulur, her birini `AppointmentService.cancelAppointment()` ile iptal eder (bu sırada **State** Planlandı→İptal geçişini yapar, **Observer** hastaya bildirim ve denetim kaydı üretir), en son doktoru pasife alır. Hepsi tek transaction'dır.
   - *Olmazsa ne olurdu?* `StaffController` dört servisi doğru sırayla çağırmak zorunda kalırdı; bir yerde unutulursa pasif doktora ait "Planlandı" durumunda sahipsiz randevular kalır, hastalar haberdar olmazdı.
   - *Facade ile Service farkı:* Servisler tek bir alanın iş kurallarını uygular; Facade yeni iş kuralı eklemez, mevcut servisleri bir süreç içinde **koordine eder**.
3. **Builder (Bonus, `AppointmentBuilder`):** 8+ alanlı `Appointment` nesnesini adım adım, zorunlu alanları ve saat aralığını doğrulayarak okunabilir şekilde oluşturur.

### "Abstract Class nerede kullanıldı?"
Projede 4 adet vardır (en az 2 zorunlu):
1. `BaseEntity`: Tüm veritabanı tablolarının ortak `id`, `createdAt`, `updatedAt`, `active` alanları ve `abstract getEntitySummary()` metodu.
2. `User`: `Patient`, `Doctor`, `Staff` üst sınıfı; ortak profil/iletişim alanları + `abstract getRoleDisplayName()` ve `abstract getAllowedPermissions()`. (Veritabanında `@Inheritance(strategy = InheritanceType.JOINED)` ile normalize tablo yapısı kurar.)
3. `AbstractNotificationChannel`: Bildirim gönderim şablonu (`DatabaseNotificationChannel`, `EmailSimulationChannel`).
4. `BaseSlotStrategy`: Ortak slot üretim iskeleti (`StandardSlotStrategy`, `DepartmentCustomSlotStrategy`, `UrgentShortSlotStrategy`).

---

## 3. Sunumda Canlı Demo Akışı (5 Dakika)
1. **Hasta (`hasta` / `123456`) ile giriş yapın:**
   - Doktor arayın, branş seçin, tarih seçin -> yalnızca uygun saatlerin geldiğini (öğle arası 12:00-13:00 ve dolu saatlerin gelmediğini) gösterin.
   - Randevu oluşturun -> sağ üstteki zil ikonundan (`NotificationObserver`) gelen bildirimi gösterin.
   - Randevuyu güncelleyin veya iptal edin -> iptal edilen saatin yeniden müsait olduğunu gösterin.
2. **Doktor (`dr.ahmet` / `123456`) ile giriş yapın:**
   - Günlük ve Haftalık takvimi gösterin (yalnızca kendi randevuları görünür).
   - Bir randevuyu **Tamamlandı** yapıp muayene notu girin -> tekrar iptal edilmeye çalışıldığında State deseninin izin vermediğini anlatın.
   - Çalışma takviminden bir gün ekleyin/güncelleyin.
3. **Personel (`personel` / `123456`) ile giriş yapın:**
   - Genel Bakış ekranında doktor iş yükü tablosunu ve `ScheduleMetricsObserver` sayaçlarını gösterin.
   - Sistem Ayarları ekranından `Strategy` seçeneğini `URGENT_15` yapıp kaydedin (`Singleton` + `Strategy` canlı kanıtı!).
   - Denetim Kayıtları sekmesinde `AuditLogObserver` tarafından MS SQL'e yazılan tüm işlemleri gösterin.
   - Randevusu olan bir doktoru **Pasifleştir** -> "İptal edilen randevu sayısı: N" mesajı (`Facade`) -> hasta ile giriş yapıp bildirimi ve iptal edilen randevuyu gösterin.
