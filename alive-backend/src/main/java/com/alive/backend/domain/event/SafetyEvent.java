package com.alive.backend.domain.event;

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
@Table(name = "safety_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SafetyEvent extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "missed_days", nullable = false)
    private Integer missedDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 32)
    private SafetyEventTriggerType triggerType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private SafetyEventStatus status;

    @Column(name = "latest_checkin_at")
    private LocalDateTime latestCheckinAt;

    @Column(name = "assigned_admin_id")
    private Long assignedAdminId;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Builder
    public SafetyEvent(
            Long userId,
            LocalDate eventDate,
            Integer missedDays,
            SafetyEventTriggerType triggerType,
            SafetyEventStatus status,
            LocalDateTime latestCheckinAt,
            Long assignedAdminId,
            LocalDateTime closedAt) {
        this.userId = userId;
        this.eventDate = eventDate;
        this.missedDays = missedDays;
        this.triggerType = triggerType;
        this.status = status;
        this.latestCheckinAt = latestCheckinAt;
        this.assignedAdminId = assignedAdminId;
        this.closedAt = closedAt;
    }
}
