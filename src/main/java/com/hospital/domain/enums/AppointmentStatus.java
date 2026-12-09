package com.hospital.domain.enums;

public enum AppointmentStatus {
    SCHEDULED("Planlandı"),
    COMPLETED("Tamamlandı"),
    NO_SHOW("Gelmedi"),
    CANCELLED("İptal Edildi");

    private final String turkishLabel;

    AppointmentStatus(String turkishLabel) {
        this.turkishLabel = turkishLabel;
    }

    public String getTurkishLabel() {
        return turkishLabel;
    }
}
