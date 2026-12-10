package app.dongjeon.domain.admin.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.common.response.PageResponse;
import app.dongjeon.domain.admin.dto.StoreSuspendRequest;
import app.dongjeon.domain.store.entity.StoreStatus;
import org.springframework.data.domain.PageImpl;
import app.dongjeon.domain.admin.service.AdminStoreService;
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
@WebMvcTest(AdminStoreController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class AdminStoreControllerTest {

    private static final String URL = "/api/v1/admin/stores";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private AdminStoreService adminStoreService;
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
    void getStoreList_unauthenticated_401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void getStoreList_merchantAndUser_403() throws Exception {
        mockMvc.perform(withRole(get(URL), UserRole.MERCHANT)).andExpect(status().isForbidden());
        mockMvc.perform(withRole(get(URL), UserRole.USER)).andExpect(status().isForbidden());
        verifyNoInteractions(adminStoreService);
    }

    @Test
    void getStoreList_admin_bindsQuery() throws Exception {
        when(adminStoreService.getStoreList("마트", StoreStatus.INACTIVE, 2))
                .thenReturn(PageResponse.of(new PageImpl<>(List.of())));

        mockMvc.perform(withRole(get(URL).param("keyword", "마트").param("status", "INACTIVE").param("page", "2"),
                        UserRole.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void getStoreList_admin_defaults() throws Exception {
        when(adminStoreService.getStoreList(null, null, 0)).thenReturn(PageResponse.of(new PageImpl<>(List.of())));

        mockMvc.perform(withRole(get(URL), UserRole.ADMIN)).andExpect(status().isOk());
    }

    @Test
    void getStoreList_negativePage_400() throws Exception {
        mockMvc.perform(withRole(get(URL).param("page", "-1"), UserRole.ADMIN))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(adminStoreService);
    }

    @Test
    void getStoreList_unknownStatus_400() throws Exception {
        mockMvc.perform(withRole(get(URL).param("status", "BOGUS"), UserRole.ADMIN))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(adminStoreService);
    }

    @Test
    void getStore_admin_ok() throws Exception {
        mockMvc.perform(withRole(get(URL + "/5"), UserRole.ADMIN)).andExpect(status().isOk());

        verify(adminStoreService).getStore(5);
    }

    @Test
    void suspendStore_user_403() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/suspend"), UserRole.USER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"사유\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void suspendStore_admin_passesRemoteAddr() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/suspend"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"허위 광고\"}")
                        .with(request -> {
                            request.setRemoteAddr("10.1.2.3");
                            return request;
                        }))
                .andExpect(status().isOk());

        ArgumentCaptor<StoreSuspendRequest> captor = ArgumentCaptor.forClass(StoreSuspendRequest.class);
        verify(adminStoreService).suspendStore(eq(1), eq(5), captor.capture(), eq("10.1.2.3"));
        assertThat(captor.getValue().reason()).isEqualTo("허위 광고");
    }

    @Test
    void suspendStore_blankReason_400() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/suspend"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void suspendStore_reasonTooLong_400() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/suspend"), UserRole.ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + "가".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void resumeStore_admin_passesRemoteAddr() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/resume"), UserRole.ADMIN)).andExpect(status().isOk());

        verify(adminStoreService).resumeStore(1, 5, "127.0.0.1");
    }
}
