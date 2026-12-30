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
        String link = buildOpenLink(task.getAccessToken());
        String name = userAccount.getDisplayName();
        int days = event.getMissedDays();
        String latest = event.getLatestCheckinAt() == null ? null : DATE_TIME_FORMATTER.format(event.getLatestCheckinAt());
        return switch (language(task)) {
            case "ja" -> "【Alive】" + name + "さんが" + days + "日間チェックインしていません。前回のチェックインは"
                    + (latest == null ? "記録されていません" : latest + "です") + "。安否をご確認ください。 " + link;
            case "en" -> "[Alive] " + name + " hasn't checked in for " + days + (days == 1 ? " day. " : " days. ")
                    + (latest == null ? "No previous check-in on record." : "Last check-in: " + latest + ".")
                    + " Please check on them. " + link;
            default -> "【Alive】" + name + " 已连续 " + days + " 天未签到。"
                    + (latest == null ? "暂无签到记录。" : "上次签到时间为 " + latest + "。")
                    + "请尽快确认是否安全。 " + link;
        };
    }

    private String buildReminderMessage(NotificationTask task, UserAccount userAccount) {
        String time = String.format(Locale.ROOT, "%02d:00", parseReminderHour(task.getTemplateCode()));
        String name = userAccount.getDisplayName();
        return switch (language(task)) {
            case "ja" -> "【Alive】" + name + "さん、現地時間" + time
                    + "時点で、本日のチェックインがまだです。アプリでチェックインしてください。";
            case "en" -> "[Alive] " + name + ", as of " + time
                    + " local time, you haven't checked in today. Please open the app to check in.";
            default -> "【Alive】" + name + "，截至当地时间 " + time + "，你今天还没有签到。请打开 App 报个平安。";
        };
    }

    private String buildOpenLink(String accessToken) {
        String baseUrl = aliveProperties.getNotification().getOpenEventBaseUrl();
        String normalizedBaseUrl = StringUtils.trimTrailingCharacter(baseUrl, '/');
        return normalizedBaseUrl + "/" + accessToken;
    }

    private String language(NotificationTask task) {
        String tag = task.getLocale();
        return tag == null ? "" : Locale.forLanguageTag(tag.replace('_', '-')).getLanguage();
    }

    private int parseReminderHour(String templateCode) {
        if (templateCode == null || !templateCode.startsWith(REMINDER_TEMPLATE_PREFIX)) {
            throw new IllegalStateException("Invalid reminder template code: " + templateCode);
        }
        int hour = Integer.parseInt(templateCode.substring(REMINDER_TEMPLATE_PREFIX.length()));
        if (hour < 0 || hour > 23) {
            throw new IllegalStateException("Invalid reminder hour: " + hour);
        }
        return hour;
    }
}
