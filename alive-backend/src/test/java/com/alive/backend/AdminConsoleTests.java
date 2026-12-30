package com.alive.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alive.backend.domain.admin.AdminUserRepository;
import com.alive.backend.domain.admin.AdminUserStatus;
import com.alive.backend.domain.event.AdminEventQueryRepository;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.event.SafetyEventStatus;
import com.alive.backend.domain.event.SafetyEventTriggerType;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import com.alive.backend.domain.user.UserStatus;
import com.alive.backend.dto.admin.AdminEventStats.Day;
import com.alive.backend.service.AdminTokenService;
import com.alive.backend.service.UserTokenService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminConsoleTests extends DatabaseTest {

    @Autowired MockMvc mvc;
    @Autowired AdminUserRepository admins;
    @Autowired UserAccountRepository users;
    @Autowired SafetyEventRepository events;
    @Autowired NotificationTaskRepository tasks;
    @Autowired Clock clock;
    @Autowired AdminEventQueryRepository queries;
    @Autowired UserTokenService userTokens;
    @Autowired AdminTokenService adminTokens;
    @Autowired JdbcClient jdbc;
    private String auth;
    private UserAccount user;

    @BeforeEach
    void setUp() {
        jdbc.sql("delete from notification_task").update();
        jdbc.sql("delete from safety_event").update();
        auth = "Bearer " + adminTokens.generateToken(admins.findByUsername("admin").orElseThrow());
        user = users.saveAndFlush(UserAccount.builder()
                .mobile("13800009999").mobileMasked("138****9999").displayName("Case_100%")
                .status(UserStatus.ACTIVE).timezone("Asia/Shanghai").languageCode("zh-CN")
                .passwordHash("unused").build());
    }

    @Test
    void searchAndStatsRespectFiltersAndStableOrder() throws Exception {
        assertThat(queries.stats().total()).isZero();
        addEvent(SafetyEventStatus.CLOSED);
        var unreachable = addEvent(SafetyEventStatus.UNREACHABLE);
        addEvent(SafetyEventStatus.SAFE_CONFIRMED);
        addEvent(SafetyEventStatus.NOTIFIED);
        mvc.perform(get("/api/v1/admin/events/page").header("Authorization", auth)
                        .param("page", "2").param("size", "1").param("status", "ACTIVE")
                        .param("keyword", " case_100% "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].eventId").value(unreachable.getId()))
                .andExpect(jsonPath("$.data.items[0].guardianCount").value(0))
                .andExpect(jsonPath("$.data.items[0].mobileMasked").value("138****9999"));
        assertThat(queries.search(1, 5, "", "C%").total()).isZero();
        assertThat(queries.search(1, 5, "", "9999").total()).isEqualTo(4);
        assertThat(queries.search(1, 5, "", "13800009999").total()).isZero();
        assertThat(queries.search(1, 5, "", user.getId().toString()).total()).isEqualTo(4);
        assertThat(queries.search(999, 1, "", "").items()).isEmpty();
        assertThat(queries.search(1, 5, "UNREACHABLE", "").items().getFirst().latestCheckinAt())
                .isEqualTo(unreachable.getLatestCheckinAt());
        mvc.perform(get("/api/v1/admin/events/stats").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(4))
                .andExpect(jsonPath("$.data.active").value(2)).andExpect(jsonPath("$.data.unreachable").value(1))
                .andExpect(jsonPath("$.data.closed").value(1)).andExpect(jsonPath("$.data.safeConfirmed").value(1));
    }

    @Test
    void statsIncludeSevenOrderedEventDatesAndOnlyFailedAlertNotifications() throws Exception {
        LocalDate today = LocalDate.now(clock);
        var empty = queries.stats();
        assertThat(empty.failedNotifications()).isZero();
        assertThat(empty.trend()).containsExactlyElementsOf(today.minusDays(6).datesUntil(today.plusDays(1))
                .map(date -> new Day(date, 0L, 0L)).toList());

        addEvent(SafetyEventStatus.TRIGGERED, today.minusDays(7));
        addEvent(SafetyEventStatus.UNREACHABLE, today.minusDays(6));
        addEvent(SafetyEventStatus.SAFE_CONFIRMED, today.minusDays(6));
        addEvent(SafetyEventStatus.CLOSED, today.minusDays(1));
        var current = addEvent(SafetyEventStatus.PENDING_TRIGGER, today);
        addEvent(SafetyEventStatus.NOTIFIED, today);
        addEvent(SafetyEventStatus.NOTIFIED, today.plusDays(1));
        addNotification("SAFETY_EVENT", current.getId(), NotificationSendStatus.FAILED);
        addNotification("SAFETY_EVENT", current.getId(), NotificationSendStatus.SENT);
        addNotification("CHECKIN_REMINDER", user.getId(), NotificationSendStatus.FAILED);

        mvc.perform(get("/api/v1/admin/events/stats").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(7))
                .andExpect(jsonPath("$.data.notifications").value(2))
                .andExpect(jsonPath("$.data.failedNotifications").value(1))
                .andExpect(jsonPath("$.data.trend.length()").value(7))
                .andExpect(jsonPath("$.data.trend[0].date").value(today.minusDays(6).toString()))
                .andExpect(jsonPath("$.data.trend[0].total").value(2))
                .andExpect(jsonPath("$.data.trend[0].active").value(1))
                .andExpect(jsonPath("$.data.trend[1].total").value(0))
                .andExpect(jsonPath("$.data.trend[5].total").value(1))
                .andExpect(jsonPath("$.data.trend[5].active").value(0))
                .andExpect(jsonPath("$.data.trend[6].date").value(today.toString()))
                .andExpect(jsonPath("$.data.trend[6].total").value(2))
                .andExpect(jsonPath("$.data.trend[6].active").value(2));
    }

    @Test
    void closingDoesNotOverwriteASafetyConfirmation() throws Exception {
        var event = addEvent(SafetyEventStatus.SAFE_CONFIRMED);
        mvc.perform(post("/api/v1/admin/events/{id}/close", event.getId()).header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SAFE_CONFIRMED"))
                .andExpect(jsonPath("$.data.assignedAdminId").doesNotExist());
    }

    @Test
    void invalidInputReturnsBadRequestWithoutLeakingInternals() throws Exception {
        for (String query : new String[]{"size=101", "page=0", "status=BAD", "page=invalid"}) {
            mvc.perform(get("/api/v1/admin/events/page?" + query).header("Authorization", auth))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("COMMON_001"));
        }
        mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Invalid request"));
    }

    @Test
    void tokensAreRoleScopedAndStopWorkingWhenAccountsAreDisabled() throws Exception {
        String appAuth = "Bearer " + userTokens.generateToken(user);
        mvc.perform(get("/api/v1/admin/events").header("Authorization", appAuth)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/app/home").header("Authorization", auth)).andExpect(status().isUnauthorized());
        user.setStatus(UserStatus.DISABLED);
        admins.findByUsername("admin").orElseThrow().setStatus(AdminUserStatus.DISABLED);
        admins.flush();
        mvc.perform(get("/api/v1/app/home").header("Authorization", appAuth)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/events").header("Authorization", auth)).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/h2-console/")).andExpect(status().isUnauthorized());
    }

    private SafetyEvent addEvent(SafetyEventStatus status) {
        return addEvent(status, LocalDate.of(2026, 3, 20));
    }

    private SafetyEvent addEvent(SafetyEventStatus status, LocalDate date) {
        return events.saveAndFlush(SafetyEvent.builder().userId(user.getId()).eventDate(date)
                .missedDays(4).triggerType(SafetyEventTriggerType.MISSED_CHECKIN_THRESHOLD).status(status)
                .latestCheckinAt(LocalDateTime.of(2026, 3, 16, 19, 35)).build());
    }

    private void addNotification(String type, Long businessId, NotificationSendStatus status) {
        tasks.saveAndFlush(NotificationTask.builder().businessType(type).businessId(businessId)
                .receiverType("ADMIN").receiverTarget("SYSTEM_ADMIN").channel("SMS").locale("en-US")
                .templateCode("test").retryCount(0).sendStatus(status).build());
    }
}
