package com.hospital.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Sistem ayarlarının (HospitalSystemConfig Singleton değerlerinin)
 * MS SQL Server veritabanında kalıcı olarak saklandığı varlık sınıfı.
 */
@Entity
@Table(name = "system_configs")
public class SystemConfigRecord extends BaseEntity {

    @Column(name = "config_key", nullable = false, unique = true, length = 50)
    private String configKey = "DEFAULT";

    @Column(name = "hospital_name", nullable = false, length = 200)
    private String hospitalName;

    @Column(name = "default_slot_duration_minutes", nullable = false)
    private int defaultSlotDurationMinutes;

    @Column(name = "min_cancel_notice_hours", nullable = false)
    private int minCancelNoticeHours;

    @Column(name = "max_active_appointments_per_patient", nullable = false)
    private int maxActiveAppointmentsPerPatient;

    @Column(name = "active_slot_strategy_key", nullable = false, length = 40)
    private String activeSlotStrategyKey;

    @Override
    public String getEntitySummary() {
        return "Sistem Ayarı: " + hospitalName + " (" + activeSlotStrategyKey + ")";
    }

    public String getConfigKey() {
        return configKey;
    }

    public void setConfigKey(String configKey) {
        this.configKey = configKey;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public int getDefaultSlotDurationMinutes() {
        return defaultSlotDurationMinutes;
    }

    public void setDefaultSlotDurationMinutes(int defaultSlotDurationMinutes) {
        this.defaultSlotDurationMinutes = defaultSlotDurationMinutes;
    }

    public int getMinCancelNoticeHours() {
        return minCancelNoticeHours;
    }

    public void setMinCancelNoticeHours(int minCancelNoticeHours) {
        this.minCancelNoticeHours = minCancelNoticeHours;
    }

    public int getMaxActiveAppointmentsPerPatient() {
        return maxActiveAppointmentsPerPatient;
    }

    public void setMaxActiveAppointmentsPerPatient(int maxActiveAppointmentsPerPatient) {
        this.maxActiveAppointmentsPerPatient = maxActiveAppointmentsPerPatient;
    }

    public String getActiveSlotStrategyKey() {
        return activeSlotStrategyKey;
    }

    public void setActiveSlotStrategyKey(String activeSlotStrategyKey) {
        this.activeSlotStrategyKey = activeSlotStrategyKey;
    }
}
