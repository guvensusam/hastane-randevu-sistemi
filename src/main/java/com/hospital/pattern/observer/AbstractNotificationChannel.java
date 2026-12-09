package com.hospital.pattern.observer;

import com.hospital.domain.entity.User;

/**
 * ABSTRACT CLASS #3: AbstractNotificationChannel
 * Bildirim gönderim akışını şablonlaştırır (doğrulama -> biçimlendirme -> iletim).
 * Somut kanallar (DatabaseNotificationChannel, EmailSimulationChannel) iletim
 * ayrıntısını kendi ihtiyaçlarına göre özelleştirir.
 */
public abstract class AbstractNotificationChannel {

    public final void send(User recipient, String title, String body) {
        if (!isValidRecipient(recipient)) {
            return;
        }
        String formattedMessage = formatMessage(recipient, title, body);
        dispatch(recipient, title, formattedMessage);
    }

    protected boolean isValidRecipient(User recipient) {
        return recipient != null && recipient.isActive();
    }

    protected String formatMessage(User recipient, String title, String body) {
        return "Sayın " + recipient.getFullName() + ", " + body;
    }

    public abstract String getChannelName();

    protected abstract void dispatch(User recipient, String title, String formattedMessage);
}
