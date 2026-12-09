package com.hospital.pattern.observer;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Somut Observer #3: Çalışma zamanı boyunca gerçekleşen randevu olaylarının
 * anlık metrik sayaçlarını tutar.
 */
@Component
public class ScheduleMetricsObserver implements AppointmentObserver {

    private final Map<AppointmentEventType, AtomicLong> counters = new EnumMap<>(AppointmentEventType.class);

    public ScheduleMetricsObserver() {
        for (AppointmentEventType type : AppointmentEventType.values()) {
            counters.put(type, new AtomicLong(0));
        }
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        counters.get(event.getEventType()).incrementAndGet();
    }

    public Map<String, Long> getMetricsSnapshot() {
        Map<String, Long> snapshot = new java.util.LinkedHashMap<>();
        for (Map.Entry<AppointmentEventType, AtomicLong> entry : counters.entrySet()) {
            snapshot.put(entry.getKey().name(), entry.getValue().get());
        }
        return snapshot;
    }
}
