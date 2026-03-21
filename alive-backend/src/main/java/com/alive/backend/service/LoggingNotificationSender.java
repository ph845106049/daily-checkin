package com.alive.backend.service;

import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.notification.NotificationTask;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoggingNotificationSender implements NotificationSender {

    private final AliveProperties aliveProperties;

    @Override
    public NotificationSendResult send(NotificationTask notificationTask, NotificationMessage message) {
        String provider = aliveProperties.getNotification().getProvider().toUpperCase(Locale.ROOT);
        if (!"LOG".equals(provider)) {
            throw new IllegalStateException("Unsupported notification provider: " + provider);
        }

        String providerMessageId = "LOG-" + UUID.randomUUID();
        log.info(
                "Dispatch notification provider={}, taskId={}, receiver={}, channel={}, content={}",
                provider,
                notificationTask.getId(),
                message.receiverTarget(),
                message.channel(),
                message.content());
        return new NotificationSendResult(providerMessageId);
    }
}
