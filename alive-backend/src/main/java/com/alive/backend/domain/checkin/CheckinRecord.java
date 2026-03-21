package com.alive.backend.domain.checkin;

import com.alive.backend.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(
        name = "checkin_record",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_checkin_user_date", columnNames = {"user_id", "checkin_date"})
        })
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CheckinRecord extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "checkin_date", nullable = false)
    private LocalDate checkinDate;

    @Column(name = "checkin_time", nullable = false)
    private LocalDateTime checkinTime;

    @Column(name = "timezone", nullable = false, length = 64)
    private String timezone;

    @Column(name = "message_text", length = 500)
    private String messageText;

    @Builder
    public CheckinRecord(
            Long userId, LocalDate checkinDate, LocalDateTime checkinTime, String timezone, String messageText) {
        this.userId = userId;
        this.checkinDate = checkinDate;
        this.checkinTime = checkinTime;
        this.timezone = timezone;
        this.messageText = messageText;
    }
}
