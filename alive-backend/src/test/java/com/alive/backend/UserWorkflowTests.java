package com.alive.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alive.backend.common.BusinessException;
import com.alive.backend.common.ErrorCode;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.event.SafetyEventTriggerType;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.auth.AuthResponse;
import com.alive.backend.dto.auth.LoginRequest;
import com.alive.backend.dto.auth.RegisterRequest;
import com.alive.backend.dto.checkin.CreateCheckinRequest;
import com.alive.backend.dto.guardian.CreateGuardianRequest;
import com.alive.backend.dto.guardian.GuardianResponse;
import com.alive.backend.service.CheckinService;
import com.alive.backend.service.GuardianService;
import com.alive.backend.service.HomeService;
import com.alive.backend.service.OpenEventService;
import com.alive.backend.service.UserAccountService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UserWorkflowTests extends DatabaseTest {

    private static final String MOBILE = "13800002000";
    private static final String CONTACT = "13900002000";
    private static final String PASSWORD = "Secret123";

    @Autowired MockMvc mvc;
    @Autowired UserAccountService accounts;
    @Autowired GuardianService guardians;
    @Autowired CheckinService checkins;
    @Autowired HomeService home;
    @Autowired OpenEventService feedback;
    @Autowired UserAccountRepository users;
    @Autowired GuardianBindingRepository bindings;
    @Autowired CheckinRecordRepository records;
    @Autowired SafetyEventRepository events;
    @Autowired NotificationTaskRepository tasks;

    @BeforeEach
    void reset() {
        tasks.deleteAllInBatch();
        events.deleteAllInBatch();
        records.deleteAllInBatch();
        bindings.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    @Test
    void validatesMobileTimeZoneAndMultibytePasswordBeforeSaving() throws Exception {
        mvc.perform(post("/api/v1/app/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mobile":"bad-number","displayName":"User","password":"Secret123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_001"));
        expectError(ErrorCode.INVALID_TIMEZONE, () ->
                accounts.register(new RegisterRequest(MOBILE, PASSWORD, "User", null, "Bad/Zone")));
        expectError(ErrorCode.INVALID_REQUEST, () ->
                accounts.register(new RegisterRequest(MOBILE, "密".repeat(25), "User", null, null)));
        assertThat(users.count()).isZero();
    }

    @Test
    void disabledAccountsCannotLogIn() {
        var auth = register(MOBILE);
        var user = users.findById(auth.userId()).orElseThrow();
        user.setStatus(UserStatus.DISABLED);
        users.save(user);
        expectError(ErrorCode.INVALID_CREDENTIALS, () -> accounts.login(new LoginRequest(MOBILE, PASSWORD)));
    }

    @Test
    void acceptsOptionalCheckinBodyAndComputesHomeFromTheSameLocalDate() throws Exception {
        var auth = register(MOBILE);
        assertThat(auth.languageCode()).isEqualTo("en-US");
        mvc.perform(post("/api/v1/app/checkins").header("Authorization", "Bearer " + auth.accessToken()))
                .andExpect(status().isOk());
        var page = home.getHome(auth.userId());
        assertThat(page.checkedInToday()).isTrue();
        assertThat(page.recentCheckins()).singleElement().satisfies(record -> {
            assertThat(record.checkinDate()).isEqualTo(page.today());
            assertThat(record.messageText()).isNull();
        });
    }

    @Test
    void usesTheAccountLocalDayAndRecoversFromAStoredInvalidZone() {
        Long west = accounts.register(new RegisterRequest(MOBILE, PASSWORD, "West", null, "UTC-12:00")).userId();
        Long east = accounts.register(new RegisterRequest(CONTACT, PASSWORD, "East", null, "UTC+14:00")).userId();
        var westRecord = checkins.create(west, new CreateCheckinRequest(null));
        var eastRecord = checkins.create(east, new CreateCheckinRequest(null));
        assertThat(eastRecord.checkinDate()).isAfter(westRecord.checkinDate());
        var legacy = users.findById(west).orElseThrow();
        legacy.setTimezone("Unknown/OldZone");
        users.save(legacy);
        assertThat(home.getHome(west).timezone()).isEqualTo("Asia/Shanghai");
    }

    @Test
    void duplicateCheckinsAndRegistrationsHaveOnlyOneWinner() throws Exception {
        assertThat(race(() -> register(MOBILE), () -> register(MOBILE)))
                .containsExactlyInAnyOrder("ok", ErrorCode.USER_ALREADY_EXISTS.code());
        Long id = users.findByMobile(MOBILE).orElseThrow().getId();
        var request = new CreateCheckinRequest("safe");
        assertThat(race(() -> checkins.create(id, request), () -> checkins.create(id, request)))
                .containsExactlyInAnyOrder("ok", ErrorCode.CHECKIN_ALREADY_DONE.code());
        assertThat(records.count()).isEqualTo(1);
    }

    @Test
    void concurrentGuardianRequestsCannotExceedTheLimit() throws Exception {
        Long id = register(MOBILE).userId();
        addGuardian(id, "13900000001");
        addGuardian(id, "13900000002");
        assertThat(race(() -> addGuardian(id, "13900000003"), () -> addGuardian(id, "13900000004")))
                .containsExactlyInAnyOrder("ok", ErrorCode.GUARDIAN_LIMIT_REACHED.code());
        assertThat(guardians.listCurrent(id)).hasSize(3);
    }

    @Test
    void guardianBindingMustBelongToUserAndCannotBeReactivated() {
        Long id = register(MOBILE).userId();
        Long other = register("13800002001").userId();
        expectError(ErrorCode.GUARDIAN_SELF_BINDING, () -> addGuardian(id, MOBILE));
        Long guardianId = addGuardian(id, CONTACT).id();
        expectError(ErrorCode.GUARDIAN_ALREADY_EXISTS, () -> addGuardian(id, "+" + CONTACT));
        expectError(ErrorCode.GUARDIAN_NOT_FOUND, () -> guardians.confirm(other, guardianId));
        expectError(ErrorCode.GUARDIAN_NOT_FOUND, () -> guardians.delete(other, guardianId));
        var bound = guardians.confirm(id, guardianId);
        assertThat(guardians.confirm(id, guardianId)).isEqualTo(bound);
        assertThat(home.getHome(id).guardianCount()).isOne();
        guardians.delete(id, guardianId);
        guardians.delete(id, guardianId);
        expectError(ErrorCode.GUARDIAN_UNBOUND, () -> guardians.confirm(id, guardianId));
        assertThat(home.getHome(id).guardians()).isEmpty();
    }

    @Test
    void unbindingCancelsPendingMessagesAndPermanentlyRevokesOnlyThisUsersLinks() {
        Long id = register(MOBILE).userId();
        Long other = register("13800002001").userId();
        Long guardianId = bind(id);
        bind(other);
        var pending = notification(id, null);
        var sent = notification(id, LocalDateTime.now());
        var unrelated = notification(other, LocalDateTime.now());
        assertThat(feedback.getEvent(sent.getAccessToken()).eventId()).isEqualTo(sent.getBusinessId());
        guardians.delete(id, guardianId);
        bind(id);
        expectError(ErrorCode.NOTIFICATION_NOT_FOUND, () -> feedback.getEvent(sent.getAccessToken()));
        expectError(ErrorCode.NOTIFICATION_NOT_FOUND, () -> feedback.markUnreachable(pending.getAccessToken()));
        assertThat(tasks.findById(pending.getId()).orElseThrow().getSendStatus())
                .isEqualTo(NotificationSendStatus.CANCELLED);
        assertThat(tasks.findAllByBusinessTypeAndBusinessIdOrderByCreatedAtDesc("SAFETY_EVENT", pending.getBusinessId()))
                .filteredOn(task -> task.getReceiverType().equals("ADMIN"))
                .singleElement().satisfies(task -> assertThat(task.getSendStatus()).isEqualTo(NotificationSendStatus.PENDING));
        assertThat(tasks.findById(sent.getId()).orElseThrow().getSendStatus()).isEqualTo(NotificationSendStatus.SENT);
        assertThat(feedback.confirmSafe(unrelated.getAccessToken()).actionApplied()).isTrue();
    }

    @Test
    void openingAndFeedbackRecordPerRecipientProgressWithoutOverwritingOnRetries() {
        Long id = register(MOBILE).userId();
        bind(id);
        var task = notification(id, LocalDateTime.now());
        String token = task.getAccessToken();
        feedback.getEvent(token);
        LocalDateTime firstView = tasks.findById(task.getId()).orElseThrow().getFirstViewedAt();
        assertThat(firstView).isNotNull();
        assertThat(feedback.markUnreachable(token).actionApplied()).isTrue();
        var reported = tasks.findById(task.getId()).orElseThrow();
        assertThat(reported.getFeedbackStatus()).isEqualTo("UNREACHABLE");
        assertThat(reported.getFeedbackAt()).isNotNull();
        assertThat(feedback.markUnreachable(token).actionApplied()).isFalse();
        assertThat(tasks.findById(task.getId()).orElseThrow().getFeedbackAt()).isEqualTo(reported.getFeedbackAt());
        assertThat(feedback.confirmSafe(token).actionApplied()).isTrue();
        assertThat(feedback.markUnreachable(token).actionApplied()).isFalse();
        var resolved = tasks.findById(task.getId()).orElseThrow();
        assertThat(resolved.getFirstViewedAt()).isEqualTo(firstView);
        assertThat(resolved.getFeedbackStatus()).isEqualTo("SAFE_CONFIRMED");
        assertThat(resolved.getFeedbackAt()).isAfterOrEqualTo(reported.getFeedbackAt());
    }

    @Test
    void expiredLinksCannotReadOrChangeEvents() {
        Long id = register(MOBILE).userId();
        bind(id);
        var old = notification(id, LocalDateTime.now().minusDays(8));
        expectError(ErrorCode.NOTIFICATION_NOT_FOUND, () -> feedback.getEvent(old.getAccessToken()));
        expectError(ErrorCode.NOTIFICATION_NOT_FOUND, () -> feedback.confirmSafe(old.getAccessToken()));
    }

    @Test
    void simultaneousUnreachableFeedbackNeverReopensACheckedInEvent() throws Exception {
        Long id = register(MOBILE).userId();
        bind(id);
        var task = notification(id, LocalDateTime.now());
        assertThat(race(
                () -> feedback.markUnreachable(task.getAccessToken()),
                () -> checkins.create(id, new CreateCheckinRequest("safe")))).containsExactly("ok", "ok");
        SafetyEvent event = events.findById(task.getBusinessId()).orElseThrow();
        assertThat(event.getStatus()).isEqualTo(SafetyEventStatus.SAFE_CONFIRMED);
        assertThat(event.getClosedAt()).isNotNull();
        assertThat(feedback.markUnreachable(task.getAccessToken()).actionApplied()).isFalse();
        assertThat(feedback.getEvent(task.getAccessToken()).recentCheckins()).isEmpty();
    }

    private AuthResponse register(String mobile) {
        return accounts.register(new RegisterRequest(mobile, PASSWORD, "User", "en-us", "Asia/Shanghai"));
    }

    private GuardianResponse addGuardian(Long id, String mobile) {
        return guardians.create(id, new CreateGuardianRequest("Alex", "FRIEND", mobile));
    }

    private Long bind(Long id) {
        return guardians.confirm(id, addGuardian(id, CONTACT).id()).id();
    }

    private NotificationTask notification(Long id, LocalDateTime sentAt) {
        var event = events.save(SafetyEvent.builder()
                .userId(id).eventDate(LocalDate.now().minusDays(2)).missedDays(3)
                .triggerType(SafetyEventTriggerType.MISSED_CHECKIN_THRESHOLD)
                .status(SafetyEventStatus.NOTIFIED).build());
        return tasks.save(NotificationTask.builder()
                .businessType("SAFETY_EVENT").businessId(event.getId())
                .receiverType("GUARDIAN").receiverTarget(CONTACT)
                .templateCode("safety.missed.checkin").locale("en-US").channel("SMS")
                .accessToken(UUID.randomUUID().toString()).retryCount(0).sentAt(sentAt)
                .sendStatus(sentAt == null ? NotificationSendStatus.PENDING : NotificationSendStatus.SENT)
                .build());
    }

    private void expectError(ErrorCode error, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(
                BusinessException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(error));
    }

    private List<String> race(Runnable left, Runnable right) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = pool.submit(runTogether(left, barrier));
            var second = pool.submit(runTogether(right, barrier));
            return List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }
    }

    private Callable<String> runTogether(Runnable action, CyclicBarrier barrier) {
        return () -> {
            barrier.await(5, TimeUnit.SECONDS);
            try {
                action.run();
                return "ok";
            } catch (BusinessException ex) {
                return ex.getErrorCode().code();
            }
        };
    }
}
