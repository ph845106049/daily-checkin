package com.alive.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alive.backend.DatabaseTest;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.job.NotificationDispatchResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class JobIntegrationTests extends DatabaseTest {

    private static final String SHANGHAI = "Asia/Shanghai";
    private static final LocalDate TODAY = LocalDate.of(2025, 1, 2);

    @Autowired private UserAccountRepository users;
    @Autowired private CheckinRecordRepository checkins;
    @Autowired private SafetyEventRepository events;
    @Autowired private GuardianBindingRepository bindings;
    @Autowired private GuardianService guardians;
    @Autowired private NotificationTaskRepository tasks;
    @Autowired private CheckinReminderService reminders;
    @Autowired private AlertService alerts;
    @Autowired private NotificationDispatchService dispatcher;
    @Autowired private AliveProperties settings;
    @Autowired private ObjectMapper mapper;
    @MockitoBean private Clock clock;
    @MockitoBean private NotificationSender sender;

    @BeforeEach
    void prepare() {
        tasks.deleteAllInBatch();
        events.deleteAllInBatch();
        checkins.deleteAllInBatch();
        bindings.deleteAllInBatch();
        users.deleteAllInBatch();
        settings.getReminder().setHours(List.of(10, 20));
        when(clock.getZone()).thenReturn(ZoneId.systemDefault());
        when(clock.withZone(any())).thenAnswer(call -> Clock.fixed(clock.instant(), call.getArgument(0)));
        when(clock.instant()).thenReturn(Instant.parse("2025-01-02T02:15:00Z"));
    }

    @Test
    void cursorContinuesPastAnUnmatchedPageAndRespectsLocalDays() throws Exception {
        for (int i = 0; i < ActiveUserScan.BATCH_SIZE; i++) {
            createUser("utc-" + i, "UTC");
        }
        var checked = createUser("checked", SHANGHAI);
        var pending = createUser("pending", "Invalid/Legacy");
        checkin(checked, TODAY);
        checkin(pending, TODAY.minusDays(1));

        var result = reminders.runReminderScan();
        assertThat(result.scannedUsers()).isEqualTo(ActiveUserScan.BATCH_SIZE + 2);
        assertThat(result.matchedUsers()).isEqualTo(2);
        assertThat(result.createdTasks()).isOne();
        var task = tasks.findAll().getFirst();
        assertThat(task.getBusinessId()).isEqualTo(pending.getId());
        assertThat(task.getReminderDate()).isEqualTo(TODAY);
        assertThat(mapper.readTree(task.getTemplateParams()).path("displayName").asText()).isEqualTo(pending.getDisplayName());
    }

    @Test
    void repeatedDstHourProducesOneReminderButTheNextDayIsIndependent() {
        settings.getReminder().setHours(List.of(1));
        createUser("dst", "America/New_York");
        when(clock.instant()).thenReturn(Instant.parse("2025-11-02T05:30:00Z"));
        assertThat(reminders.runReminderScan().createdTasks()).isOne();
        when(clock.instant()).thenReturn(Instant.parse("2025-11-02T06:30:00Z"));
        assertThat(reminders.runReminderScan().createdTasks()).isZero();
        when(clock.instant()).thenReturn(Instant.parse("2025-11-03T06:30:00Z"));
        assertThat(reminders.runReminderScan().createdTasks()).isOne();
    }

    @Test
    void overlappingScansAndDispatchersOnlyProduceOneDelivery() throws Exception {
        createUser("remind", SHANGHAI);
        assertThat(runTogether(() -> reminders.runReminderScan().createdTasks())).isOne();
        assertThat(tasks.count()).isOne();
        when(sender.send(any(), any())).thenReturn(new NotificationSendResult("ok"));
        assertThat(runTogether(() -> dispatcher.runPendingDispatch().sentTasks())).isOne();
        verify(sender).send(any(), any());
        assertThat(tasks.findAll().getFirst().getSendStatus()).isEqualTo(NotificationSendStatus.SENT);
    }

    @Test
    void overlappingAlertScansRespectLatestCheckinAndDoNotReopenToday() throws Exception {
        var user = createUser("alert", SHANGHAI);
        checkin(user, TODAY.minusDays(7));
        checkin(user, TODAY.minusDays(3));
        assertThat(runTogether(() -> alerts.runMissedCheckinScan().createdEvents())).isOne();
        assertThat(events.count()).isOne();
        assertThat(tasks.count()).isOne();
        var event = events.findAll().getFirst();
        assertThat(event.getMissedDays()).isEqualTo(3);
        event.setStatus(SafetyEventStatus.CLOSED);
        events.save(event);
        assertThat(alerts.runMissedCheckinScan().createdEvents()).isZero();
        assertThat(dispatcher.runPendingDispatch()).isEqualTo(new NotificationDispatchResponse(1, 0, 0, 1));
        assertThat(tasks.findAll().getFirst().getAccessToken()).isNull();
        verify(sender, never()).send(any(), any());
    }

    @Test
    void checkinAfterEnqueueAndPreviousDayRemindersAreCancelled() {
        var user = createUser("today", SHANGHAI);
        createUser("yesterday", SHANGHAI);
        assertThat(reminders.runReminderScan().createdTasks()).isEqualTo(2);
        checkin(user, TODAY);
        var old = tasks.findAll().stream().filter(task -> !task.getBusinessId().equals(user.getId())).findFirst().orElseThrow();
        old.setReminderDate(TODAY.minusDays(1));
        tasks.save(old);
        assertThat(dispatcher.runPendingDispatch()).isEqualTo(new NotificationDispatchResponse(2, 0, 0, 2));
        assertThat(dispatcher.runPendingDispatch().scannedTasks()).isZero();
        verify(sender, never()).send(any(), any());
    }

    @Test
    void unbindingOnlyReassignsUndeliveredAlertsWithoutRemainingRecipients() {
        var user = createUser("owner", SHANGHAI);
        checkin(user, TODAY.minusDays(3));
        var first = bind(user, "first");
        var second = bind(user, "second");
        assertThat(alerts.runMissedCheckinScan().notificationTasks()).isEqualTo(2);
        guardians.delete(user.getId(), first.getId());
        assertThat(tasks.count()).isEqualTo(2);

        var replacement = bind(user, "replacement");
        guardians.delete(user.getId(), second.getId());
        assertThat(tasks.count()).isEqualTo(3);
        var pending = tasks.findAll().stream().filter(t -> t.getSendStatus() == NotificationSendStatus.PENDING).toList();
        assertThat(pending).singleElement().satisfies(task -> {
            assertThat(task.getReceiverType()).isEqualTo("GUARDIAN");
            assertThat(task.getReceiverTarget()).isEqualTo(replacement.getMobile());
        });

        when(sender.send(any(), any())).thenReturn(new NotificationSendResult("ok"));
        assertThat(dispatcher.runPendingDispatch().sentTasks()).isOne();
        guardians.delete(user.getId(), replacement.getId());
        assertThat(tasks.count()).isEqualTo(3);
        assertThat(dispatcher.runPendingDispatch().scannedTasks()).isZero();
    }

    private GuardianBinding bind(UserAccount user, String mobile) {
        return bindings.save(GuardianBinding.builder()
                .userId(user.getId())
                .guardianName("Guardian")
                .relationType("Friend")
                .mobile(mobile)
                .mobileMasked("masked")
                .status(GuardianBindingStatus.BOUND)
                .build());
    }

    @Test
    void providerErrorsAreIsolatedRedactedAndBounded() {
        createUser("first", SHANGHAI);
        createUser("second", SHANGHAI);
        reminders.runReminderScan();
        var error = new IllegalArgumentException("private phone and token");
        when(sender.send(any(), any())).thenThrow(error).thenReturn(new NotificationSendResult("ok")).thenThrow(error);
        assertThat(dispatcher.runPendingDispatch()).isEqualTo(new NotificationDispatchResponse(2, 1, 1, 0));
        for (int i = 1; i < settings.getNotification().getMaxRetries(); i++) {
            assertThat(dispatcher.runPendingDispatch().failedTasks()).isOne();
        }
        assertThat(dispatcher.runPendingDispatch().scannedTasks()).isZero();
        var failed = tasks.findAll().stream().filter(task -> task.getSendStatus() == NotificationSendStatus.FAILED)
                .findFirst().orElseThrow();
        assertThat(failed.getRetryCount()).isEqualTo(settings.getNotification().getMaxRetries());
        assertThat(failed.getFailureReason()).contains("IllegalArgumentException").doesNotContain("private");
    }

    @ParameterizedTest
    @CsvSource({
            "zh-CN, 今天还没有签到, 连续 3 天未签到",
            "ja-JP, アプリでチェックイン, 3日間チェックインしていません",
            "en-US, Please open the app, hasn't checked in for 3 days"
    })
    void dispatchesRemindersAndSafetyAlertsInTheAccountLanguage(
            String language, String reminderText, String alertText) {
        var user = createUser("localized", SHANGHAI);
        user.setLanguageCode(language);
        users.save(user);
        checkin(user, TODAY.minusDays(3));
        assertThat(reminders.runReminderScan().createdTasks()).isOne();
        assertThat(alerts.runMissedCheckinScan().notificationTasks()).isOne();
        when(sender.send(any(), any())).thenReturn(new NotificationSendResult("ok"));
        assertThat(dispatcher.runPendingDispatch().sentTasks()).isEqualTo(2);
        var messages = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(sender, times(2)).send(any(), messages.capture());
        assertThat(messages.getAllValues()).extracting(NotificationMessage::content)
                .anySatisfy(text -> assertThat(text).contains(user.getDisplayName(), "10:00", reminderText))
                .anySatisfy(text -> assertThat(text).contains(user.getDisplayName(), alertText,
                        "2024-12-30 09:00", settings.getNotification().getOpenEventBaseUrl() + "/"));
    }

    private int runTogether(Callable<Integer> action) throws Exception {
        var start = new CyclicBarrier(2);
        Callable<Integer> worker = () -> {
            start.await(5, TimeUnit.SECONDS);
            return action.call();
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(worker);
            var second = executor.submit(worker);
            return first.get(10, TimeUnit.SECONDS) + second.get(10, TimeUnit.SECONDS);
        }
    }

    private UserAccount createUser(String mobile, String zone) {
        return users.save(UserAccount.builder()
                .mobile(mobile)
                .mobileMasked("masked")
                .passwordHash("test")
                .displayName("Quoted \"name\" \\ test")
                .status(UserStatus.ACTIVE)
                .languageCode("zh-CN")
                .timezone(zone)
                .build());
    }

    private void checkin(UserAccount user, LocalDate date) {
        checkins.save(CheckinRecord.builder()
                .userId(user.getId())
                .checkinDate(date)
                .checkinTime(date.atTime(9, 0))
                .timezone(user.getTimezone())
                .build());
    }
}
