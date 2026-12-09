package com.hospital.pattern.state;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.enums.AppointmentStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Veritabanından okunan AppointmentStatus değerini switch/if-else kullanmadan
 * doğrudan ilgili AppointmentState nesnesine eşleyen kayıt defteri.
 */
@Component
public class AppointmentStateRegistry {

    private final Map<AppointmentStatus, AppointmentState> stateMap = new EnumMap<>(AppointmentStatus.class);

    public AppointmentStateRegistry(List<AppointmentState> states) {
        for (AppointmentState state : states) {
            stateMap.put(state.getStatus(), state);
        }
    }

    public AppointmentContext createContext(Appointment appointment) {
        AppointmentState state = stateMap.get(appointment.getStatus());
        if (state == null) {
            throw new IllegalStateException("Tanımsız randevu durumu: " + appointment.getStatus());
        }
        return new AppointmentContext(appointment, state);
    }
}
