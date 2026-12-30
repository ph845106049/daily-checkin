package com.alive.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alive.backend.domain.checkin.CheckinRecord;
import com.alive.backend.domain.checkin.CheckinRecordRepository;
import com.alive.backend.dto.auth.LoginRequest;
import com.alive.backend.dto.auth.RegisterRequest;
import com.alive.backend.dto.settings.UpdateLanguageRequest;
import com.alive.backend.service.CheckinService;
import com.alive.backend.service.UserAccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "alive.reminder.hours=21,7,21,0",
        "alive.alert.threshold-days=5",
        "alive.guardian.max-bindings=2"
})
@AutoConfigureMockMvc
@Transactional
class MobileApiTests extends DatabaseTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserAccountService accounts;
    @Autowired CheckinService checkins;
    @Autowired CheckinRecordRepository records;

    @Test
    void registrationAndSettingsUseCanonicalLanguageTagsWithoutChangingTimezone() throws Exception {
        var request = new RegisterRequest("+819000001234", "Secret123", "あおい", " ja-jp ", "Asia/Tokyo");
        byte[] result = mvc.perform(post("/api/v1/app/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.languageCode").value("ja-JP"))
                .andReturn().getResponse().getContentAsByteArray();
        String bearer = "Bearer " + json.readTree(result).at("/data/accessToken").asText();

        for (String language : List.of("en-US", "zh-CN", "ja-JP")) {
            mvc.perform(put("/api/v1/app/settings/language")
                            .header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(new UpdateLanguageRequest(language))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.languageCode").value(language))
                    .andExpect(jsonPath("$.data.timezone").value("Asia/Tokyo"));
            mvc.perform(get("/api/v1/app/home").header("Authorization", bearer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.languageCode").value(language));
        }
        var login = new LoginRequest(request.mobile(), request.password());
        assertThat(accounts.login(login).languageCode()).isEqualTo("ja-JP");
        mvc.perform(put("/api/v1/app/settings/language")
                        .header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(new UpdateLanguageRequest("fr-FR"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("I18N_001"));
    }

    @Test
    void homeUsesConfiguredRulesAndReturnsTheSameLatestThirtyCheckinsAsHistory() throws Exception {
        var user = accounts.register(new RegisterRequest("+819000001235", "Secret123", "Alex", null, "Asia/Tokyo"));
        String bearer = "Bearer " + user.accessToken();
        LocalDate latest = LocalDate.of(2025, 1, 3);
        for (int i = 0; i < 32; i++) {
            LocalDate day = latest.minusDays(i);
            records.save(CheckinRecord.builder().userId(user.userId()).checkinDate(day)
                    .checkinTime(day.atTime(9, 15)).timezone(user.timezone()).messageText("元気です").build());
        }

        byte[] home = mvc.perform(get("/api/v1/app/home").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.languageCode").value("zh-CN"))
                .andExpect(jsonPath("$.data.reminderHours").value(contains(0, 7, 21)))
                .andExpect(jsonPath("$.data.missedDaysThreshold").value(5))
                .andExpect(jsonPath("$.data.guardianLimit").value(2))
                .andReturn().getResponse().getContentAsByteArray();
        byte[] history = mvc.perform(get("/api/v1/app/checkins").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(30))
                .andExpect(jsonPath("$.data[0].checkinDate").value(latest.toString()))
                .andExpect(jsonPath("$.data[29].checkinDate").value(latest.minusDays(29).toString()))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(json.readTree(home).at("/data/recentCheckins")).isEqualTo(json.readTree(history).path("data"));
        assertThat(checkins.listForEvent(user.userId())).hasSize(5);
    }
}
