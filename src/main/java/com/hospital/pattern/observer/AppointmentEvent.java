package com.hospital.pattern.observer;

import com.hospital.domain.entity.Appointment;

import java.time.LocalDateTime;

public class AppointmentEvent {
    private final AppointmentEventType eventType;
    private final Appointment appointment;
    private final String actorUsername;
    private final String actorRole;
    private final String details;
    private final LocalDateTime occurredAt;

    public AppointmentEvent(
            AppointmentEventType eventType,
            Appointment appointment,
            String actorUsername,
            String actorRole,
            String details
    ) {
        this.eventType = eventType;
        this.appointment = appointment;
        this.actorUsername = actorUsername;
        this.actorRole = actorRole;
        this.details = details;
        this.occurredAt = LocalDateTime.now();
    }

    public AppointmentEventType getEventType() {
        return eventType;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public String getActorRole() {
        return actorRole;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }
}
