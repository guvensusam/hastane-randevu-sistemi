package com.hospital.domain.enums;

public enum Role {
    PATIENT("Hasta"),
    DOCTOR("Doktor"),
    STAFF("Hastane Personeli");

    private final String turkishLabel;

    Role(String turkishLabel) {
        this.turkishLabel = turkishLabel;
    }

    public String getTurkishLabel() {
        return turkishLabel;
    }
}
