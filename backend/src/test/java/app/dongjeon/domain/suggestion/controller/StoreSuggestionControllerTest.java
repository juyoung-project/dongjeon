package app.dongjeon.domain.suggestion.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.suggestion.dto.StoreSuggestionCreateRequest;
import app.dongjeon.domain.suggestion.service.StoreSuggestionService;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 로그인 없이 열리는지, 요청 검증, 토큰이 있을 때 사용자 id 전달을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(StoreSuggestionController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class StoreSuggestionControllerTest {

    private static final String URL = "/api/v1/store-suggestions";
    private static final String REGION = "3017011200";
    private static final String DEVICE_ID = "6f1d2c3e-1a2b-4c5d-8e9f-0a1b2c3d4e5f";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private StoreSuggestionService storeSuggestionService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private ResultActions postJson(String json, boolean withDevice, boolean loggedIn)
            throws Exception {
        var request = post(URL).contentType(MediaType.APPLICATION_JSON).content(json);
        if (withDevice) {
            request.header("X-Device-Id", DEVICE_ID);
        }
        if (loggedIn) {
            User user = User.builder().name("홍길동").build();
            user.changeRole(UserRole.USER);
            when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
            request.header("Authorization", "Bearer " + jwtProvider.generateToken(1));
        }
        return mockMvc.perform(request);
    }

    @Test
    void createStoreSuggestion_anonymous_ok() throws Exception {
        postJson("{\"regionCode\":\"" + REGION + "\",\"storeName\":\"둔산마트\",\"memo\":\"메모\"}", true, false)
                .andExpect(status().isOk());

        verify(storeSuggestionService).createStoreSuggestion(null, DEVICE_ID,
                new StoreSuggestionCreateRequest(REGION, "둔산마트", "메모"));
    }

    @Test
    void createStoreSuggestion_loggedIn_passesUserId() throws Exception {
        postJson("{\"regionCode\":\"" + REGION + "\",\"storeName\":\"둔산마트\"}", true, true)
                .andExpect(status().isOk());

        verify(storeSuggestionService).createStoreSuggestion(1, DEVICE_ID,
                new StoreSuggestionCreateRequest(REGION, "둔산마트", null));
    }

    @Test
    void createStoreSuggestion_missingDeviceId_400() throws Exception {
        postJson("{\"regionCode\":\"" + REGION + "\",\"storeName\":\"둔산마트\"}", false, false)
                .andExpect(status().isBadRequest());
        verifyNoInteractions(storeSuggestionService);
    }

    @Test
    void createStoreSuggestion_invalidFields_400() throws Exception {
        for (String json : new String[]{
                "{\"regionCode\":\"301701120\",\"storeName\":\"둔산마트\"}",
                "{\"regionCode\":\"" + REGION + "\"}",
                "{\"regionCode\":\"" + REGION + "\",\"storeName\":\"" + "가".repeat(51) + "\"}",
                "{\"regionCode\":\"" + REGION + "\",\"storeName\":\"둔산마트\",\"memo\":\"" + "가".repeat(201) + "\"}"}) {
            postJson(json, true, false).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(storeSuggestionService);
    }
}
