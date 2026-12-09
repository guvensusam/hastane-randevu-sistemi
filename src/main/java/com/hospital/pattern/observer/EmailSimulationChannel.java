package com.hospital.pattern.observer;

import com.hospital.domain.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailSimulationChannel extends AbstractNotificationChannel {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailSimulationChannel.class);

    @Override
    protected boolean isValidRecipient(User recipient) {
        return super.isValidRecipient(recipient)
                && recipient.getEmail() != null
                && !recipient.getEmail().isBlank();
    }

    @Override
    public String getChannelName() {
        return "EMAIL_SIM";
    }

    @Override
    protected void dispatch(User recipient, String title, String formattedMessage) {
        LOGGER.info("[E-POSTA BİLDİRİM SİMÜLASYONU] Alıcı: {} | Başlık: {} | Mesaj: {}",
                recipient.getEmail(), title, formattedMessage);
    }
}
