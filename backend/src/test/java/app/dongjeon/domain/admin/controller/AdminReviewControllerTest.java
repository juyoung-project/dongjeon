package app.dongjeon.domain.admin.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.admin.dto.ReviewRejectRequest;
import app.dongjeon.domain.admin.service.AdminReviewService;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 인증·역할 검사와 요청 검증, 처리자 IP 전달을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(AdminReviewController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class AdminReviewControllerTest {

    private static final String URL = "/api/v1/admin/reviews";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private AdminReviewService adminReviewService;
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
    void getReviewQueue_unauthenticated_401() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getReviewQueue_merchantAndUser_403() throws Exception {
        mockMvc.perform(withRole(get(URL), UserRole.MERCHANT)).andExpect(status().isForbidden());
        mockMvc.perform(withRole(get(URL), UserRole.USER)).andExpect(status().isForbidden());
        verifyNoInteractions(adminReviewService);
    }

    @Test
    void getReviewQueue_admin_ok() throws Exception {
        when(adminReviewService.getReviewQueue()).thenReturn(List.of());

        mockMvc.perform(withRole(get(URL), UserRole.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void approveReview_user_403() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/approve"), UserRole.USER))
                .andExpect(status().isForbidden());
    }

    @Test
    void approveReview_admin_passesRemoteAddr() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/approve"), UserRole.ADMIN)
                        .with(request -> {
                            request.setRemoteAddr("10.1.2.3");
                            return request;
                        }))
                .andExpect(status().isOk());

        verify(adminReviewService).approveReview(1, 5, "10.1.2.3");
    }

    @Test
    void rejectReview_admin_ok() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/reject"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"BLURRY_IMAGE\",\"memo\":\"다시 찍어주세요\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ReviewRejectRequest> captor = ArgumentCaptor.forClass(ReviewRejectRequest.class);
        verify(adminReviewService).rejectReview(eq(1), eq(5), captor.capture(), eq("127.0.0.1"));
        assertThat(captor.getValue().reason()).isEqualTo(LeafletRejectReason.BLURRY_IMAGE);
        assertThat(captor.getValue().memo()).isEqualTo("다시 찍어주세요");
    }

    @Test
    void rejectReview_missingReason_400() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/reject"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memo\":\"메모\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void rejectReview_memoTooLong_400() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/reject"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"ETC\",\"memo\":\"" + "가".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }
}
