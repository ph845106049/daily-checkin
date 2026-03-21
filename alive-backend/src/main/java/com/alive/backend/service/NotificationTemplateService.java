package com.alive.backend.service;

import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.user.UserAccount;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class NotificationTemplateService {

    private static final String SAFETY_EVENT_BUSINESS_TYPE = "SAFETY_EVENT";
    private static final String CHECKIN_REMINDER_BUSINESS_TYPE = "CHECKIN_REMINDER";
    private static final String REMINDER_TEMPLATE_PREFIX = "checkin.reminder.hour.";
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AliveProperties aliveProperties;

    public NotificationMessage render(NotificationTask task, UserAccount userAccount, SafetyEvent event) {
        String content = switch (task.getBusinessType()) {
            case SAFETY_EVENT_BUSINESS_TYPE -> buildSafetyEventMessage(task, event, userAccount);
            case CHECKIN_REMINDER_BUSINESS_TYPE -> buildReminderMessage(task, userAccount);
            default -> throw new IllegalStateException("Unsupported business type: " + task.getBusinessType());
        };
        return new NotificationMessage(task.getReceiverTarget(), task.getChannel(), content);
    }

    private String buildSafetyEventMessage(NotificationTask task, SafetyEvent event, UserAccount userAccount) {
        if (event == null) {
            throw new IllegalStateException("Safety event context is required");
        }
        String openLink = buildOpenLink(task.getAccessToken());
        String latestCheckin = event.getLatestCheckinAt() == null
                ? "-"
                : DATE_TIME_FORMATTER.format(event.getLatestCheckinAt());
        return isEnglish(task.getLocale())
                ? buildEnglishSafetyEventMessage(userAccount.getDisplayName(), event.getMissedDays(), latestCheckin, openLink)
                : buildChineseSafetyEventMessage(userAccount.getDisplayName(), event.getMissedDays(), latestCheckin, openLink);
    }

    private String buildReminderMessage(NotificationTask task, UserAccount userAccount) {
        int localHour = parseReminderHour(task.getTemplateCode());
        return isEnglish(task.getLocale())
                ? buildEnglishReminderMessage(userAccount.getDisplayName(), localHour)
                : buildChineseReminderMessage(userAccount.getDisplayName(), localHour);
    }

    private String buildOpenLink(String accessToken) {
        String baseUrl = aliveProperties.getNotification().getOpenEventBaseUrl();
        String normalizedBaseUrl = StringUtils.trimTrailingCharacter(baseUrl, '/');
        return normalizedBaseUrl + "/" + accessToken;
    }

    private boolean isEnglish(String locale) {
        return locale != null && locale.toLowerCase(Locale.ROOT).startsWith("en");
    }

    private String buildChineseSafetyEventMessage(
            String displayName, Integer missedDays, String latestCheckin, String openLink) {
        return "\u3010Alive\u3011"
                + displayName
                + " \u5df2\u8fde\u7eed "
                + missedDays
                + " \u5929\u672a\u7b7e\u5230\uff0c\u6700\u8fd1\u7b7e\u5230\u65f6\u95f4\uff1a"
                + latestCheckin
                + "\u3002\u8bf7\u5c3d\u5feb\u786e\u8ba4\u72b6\u6001\uff1a"
                + openLink;
    }

    private String buildEnglishSafetyEventMessage(
            String displayName, Integer missedDays, String latestCheckin, String openLink) {
        return "[Alive] "
                + displayName
                + " has missed check-in for "
                + missedDays
                + " day(s). Latest check-in: "
                + latestCheckin
                + ". Please review the status: "
                + openLink;
    }

    private String buildChineseReminderMessage(String displayName, int localHour) {
        return "\u3010Alive\u3011"
                + displayName
                + "\uff0c\u4f60\u5728\u672c\u5730\u65f6\u95f4 "
                + String.format("%02d:00", localHour)
                + " \u4ecd\u672a\u5b8c\u6210\u4eca\u65e5\u7b7e\u5230\uff0c\u8bf7\u5c3d\u5feb\u6253\u5f00 App \u8fdb\u884c\u7b7e\u5230\u3002";
    }

    private String buildEnglishReminderMessage(String displayName, int localHour) {
        return "[Alive] "
                + displayName
                + ", it is already "
                + String.format("%02d:00", localHour)
                + " in your local time and today's check-in is still pending. Please open the app and check in.";
    }

    private int parseReminderHour(String templateCode) {
        if (templateCode == null || !templateCode.startsWith(REMINDER_TEMPLATE_PREFIX)) {
            throw new IllegalStateException("Invalid reminder template code: " + templateCode);
        }
        return Integer.parseInt(templateCode.substring(REMINDER_TEMPLATE_PREFIX.length()));
    }
}
