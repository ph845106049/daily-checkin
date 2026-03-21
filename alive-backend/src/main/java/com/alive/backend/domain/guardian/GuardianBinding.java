package com.alive.backend.domain.guardian;

import com.alive.backend.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "guardian_binding")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GuardianBinding extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "guardian_name", nullable = false, length = 64)
    private String guardianName;

    @Column(name = "relation_type", nullable = false, length = 32)
    private String relationType;

    @Column(name = "mobile", nullable = false, length = 32)
    private String mobile;

    @Column(name = "mobile_masked", nullable = false, length = 32)
    private String mobileMasked;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private GuardianBindingStatus status;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Builder
    public GuardianBinding(
            Long userId,
            String guardianName,
            String relationType,
            String mobile,
            String mobileMasked,
            GuardianBindingStatus status,
            LocalDateTime verifiedAt) {
        this.userId = userId;
        this.guardianName = guardianName;
        this.relationType = relationType;
        this.mobile = mobile;
        this.mobileMasked = mobileMasked;
        this.status = status;
        this.verifiedAt = verifiedAt;
    }
}
