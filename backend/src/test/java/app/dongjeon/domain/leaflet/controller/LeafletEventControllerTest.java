package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.leaflet.service.LeafletEventService;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 로그인 없이 열리는지와 요청 형식 검증을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(LeafletEventController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class LeafletEventControllerTest {

    private static final String URL = "/api/v1/leaflet-events";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private LeafletEventService leafletEventService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private String body(String eventId, String eventType) {
        return """
                {"eventId":%s,"leafletId":5,"eventType":%s,"deviceId":"%s","source":"HOME","distanceM":1200}
                """.formatted(eventId, eventType, UUID.randomUUID());
    }

    private String quoted(String value) {
        return "\"" + value + "\"";
    }

    @Test
    void recordLeafletEvent_anonymous_ok() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body(quoted(UUID.randomUUID().toString()), quoted("VIEW"))))
                .andExpect(status().isOk());

        verify(leafletEventService).recordLeafletEvent(org.mockito.ArgumentMatchers.isNull(), any());
    }

    @Test
    void recordLeafletEvent_badEventId_400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body(quoted("not-a-uuid"), quoted("VIEW"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leafletEventService);
    }

    @Test
    void recordLeafletEvent_unknownEventType_400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body(quoted(UUID.randomUUID().toString()), quoted("FOO"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leafletEventService);
    }

    @Test
    void recordLeafletEvent_missingEventId_400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body("null", quoted("VIEW"))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leafletEventService);
    }
}
