package com.hospital.pattern.observer;

import com.hospital.domain.entity.NotificationLog;
import com.hospital.domain.entity.User;
import com.hospital.repository.NotificationLogRepository;
import org.springframework.stereotype.Component;

@Component
public class DatabaseNotificationChannel extends AbstractNotificationChannel {

    private final NotificationLogRepository notificationLogRepository;

    public DatabaseNotificationChannel(NotificationLogRepository notificationLogRepository) {
        this.notificationLogRepository = notificationLogRepository;
    }

    @Override
    public String getChannelName() {
        return "IN_APP";
    }

    @Override
    protected void dispatch(User recipient, String title, String formattedMessage) {
        NotificationLog log = new NotificationLog();
        log.setRecipientUser(recipient);
        log.setChannel(getChannelName());
        log.setTitle(title);
        log.setMessage(formattedMessage);
        log.setRead(false);
        notificationLogRepository.save(log);
    }
}
