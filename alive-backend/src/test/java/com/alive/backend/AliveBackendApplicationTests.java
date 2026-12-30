package com.alive.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.alive.backend.common.MaskingUtils;
import com.alive.backend.config.AliveProperties;
import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.domain.event.SafetyEvent;
import com.alive.backend.domain.event.SafetyEventRepository;
import com.alive.backend.domain.guardian.GuardianBinding;
import com.alive.backend.domain.guardian.GuardianBindingRepository;
import com.alive.backend.domain.guardian.GuardianBindingStatus;
import com.alive.backend.domain.notification.NotificationSendStatus;
import com.alive.backend.domain.notification.NotificationTask;
import com.alive.backend.domain.notification.NotificationTaskRepository;
import com.alive.backend.domain.user.UserAccount;
import com.alive.backend.domain.user.UserAccountRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AliveBackendApplicationTests extends DatabaseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private GuardianBindingRepository guardianBindingRepository;

    @Autowired
    private CheckinRecordRepository checkinRecordRepository;

    @Autowired
    private SafetyEventRepository safetyEventRepository;

    @Autowired
    private NotificationTaskRepository notificationTaskRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AliveProperties aliveProperties;

    @Autowired
    private Clock clock;

    @BeforeEach
    void setUp() {
        notificationTaskRepository.deleteAll();
        safetyEventRepository.deleteAll();
        checkinRecordRepository.deleteAll();
        guardianBindingRepository.deleteAll();
        userAccountRepository.deleteAll();
        aliveProperties.getReminder().setHours(new ArrayList<>(List.of(10, 20)));
    }

    @Test
    void shouldReturnAppHealth() throws Exception {
        mockMvc.perform(get("/api/v1/app/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.status").value("UP"));
    }

    @Test
    void shouldRegisterUserAndLoadHome() throws Exception {
        String payload = """
                {
                  "mobile": "13800138000",
                  "password": "Secret123",
                  "displayName": "Alive Demo",
                  "languageCode": "zh-CN",
                  "timezone": "Asia/Shanghai"
                }
                """;

        String responseBody = mockMvc.perform(post("/api/v1/app/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").isNumber())
                .andExpect(jsonPath("$.data.displayName").value("Alive Demo"))
                .andExpect(jsonPath("$.data.accessToken").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode data = objectMapper.readTree(responseBody).path("data");
        long userId = data.path("userId").asLong();
        String accessToken = data.path("accessToken").asText();

        mockMvc.perform(get("/api/v1/app/home")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(userId))
                .andExpect(jsonPath("$.data.checkedInToday").value(false));
    }

    @Test
    void shouldScanMissedCheckinsAndExposeAdminApis() throws Exception {
        String payload = """
                {
                  "mobile": "13800138001",
                  "password": "Secret123",
                  "displayName": "Guardian Target",
                  "languageCode": "zh-CN",
                  "timezone": "Asia/Shanghai"
                }
                """;

        mockMvc.perform(post("/api/v1/app/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        UserAccount userAccount = userAccountRepository.findByMobile("13800138001").orElseThrow();
        checkinRecordRepository.save(CheckinRecord.builder()
                .userId(userAccount.getId())
                .checkinDate(LocalDate.now().minusDays(4))
                .checkinTime(LocalDateTime.now().minusDays(4))
                .timezone("Asia/Shanghai")
                .messageText("old checkin")
                .build());

        String adminToken = adminAccessToken();

        mockMvc.perform(post("/api/v1/admin/jobs/missed-checkin-scan")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdEvents").value(1))
                .andExpect(jsonPath("$.data.notificationTasks").value(1));
        Long eventId = safetyEventRepository.findAll().stream().findFirst().orElseThrow().getId();

        mockMvc.perform(get("/api/v1/admin/events")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value(userAccount.getId()))
                .andExpect(jsonPath("$.data[0].status").value("NOTIFIED"))
                .andExpect(jsonPath("$.data[0].notificationCount").value(1));

        mockMvc.perform(get("/api/v1/admin/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventId").value(eventId))
                .andExpect(jsonPath("$.data.notifications[0].receiverType").value("ADMIN"));

        mockMvc.perform(post("/api/v1/admin/events/" + eventId + "/close")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    void shouldRejectAdminApiWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/admin/events"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ADMIN_401"));
    }

    @Test
    void shouldRejectAppApiWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/app/home"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_401"));
    }

    @Test
    void shouldExposeOpenEventAndAllowSafeConfirm() throws Exception {
        registerUser("13800138002", "Guardian Flow");

        UserAccount userAccount = userAccountRepository.findByMobile("13800138002").orElseThrow();
        guardianBindingRepository.save(GuardianBinding.builder()
                .userId(userAccount.getId())
                .guardianName("Sister Lin")
                .relationType("SISTER")
                .mobile("13900139000")
                .mobileMasked(MaskingUtils.maskMobile("13900139000"))
                .status(GuardianBindingStatus.BOUND)
                .verifiedAt(LocalDateTime.now())
                .build());
        createOverdueCheckin(userAccount);

        mockMvc.perform(post("/api/v1/admin/jobs/missed-checkin-scan")
                        .header("Authorization", "Bearer " + adminAccessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdEvents").value(1))
                .andExpect(jsonPath("$.data.notificationTasks").value(1));

        NotificationTask notificationTask = notificationTaskRepository.findAll().stream().findFirst().orElseThrow();
        String accessToken = notificationTask.getAccessToken();

        mockMvc.perform(get("/api/v1/open/events/" + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receiverType").value("GUARDIAN"))
                .andExpect(jsonPath("$.data.receiverName").value("Sister Lin (SISTER)"))
                .andExpect(jsonPath("$.data.status").value("NOTIFIED"));

        mockMvc.perform(post("/api/v1/open/events/" + accessToken + "/safe-confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SAFE_CONFIRMED"))
                .andExpect(jsonPath("$.data.actionApplied").value(true));

        SafetyEvent event = safetyEventRepository.findAll().stream().findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(event.getStatus().name()).isEqualTo("SAFE_CONFIRMED");
        org.assertj.core.api.Assertions.assertThat(event.getClosedAt()).isNotNull();
    }

    @Test
    void shouldExposeOpenEventAndAllowMarkUnreachable() throws Exception {
        registerUser("13800138003", "Unreachable Flow");

        UserAccount userAccount = userAccountRepository.findByMobile("13800138003").orElseThrow();
        guardianBindingRepository.save(GuardianBinding.builder()
                .userId(userAccount.getId())
                .guardianName("Brother Wu")
                .relationType("BROTHER")
                .mobile("13900139001")
                .mobileMasked(MaskingUtils.maskMobile("13900139001"))
                .status(GuardianBindingStatus.BOUND)
                .verifiedAt(LocalDateTime.now())
                .build());
        createOverdueCheckin(userAccount);

        mockMvc.perform(post("/api/v1/admin/jobs/missed-checkin-scan")
                        .header("Authorization", "Bearer " + adminAccessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdEvents").value(1))
                .andExpect(jsonPath("$.data.notificationTasks").value(1));

        NotificationTask notificationTask = notificationTaskRepository.findAll().stream().findFirst().orElseThrow();
        String accessToken = notificationTask.getAccessToken();

        mockMvc.perform(post("/api/v1/open/events/" + accessToken + "/unreachable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNREACHABLE"))
                .andExpect(jsonPath("$.data.actionApplied").value(true));

        mockMvc.perform(post("/api/v1/open/events/" + accessToken + "/unreachable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNREACHABLE"))
                .andExpect(jsonPath("$.data.actionApplied").value(false));
    }

    @Test
    void shouldDispatchPendingNotificationsViaAdminJob() throws Exception {
        registerUser("13800138004", "Dispatch Flow");

        UserAccount userAccount = userAccountRepository.findByMobile("13800138004").orElseThrow();
        createOverdueCheckin(userAccount);

        String adminToken = adminAccessToken();
        mockMvc.perform(post("/api/v1/admin/jobs/missed-checkin-scan")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdEvents").value(1))
                .andExpect(jsonPath("$.data.notificationTasks").value(1));

        mockMvc.perform(post("/api/v1/admin/jobs/notification-dispatch")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scannedTasks").value(1))
                .andExpect(jsonPath("$.data.sentTasks").value(1))
                .andExpect(jsonPath("$.data.failedTasks").value(0));

        NotificationTask notificationTask = notificationTaskRepository.findAll().stream().findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(notificationTask.getSendStatus()).isEqualTo(NotificationSendStatus.SENT);
        org.assertj.core.api.Assertions.assertThat(notificationTask.getProviderMessageId()).startsWith("LOG-");
        org.assertj.core.api.Assertions.assertThat(notificationTask.getSentAt()).isNotNull();
        org.assertj.core.api.Assertions.assertThat(notificationTask.getFailureReason()).isNull();
        org.assertj.core.api.Assertions.assertThat(notificationTask.getRetryCount()).isZero();

        Long eventId = safetyEventRepository.findAll().stream().findFirst().orElseThrow().getId();
        mockMvc.perform(get("/api/v1/admin/events/" + eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.notifications[0].sendStatus").value("SENT"))
                .andExpect(jsonPath("$.data.notifications[0].providerMessageId").isString())
                .andExpect(jsonPath("$.data.notifications[0].retryCount").value(0));
    }

    @Test
    void shouldCreateAndDispatchCheckinReminderWithoutDuplicateTasks() throws Exception {
        int currentHour = ZonedDateTime.now(clock)
                .withZoneSameInstant(ZoneId.of("Asia/Shanghai"))
                .getHour();
        aliveProperties.getReminder().setHours(new ArrayList<>(List.of(currentHour)));

        registerUser("13800138005", "Reminder Flow");
        String adminToken = adminAccessToken();

        mockMvc.perform(post("/api/v1/admin/jobs/checkin-reminder-scan")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scannedUsers").value(1))
                .andExpect(jsonPath("$.data.matchedUsers").value(1))
                .andExpect(jsonPath("$.data.createdTasks").value(1));

        NotificationTask reminderTask = notificationTaskRepository.findAll().stream().findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(reminderTask.getBusinessType()).isEqualTo("CHECKIN_REMINDER");
        org.assertj.core.api.Assertions.assertThat(reminderTask.getSendStatus()).isEqualTo(NotificationSendStatus.PENDING);
        org.assertj.core.api.Assertions.assertThat(reminderTask.getAccessToken()).isNull();

        mockMvc.perform(post("/api/v1/admin/jobs/checkin-reminder-scan")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scannedUsers").value(1))
                .andExpect(jsonPath("$.data.matchedUsers").value(1))
                .andExpect(jsonPath("$.data.createdTasks").value(0));

        mockMvc.perform(post("/api/v1/admin/jobs/notification-dispatch")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scannedTasks").value(1))
                .andExpect(jsonPath("$.data.sentTasks").value(1))
                .andExpect(jsonPath("$.data.failedTasks").value(0));

        reminderTask = notificationTaskRepository.findAll().stream().findFirst().orElseThrow();
        org.assertj.core.api.Assertions.assertThat(reminderTask.getSendStatus()).isEqualTo(NotificationSendStatus.SENT);
        org.assertj.core.api.Assertions.assertThat(reminderTask.getProviderMessageId()).startsWith("LOG-");
        org.assertj.core.api.Assertions.assertThat(reminderTask.getFailureReason()).isNull();
    }

    private String adminAccessToken() throws Exception {
        String loginPayload = """
                {
                  "username": "admin",
                  "password": "Test-only-Admin-123!"
                }
                """;
        String responseBody = mockMvc.perform(post("/api/v1/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode root = objectMapper.readTree(responseBody);
        return root.path("data").path("accessToken").asText();
    }

    private void registerUser(String mobile, String displayName) throws Exception {
        String payload = """
                {
                  "mobile": "%s",
                  "password": "Secret123",
                  "displayName": "%s",
                  "languageCode": "zh-CN",
                  "timezone": "Asia/Shanghai"
                }
                """
                .formatted(mobile, displayName);
        mockMvc.perform(post("/api/v1/app/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());
    }

    private void createOverdueCheckin(UserAccount userAccount) {
        checkinRecordRepository.save(CheckinRecord.builder()
                .userId(userAccount.getId())
                .checkinDate(LocalDate.now().minusDays(4))
                .checkinTime(LocalDateTime.now().minusDays(4))
                .timezone("Asia/Shanghai")
                .messageText("old checkin")
                .build());
    }
}
