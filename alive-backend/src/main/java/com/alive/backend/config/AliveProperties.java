package com.alive.backend.config;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "alive")
public class AliveProperties {

    private Guardian guardian = new Guardian();
    private Alert alert = new Alert();
    private Reminder reminder = new Reminder();
    private Jobs jobs = new Jobs();
    private Notification notification = new Notification();
    private Security security = new Security();
    private List<String> supportedLanguages = new ArrayList<>(List.of("zh-CN", "en-US"));

    public boolean supportsLanguage(String languageCode) {
        if (languageCode == null || languageCode.isBlank()) {
            return false;
        }
        return supportedLanguages.stream().anyMatch(languageCode::equalsIgnoreCase);
    }

    @Getter
    @Setter
    public static class Guardian {
        private int maxBindings = 3;
    }

    @Getter
    @Setter
    public static class Alert {
        private int thresholdDays = 3;
        private String adminReceiver = "SYSTEM_ADMIN";
    }

    @Getter
    @Setter
    public static class Reminder {
        private List<Integer> hours = new ArrayList<>(List.of(10, 20));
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
        private String openEventBaseUrl = "http://localhost:8080/api/v1/open/events";
        private int dispatchBatchSize = 50;
        private int maxRetries = 3;
    }

    @Getter
    @Setter
    public static class Security {
        private String jwtSecret = "alive-backend-dev-secret-key-change-me-2026-03-20";
        private long adminTokenExpireMinutes = 720;
        private String bootstrapAdminUsername = "admin";
        private String bootstrapAdminPassword = "Admin123!";
        private String bootstrapAdminDisplayName = "System Admin";
    }
}
