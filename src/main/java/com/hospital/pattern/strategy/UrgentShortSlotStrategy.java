package com.hospital.pattern.strategy;

import com.hospital.domain.entity.Doctor;
import org.springframework.stereotype.Component;

/**
 * Somut Strateji #3: Yoğun dönemlerde veya hızlı polikliniklerde sabit 15 dakikalık slot üretir.
 */
@Component
public class UrgentShortSlotStrategy extends BaseSlotStrategy {

    @Override
    public String getStrategyKey() {
        return "URGENT_15";
    }

    @Override
    public String getDescription() {
        return "Hızlı Poliklinik Stratejisi (Sabit 15 dakikalık yoğun randevu dilimleri)";
    }

    @Override
    public int resolveSlotDurationMinutes(Doctor doctor) {
        return 15;
    }
}
