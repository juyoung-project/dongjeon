package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.leaflet.dto.LeafletSort;
import app.dongjeon.domain.leaflet.service.LeafletSaveService;
import app.dongjeon.domain.leaflet.service.PublicLeafletService;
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

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 로그인 없이 열리는지, 요청 검증, 토큰이 있을 때 사용자 id 전달을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(LeafletController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class LeafletControllerTest {

    private static final String URL = "/api/v1/leaflets";
    private static final String REGION = "3017010100";
    private static final String DEVICE_ID = "6f1d2c3e-1a2b-4c5d-8e9f-0a1b2c3d4e5f";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private PublicLeafletService publicLeafletService;
    @MockitoBean private LeafletSaveService leafletSaveService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    @Test
    void getLeafletList_anonymous_ok() throws Exception {
        when(publicLeafletService.getLeafletList(null, REGION, null, null, LeafletSort.DUE, null, null))
                .thenReturn(List.of());

        mockMvc.perform(get(URL).param("regionCode", REGION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void getLeafletList_nineDigitRegionCode_400() throws Exception {
        mockMvc.perform(get(URL).param("regionCode", "301701010")).andExpect(status().isBadRequest());
        verifyNoInteractions(publicLeafletService);
    }

    @Test
    void getLeafletList_unknownSort_400() throws Exception {
        mockMvc.perform(get(URL).param("regionCode", REGION).param("sort", "FOO")).andExpect(status().isBadRequest());
        verifyNoInteractions(publicLeafletService);
    }

    @Test
    void getLeafletList_loggedIn_passesUserId() throws Exception {
        User user = User.builder().name("홍길동").build();
        user.changeRole(UserRole.USER);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));

        mockMvc.perform(get(URL).param("regionCode", REGION)
                        .header("Authorization", "Bearer " + jwtProvider.generateToken(1)))
                .andExpect(status().isOk());

        verify(publicLeafletService).getLeafletList(1, REGION, null, null, LeafletSort.DUE, null, null);
    }

    @Test
    void getLeaflet_anonymous_ok() throws Exception {
        mockMvc.perform(get(URL + "/5").param("lat", "36.35").param("lng", "127.38")).andExpect(status().isOk());

        verify(publicLeafletService).getLeaflet(null, 5, 36.35, 127.38);
    }

    private void stubLoggedInUser() {
        User user = User.builder().name("홍길동").build();
        user.changeRole(UserRole.USER);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
    }

    @Test
    void saveLeaflet_anonymous_401() throws Exception {
        mockMvc.perform(put(URL + "/5/save").header("X-Device-Id", DEVICE_ID)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(URL + "/5/save").header("X-Device-Id", DEVICE_ID)).andExpect(status().isUnauthorized());
        verifyNoInteractions(leafletSaveService);
    }

    @Test
    void saveLeaflet_loggedIn_passesUserAndDeviceId() throws Exception {
        stubLoggedInUser();

        mockMvc.perform(put(URL + "/5/save").header("X-Device-Id", DEVICE_ID)
                        .header("Authorization", "Bearer " + jwtProvider.generateToken(1)))
                .andExpect(status().isOk());

        verify(leafletSaveService).saveLeaflet(1, 5, DEVICE_ID);
    }

    @Test
    void unsaveLeaflet_loggedIn_passesUserAndDeviceId() throws Exception {
        stubLoggedInUser();

        mockMvc.perform(delete(URL + "/5/save").header("X-Device-Id", DEVICE_ID)
                        .header("Authorization", "Bearer " + jwtProvider.generateToken(1)))
                .andExpect(status().isOk());

        verify(leafletSaveService).unsaveLeaflet(1, 5, DEVICE_ID);
    }

    @Test
    void saveLeaflet_missingDeviceId_400() throws Exception {
        stubLoggedInUser();

        mockMvc.perform(put(URL + "/5/save").header("Authorization", "Bearer " + jwtProvider.generateToken(1)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(leafletSaveService);
    }
}
