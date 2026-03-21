package com.alive.backend.service;

import com.alive.backend.domain.notification.NotificationTask;

public interface NotificationSender {

    NotificationSendResult send(NotificationTask notificationTask, NotificationMessage message);
}
