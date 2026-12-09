package com.hospital.pattern.strategy;

import com.hospital.domain.entity.Doctor;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import org.springframework.stereotype.Component;

/**
 * Somut Strateji #1: Doktorun tanımlı randevu süresini (yoksa Singleton varsayılanını) kullanır.
 */
@Component
public class StandardSlotStrategy extends BaseSlotStrategy {

    @Override
    public String getStrategyKey() {
        return "STANDARD";
    }

    @Override
    public String getDescription() {
        return "Standart Doktor Süresi Stratejisi (Doktorun tanımlı muayene süresini kullanır)";
    }

    @Override
    public int resolveSlotDurationMinutes(Doctor doctor) {
        if (doctor != null && doctor.getSlotDurationMinutes() >= 10) {
            return doctor.getSlotDurationMinutes();
        }
        return HospitalSystemConfig.getInstance().getDefaultSlotDurationMinutes();
    }
}
