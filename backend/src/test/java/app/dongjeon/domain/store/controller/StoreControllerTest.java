package app.dongjeon.domain.store.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.entity.StoreStatus;
import app.dongjeon.domain.store.service.StoreService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 인증·역할 검사와 요청 검증을 확인한다. DB 와 카카오 호출 없이 웹 계층만 띄운다.
@WebMvcTest(StoreController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class StoreControllerTest {

    private static final String CREATE_BODY = """
            {"name":"동전상회","businessNo":"1234567890","ceoName":"홍길동","phone":"0421234567",
             "businessHours":"09:00-18:00","zipCode":"34111","roadAddress":"대전 유성구 대학로 99",
             "jibunAddress":"대전 유성구 궁동 220","addressDetail":"1층"}
            """;
    private static final String UPDATE_BODY = """
            {"name":"동전상회","phone":"0421234567","businessHours":"09:00-18:00","zipCode":"34111",
             "roadAddress":"대전 유성구 대학로 99","jibunAddress":"대전 유성구 궁동 220","addressDetail":"1층"}
            """;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private StoreService storeService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private MockHttpServletRequestBuilder withRole(MockHttpServletRequestBuilder request, UserRole role) {
        User user = User.builder().name("홍길동").build();
        user.changeRole(role);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
        return request.header("Authorization", "Bearer " + jwtProvider.generateToken(1));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void createStore_unauthenticated_401() throws Exception {
        mockMvc.perform(json(post("/api/v1/stores"), CREATE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("U401"));
    }

    @Test
    void createStore_user_ok() throws Exception {
        when(storeService.createStore(eq(1), any(StoreCreateRequest.class))).thenReturn(10);

        mockMvc.perform(json(withRole(post("/api/v1/stores"), UserRole.USER), CREATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(10));

        ArgumentCaptor<StoreCreateRequest> captor = ArgumentCaptor.forClass(StoreCreateRequest.class);
        verify(storeService).createStore(eq(1), captor.capture());
        assertThat(captor.getValue().businessNo()).isEqualTo("1234567890");
        assertThat(captor.getValue().roadAddress()).isEqualTo("대전 유성구 대학로 99");
    }

    @Test
    void createStore_hyphenBusinessNo_400() throws Exception {
        String body = CREATE_BODY.replace("1234567890", "123-45-67890");

        mockMvc.perform(json(withRole(post("/api/v1/stores"), UserRole.USER), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void createStore_missingRoadAddress_400() throws Exception {
        String body = CREATE_BODY.replace("\"roadAddress\":\"대전 유성구 대학로 99\",", "");

        mockMvc.perform(json(withRole(post("/api/v1/stores"), UserRole.USER), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void createStore_bodyWithLatitude_ignored() throws Exception {
        when(storeService.createStore(eq(1), any(StoreCreateRequest.class))).thenReturn(10);
        String body = CREATE_BODY.replace("{\"name\"", "{\"latitude\":1.5,\"longitude\":2.5,\"name\"");

        mockMvc.perform(json(withRole(post("/api/v1/stores"), UserRole.USER), body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(10));
        assertThat(StoreCreateRequest.class.getRecordComponents())
                .extracting(c -> c.getName())
                .doesNotContain("latitude", "longitude");
    }

    @Test
    void getMyStore_user_403() throws Exception {
        mockMvc.perform(withRole(get("/api/v1/stores/12"), UserRole.USER))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMyStore_merchant_ok() throws Exception {
        when(storeService.getMyStore(1, 12)).thenReturn(new StoreResponse(10, "동전상회", "1234567890", "홍길동",
                "0421234567", "09:00-18:00", "34111", "대전 유성구 대학로 99", null, "1층", "3020011100", StoreStatus.ACTIVE));

        mockMvc.perform(withRole(get("/api/v1/stores/12"), UserRole.MERCHANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.businessNo").value("1234567890"));
    }

    @Test
    void updateMyStore_merchant_ok() throws Exception {
        mockMvc.perform(json(withRole(patch("/api/v1/stores/12"), UserRole.MERCHANT), UPDATE_BODY))
                .andExpect(status().isOk());

        verify(storeService).updateMyStore(eq(1), eq(12), any(StoreUpdateRequest.class));
    }

    @Test
    void getMyStoreList_merchant_ok() throws Exception {
        when(storeService.getMyStoreList(1)).thenReturn(List.of(
                new StoreSummaryResponse(10, "동전상회", StoreStatus.ACTIVE, "3020011100")));

        mockMvc.perform(withRole(get("/api/v1/stores"), UserRole.MERCHANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(10));
    }

    @Test
    void getMyStoreList_user_403() throws Exception {
        mockMvc.perform(withRole(get("/api/v1/stores"), UserRole.USER)).andExpect(status().isForbidden());
    }

    @Test
    void getMyStore_invalidStoreId_400() throws Exception {
        mockMvc.perform(withRole(get("/api/v1/stores/abc"), UserRole.MERCHANT)).andExpect(status().isBadRequest());
    }
}
