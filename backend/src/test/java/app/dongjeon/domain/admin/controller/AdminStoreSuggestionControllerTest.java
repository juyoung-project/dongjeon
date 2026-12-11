package app.dongjeon.domain.admin.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.admin.dto.SuggestionStatusChangeRequest;
import app.dongjeon.domain.admin.service.AdminStoreSuggestionService;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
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
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 인증·역할 검사와 요청 검증, 처리자 IP 전달을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(AdminStoreSuggestionController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class AdminStoreSuggestionControllerTest {

    private static final String URL = "/api/v1/admin/store-suggestions";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private AdminStoreSuggestionService adminStoreSuggestionService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private <T extends AbstractMockHttpServletRequestBuilder<T>> T withRole(T request, UserRole role) {
        User user = User.builder().name("홍길동").build();
        user.changeRole(role);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
        request.header("Authorization", "Bearer " + jwtProvider.generateToken(1));
        return request;
    }

    @Test
    void getStoreSuggestionList_unauthenticated_401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void getStoreSuggestionList_user_403() throws Exception {
        mockMvc.perform(withRole(get(URL), UserRole.USER)).andExpect(status().isForbidden());
        verifyNoInteractions(adminStoreSuggestionService);
    }

    @Test
    void getStoreSuggestionList_defaultsToReceived() throws Exception {
        when(adminStoreSuggestionService.getStoreSuggestionList(StoreSuggestionStatus.RECEIVED)).thenReturn(List.of());

        mockMvc.perform(withRole(get(URL), UserRole.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
        verify(adminStoreSuggestionService).getStoreSuggestionList(StoreSuggestionStatus.RECEIVED);
    }

    @Test
    void getStoreSuggestionList_allPassesNull() throws Exception {
        mockMvc.perform(withRole(get(URL).param("status", "ALL"), UserRole.ADMIN)).andExpect(status().isOk());

        verify(adminStoreSuggestionService).getStoreSuggestionList(null);
    }

    @Test
    void getStoreSuggestionList_unknownStatus_400() throws Exception {
        mockMvc.perform(withRole(get(URL).param("status", "FOO"), UserRole.ADMIN)).andExpect(status().isBadRequest());
        verifyNoInteractions(adminStoreSuggestionService);
    }

    @Test
    void changeStoreSuggestionStatus_admin_passesArgs() throws Exception {
        mockMvc.perform(withRole(post(URL + "/status"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regionCode\":\"3017011200\",\"normalizedName\":\"둔산마트\","
                                + "\"fromStatus\":\"RECEIVED\",\"toStatus\":\"CONTACTED\"}"))
                .andExpect(status().isOk());

        verify(adminStoreSuggestionService).changeStoreSuggestionStatus(1, new SuggestionStatusChangeRequest(
                "3017011200", "둔산마트", StoreSuggestionStatus.RECEIVED, StoreSuggestionStatus.CONTACTED));
    }

    @Test
    void changeStoreSuggestionStatus_missingFields_400() throws Exception {
        mockMvc.perform(withRole(post(URL + "/status"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"regionCode\":\"3017011200\",\"normalizedName\":\" \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(adminStoreSuggestionService);
    }
}
