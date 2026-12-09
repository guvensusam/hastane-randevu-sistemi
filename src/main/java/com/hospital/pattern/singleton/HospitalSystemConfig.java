package com.hospital.pattern.singleton;

/**
 * TASARIM DESENİ #1 (ZORUNLU): SINGLETON
 * Uygulama genelindeki hastane kurallarını (varsayılan randevu süresi,
 * minimum iptal süresi, maksimum aktif randevu sayısı, varsayılan slot stratejisi)
 * tek bir merkezi örnek üzerinden thread-safe biçimde yönetir.
 */
public final class HospitalSystemConfig {

    private static volatile HospitalSystemConfig instance;

    private String hospitalName = "Kırklareli Üniversitesi Eğitim ve Araştırma Hastanesi";
    private int defaultSlotDurationMinutes = 30;
    private int minCancelNoticeHours = 2;
    private int maxActiveAppointmentsPerPatient = 5;
    private String activeSlotStrategyKey = "STANDARD";

    private HospitalSystemConfig() {
        // Dışarıdan yeni örnek (new) oluşturulmasını engeller.
    }

    public static HospitalSystemConfig getInstance() {
        if (instance == null) {
            synchronized (HospitalSystemConfig.class) {
                if (instance == null) {
                    instance = new HospitalSystemConfig();
                }
            }
        }
        return instance;
    }

    public synchronized void updateConfig(
            String hospitalName,
            int defaultSlotDurationMinutes,
            int minCancelNoticeHours,
            int maxActiveAppointmentsPerPatient,
            String activeSlotStrategyKey
    ) {
        if (hospitalName != null && !hospitalName.isBlank()) {
            this.hospitalName = hospitalName.trim();
        }
        if (defaultSlotDurationMinutes >= 10 && defaultSlotDurationMinutes <= 120) {
            this.defaultSlotDurationMinutes = defaultSlotDurationMinutes;
        }
        if (minCancelNoticeHours >= 0 && minCancelNoticeHours <= 72) {
            this.minCancelNoticeHours = minCancelNoticeHours;
        }
        if (maxActiveAppointmentsPerPatient >= 1 && maxActiveAppointmentsPerPatient <= 20) {
            this.maxActiveAppointmentsPerPatient = maxActiveAppointmentsPerPatient;
        }
        if (activeSlotStrategyKey != null && !activeSlotStrategyKey.isBlank()) {
            this.activeSlotStrategyKey = activeSlotStrategyKey.trim().toUpperCase();
        }
    }

    public synchronized void resetDefaults() {
        this.hospitalName = "Kırklareli Üniversitesi Eğitim ve Araştırma Hastanesi";
        this.defaultSlotDurationMinutes = 30;
        this.minCancelNoticeHours = 2;
        this.maxActiveAppointmentsPerPatient = 5;
        this.activeSlotStrategyKey = "STANDARD";
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public int getDefaultSlotDurationMinutes() {
        return defaultSlotDurationMinutes;
    }

    public int getMinCancelNoticeHours() {
        return minCancelNoticeHours;
    }

    public int getMaxActiveAppointmentsPerPatient() {
        return maxActiveAppointmentsPerPatient;
    }

    public String getActiveSlotStrategyKey() {
        return activeSlotStrategyKey;
    }
}
