package com.alive.backend.domain.user;

import com.alive.backend.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "user_account",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_user_account_mobile", columnNames = {"mobile"})
        })
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAccount extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mobile", nullable = false, length = 32)
    private String mobile;

    @Column(name = "mobile_masked", nullable = false, length = 32)
    private String mobileMasked;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 64)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private UserStatus status;

    @Column(name = "language_code", nullable = false, length = 16)
    private String languageCode;

    @Column(name = "timezone", nullable = false, length = 64)
    private String timezone;

    @Builder
    public UserAccount(
            String mobile,
            String mobileMasked,
            String passwordHash,
            String displayName,
            UserStatus status,
            String languageCode,
            String timezone) {
        this.mobile = mobile;
        this.mobileMasked = mobileMasked;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.status = status;
        this.languageCode = languageCode;
        this.timezone = timezone;
    }
}
