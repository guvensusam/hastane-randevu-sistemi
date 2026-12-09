package com.hospital.pattern.observer;

public enum AppointmentEventType {
    CREATED("Randevu Oluşturuldu"),
    RESCHEDULED("Randevu Güncellendi"),
    COMPLETED("Muayene Tamamlandı"),
    NO_SHOW("Hasta Gelmedi"),
    CANCELLED("Randevu İptal Edildi");

    private final String label;

    AppointmentEventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
