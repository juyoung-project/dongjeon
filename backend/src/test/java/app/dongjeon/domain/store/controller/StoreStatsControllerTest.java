package app.dongjeon.domain.store.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.store.dto.DailyViewsResponse;
import app.dongjeon.domain.store.dto.WeeklyStatsResponse;
import app.dongjeon.domain.store.service.StoreStatsService;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StoreStatsController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class StoreStatsControllerTest {

    private static final String URL = "/api/v1/stores/12/stats/weekly";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private StoreStatsService storeStatsService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private MockHttpServletRequestBuilder withRole(MockHttpServletRequestBuilder request, UserRole role) {
        User user = User.builder().name("홍길동").build();
        user.changeRole(role);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
        return request.header("Authorization", "Bearer " + jwtProvider.generateToken(1));
    }

    @Test
    void getMyWeeklyStats_user_403() throws Exception {
        mockMvc.perform(withRole(get(URL), UserRole.USER))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMyWeeklyStats_merchant_ok() throws Exception {
        when(storeStatsService.getMyWeeklyStats(1, 12)).thenReturn(new WeeklyStatsResponse(
                5, 2, 3, 4, 1, 0, List.of(new DailyViewsResponse("목", 5))));

        mockMvc.perform(withRole(get(URL), UserRole.MERCHANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.views").value(5))
                .andExpect(jsonPath("$.data.previousContacts").value(0))
                .andExpect(jsonPath("$.data.daily[0].label").value("목"));
    }
}
