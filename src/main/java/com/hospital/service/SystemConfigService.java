package com.hospital.service;

import com.hospital.domain.entity.SystemConfigRecord;
import com.hospital.dto.ManagementDtos;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import com.hospital.pattern.strategy.SlotStrategyContext;
import com.hospital.repository.SystemConfigRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HospitalSystemConfig (Singleton) ile MS SQL Server veritabanı arasındaki
 * kalıcılık senkronizasyonunu yönetir.
 * Uygulama açılırken kayıtlı ayarları Singleton'a yükler; personel ayarı
 * güncellediğinde hem Singleton'ı hem de veritabanını günceller.
 */
@Service
public class SystemConfigService {

    private static final String DEFAULT_KEY = "DEFAULT";

    private final SystemConfigRepository configRepository;
    private final SlotStrategyContext slotStrategyContext;

    public SystemConfigService(SystemConfigRepository configRepository,
                               SlotStrategyContext slotStrategyContext) {
        this.configRepository = configRepository;
        this.slotStrategyContext = slotStrategyContext;
    }

    @PostConstruct
    public void loadFromDatabaseOnStartup() {
        HospitalSystemConfig singleton = HospitalSystemConfig.getInstance();
        configRepository.findByConfigKey(DEFAULT_KEY).ifPresentOrElse(
                record -> singleton.updateConfig(
                        record.getHospitalName(),
                        record.getDefaultSlotDurationMinutes(),
                        record.getMinCancelNoticeHours(),
                        record.getMaxActiveAppointmentsPerPatient(),
                        record.getActiveSlotStrategyKey()
                ),
                () -> persistCurrentSingleton(singleton)
        );
    }

    @Transactional
    public ManagementDtos.SystemConfigResponse updateConfig(ManagementDtos.SystemConfigRequest req) {
        HospitalSystemConfig singleton = HospitalSystemConfig.getInstance();
        singleton.updateConfig(
                req.hospitalName(),
                req.defaultSlotDurationMinutes(),
                req.minCancelNoticeHours(),
                req.maxActiveAppointmentsPerPatient(),
                req.activeSlotStrategyKey()
        );
        persistCurrentSingleton(singleton);
        return getConfigResponse();
    }

    public ManagementDtos.SystemConfigResponse getConfigResponse() {
        HospitalSystemConfig c = HospitalSystemConfig.getInstance();
        return new ManagementDtos.SystemConfigResponse(
                c.getHospitalName(),
                c.getDefaultSlotDurationMinutes(),
                c.getMinCancelNoticeHours(),
                c.getMaxActiveAppointmentsPerPatient(),
                c.getActiveSlotStrategyKey(),
                slotStrategyContext.listAvailableStrategies()
        );
    }

    private void persistCurrentSingleton(HospitalSystemConfig singleton) {
        SystemConfigRecord record = configRepository.findByConfigKey(DEFAULT_KEY)
                .orElseGet(() -> {
                    SystemConfigRecord r = new SystemConfigRecord();
                    r.setConfigKey(DEFAULT_KEY);
                    return r;
                });
        record.setHospitalName(singleton.getHospitalName());
        record.setDefaultSlotDurationMinutes(singleton.getDefaultSlotDurationMinutes());
        record.setMinCancelNoticeHours(singleton.getMinCancelNoticeHours());
        record.setMaxActiveAppointmentsPerPatient(singleton.getMaxActiveAppointmentsPerPatient());
        record.setActiveSlotStrategyKey(singleton.getActiveSlotStrategyKey());
        configRepository.save(record);
    }
}
