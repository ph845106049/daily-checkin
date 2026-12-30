package com.alive.backend.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "alive")
public class AliveProperties {

    @Valid
    private Guardian guardian = new Guardian();
    @Valid
    private Alert alert = new Alert();
    @Valid
    private Reminder reminder = new Reminder();
    private Jobs jobs = new Jobs();
    @Valid
    private Notification notification = new Notification();
    @Valid
    private Security security = new Security();
    private List<String> supportedLanguages = new ArrayList<>(List.of("zh-CN", "ja-JP", "en-US"));

    @Getter
    @Setter
    public static class Guardian {
        @Positive
        private int maxBindings = 3;
    }

    @Getter
    @Setter
    public static class Alert {
        @Positive
        private int thresholdDays = 3;
        private String adminReceiver = "SYSTEM_ADMIN";
    }

    @Getter
    @Setter
    public static class Reminder {
        @NotEmpty
        private List<@NotNull @Min(0) @Max(23) Integer> hours = new ArrayList<>(List.of(10, 20));
    }

    @Getter
    @Setter
    public static class Jobs {
        private String checkinReminderScanCron = "0 */10 * * * *";
        private String missedCheckinScanCron = "0 0 21 * * *";
        private String notificationDispatchCron = "0 */5 * * * *";
    }

    @Getter
    @Setter
    public static class Notification {
        private String provider = "LOG";
        private String openEventBaseUrl = "http://127.0.0.1:8080/feedback/index.html#";
        @Positive
        private int dispatchBatchSize = 50;
        @Positive
        private int maxRetries = 3;
        @Positive
        private long openEventTtlHours = 168;
    }

    @Getter
    @Setter
    public static class Security {
        @NotBlank
        @Size(min = 32)
        private String jwtSecret;
        @Positive
        private long adminTokenExpireMinutes = 720;
        @NotBlank
        @Size(max = 64)
        private String bootstrapAdminUsername = "admin";
        private String bootstrapAdminPassword;
        private String bootstrapAdminDisplayName = "System Admin";
    }
}
