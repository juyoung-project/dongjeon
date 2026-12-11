package app.dongjeon.domain.admin.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.admin.dto.IssueHandleRequest;
import app.dongjeon.domain.admin.service.AdminIssueService;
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
@WebMvcTest(AdminIssueController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class AdminIssueControllerTest {

    private static final String URL = "/api/v1/admin/issues";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private AdminIssueService adminIssueService;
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
    void getIssueQueue_unauthenticated_401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void getIssueQueue_merchantAndUser_403() throws Exception {
        mockMvc.perform(withRole(get(URL), UserRole.MERCHANT)).andExpect(status().isForbidden());
        mockMvc.perform(withRole(get(URL), UserRole.USER)).andExpect(status().isForbidden());
        verifyNoInteractions(adminIssueService);
    }

    @Test
    void getIssueQueue_admin_ok() throws Exception {
        when(adminIssueService.getIssueQueue()).thenReturn(List.of());

        mockMvc.perform(withRole(get(URL), UserRole.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void hideReportedLeaflet_user_403() throws Exception {
        mockMvc.perform(withRole(post(URL + "/leaflets/3/hide"), UserRole.USER)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(adminIssueService);
    }

    @Test
    void hideReportedLeaflet_admin_passesArgs() throws Exception {
        mockMvc.perform(withRole(post(URL + "/leaflets/3/hide"), UserRole.ADMIN)
                        .with(request -> {
                            request.setRemoteAddr("10.1.2.3");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON).content("{\"memo\":\"확인함\"}"))
                .andExpect(status().isOk());

        verify(adminIssueService).hideReportedLeaflet(1, 3, new IssueHandleRequest("확인함"), "10.1.2.3");
    }

    @Test
    void dismissIssues_admin_passesArgs() throws Exception {
        mockMvc.perform(withRole(post(URL + "/leaflets/3/dismiss"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        verify(adminIssueService).dismissIssues(1, 3, new IssueHandleRequest(null), "127.0.0.1");
    }

    @Test
    void dismissIssues_memoTooLong_400() throws Exception {
        mockMvc.perform(withRole(post(URL + "/leaflets/3/dismiss"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memo\":\"" + "가".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
        verifyNoInteractions(adminIssueService);
    }
}
