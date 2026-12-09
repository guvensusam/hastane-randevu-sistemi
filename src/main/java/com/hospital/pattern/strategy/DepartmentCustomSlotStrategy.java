package com.hospital.pattern.strategy;

import com.hospital.domain.entity.Doctor;
import com.hospital.pattern.singleton.HospitalSystemConfig;
import org.springframework.stereotype.Component;

/**
 * Somut Strateji #2: Branşa özgü tanımlanan muayene süresini (Department.defaultSlotMinutes) kullanır.
 */
@Component
public class DepartmentCustomSlotStrategy extends BaseSlotStrategy {

    @Override
    public String getStrategyKey() {
        return "DEPARTMENT";
    }

    @Override
    public String getDescription() {
        return "Branş Bazlı Süre Stratejisi (Poliklinik/branş için tanımlı süreyi kullanır)";
    }

    @Override
    public int resolveSlotDurationMinutes(Doctor doctor) {
        if (doctor != null && doctor.getDepartment() != null
                && doctor.getDepartment().getDefaultSlotMinutes() >= 10) {
            return doctor.getDepartment().getDefaultSlotMinutes();
        }
        return HospitalSystemConfig.getInstance().getDefaultSlotDurationMinutes();
    }
}
