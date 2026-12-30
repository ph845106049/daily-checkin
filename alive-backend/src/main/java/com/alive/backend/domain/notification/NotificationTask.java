package com.alive.backend.domain.notification;

import com.alive.backend.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notification_task")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationTask extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_type", nullable = false, length = 32)
    private String businessType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(name = "receiver_type", nullable = false, length = 32)
    private String receiverType;

    @Column(name = "receiver_target", nullable = false, length = 255)
    private String receiverTarget;

    @Column(name = "channel", nullable = false, length = 32)
    private String channel;

    @Column(name = "locale", nullable = false, length = 16)
    private String locale;

    @Column(name = "template_code", nullable = false, length = 64)
    private String templateCode;

    @Column(name = "template_params", length = 2000)
    private String templateParams;

    @Column(name = "access_token", length = 128)
    private String accessToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "send_status", nullable = false, length = 32)
    private NotificationSendStatus sendStatus;

    @Column(name = "provider_message_id", length = 128)
    private String providerMessageId;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @Column(name = "reminder_date")
    private LocalDate reminderDate;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "first_viewed_at")
    private LocalDateTime firstViewedAt;

    @Column(name = "feedback_status", length = 32)
    private String feedbackStatus;

    @Column(name = "feedback_at")
    private LocalDateTime feedbackAt;

    @Builder
    public NotificationTask(
            String businessType,
            Long businessId,
            String receiverType,
            String receiverTarget,
            String channel,
            String locale,
            String templateCode,
            String templateParams,
            String accessToken,
            NotificationSendStatus sendStatus,
            String providerMessageId,
            String failureReason,
            Integer retryCount,
            LocalDate reminderDate,
            LocalDateTime sentAt) {
        this.businessType = businessType;
        this.businessId = businessId;
        this.receiverType = receiverType;
        this.receiverTarget = receiverTarget;
        this.channel = channel;
        this.locale = locale;
        this.templateCode = templateCode;
        this.templateParams = templateParams;
        this.accessToken = accessToken;
        this.sendStatus = sendStatus;
        this.providerMessageId = providerMessageId;
        this.failureReason = failureReason;
        this.retryCount = retryCount;
        this.reminderDate = reminderDate;
        this.sentAt = sentAt;
    }
}
