package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.leaflet.dto.LeafletCreateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletExtendRequest;
import app.dongjeon.domain.leaflet.dto.LeafletImageSlot;
import app.dongjeon.domain.leaflet.dto.MyLeafletDetailResponse;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.service.LeafletService;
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
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 인증·역할 검사와 요청 검증, multipart 바인딩을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(MyLeafletController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class MyLeafletControllerTest {

    private static final String URL = "/api/v1/stores/12/leaflets";
    private static final String CREATE_BODY = """
            {"categoryId":1,"title":"제목","summary":"요약","description":"설명","linkUrl":"https://example.com",
             "startDate":"2026-12-10","endDate":"2026-12-20","regionCodes":["3017010100"],"requestReview":false}
            """;

    private static final String UPDATE_BODY = """
            {"categoryId":1,"title":"제목","summary":"요약","description":"설명","linkUrl":"https://example.com",
             "startDate":"2026-12-10","endDate":"2026-12-20","regionCodes":["3017010100"],"images":IMAGES}
            """;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private LeafletService leafletService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private <T extends AbstractMockHttpServletRequestBuilder<T>> T withRole(T request, UserRole role) {
        User user = User.builder().name("홍길동").build();
        user.changeRole(role);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
        request.header("Authorization", "Bearer " + jwtProvider.generateToken(1));
        return request;
    }

    private MockMultipartHttpServletRequestBuilder createRequest(String data) {
        return multipart(URL).file(new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE, data.getBytes()));
    }

    private MockMultipartFile image(String name) {
        return new MockMultipartFile("images", name, MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});
    }

    @Test
    void createLeaflet_unauthenticated_401() throws Exception {
        mockMvc.perform(createRequest(CREATE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("U401"));
    }

    @Test
    void createLeaflet_user_403() throws Exception {
        mockMvc.perform(withRole(createRequest(CREATE_BODY), UserRole.USER))
                .andExpect(status().isForbidden());
    }

    @Test
    void createLeaflet_merchant_multipart_ok() throws Exception {
        when(leafletService.createLeaflet(eq(1), eq(12), any(LeafletCreateRequest.class), any())).thenReturn(7);

        mockMvc.perform(withRole(createRequest(CREATE_BODY).file(image("a.jpg")).file(image("b.jpg")), UserRole.MERCHANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(7));

        ArgumentCaptor<LeafletCreateRequest> captor = ArgumentCaptor.forClass(LeafletCreateRequest.class);
        verify(leafletService).createLeaflet(eq(1), eq(12), captor.capture(), argThat(list -> list.size() == 2));
        assertThat(captor.getValue().startDate()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(captor.getValue().regionCodes()).containsExactly("3017010100");
    }

    @Test
    void createLeaflet_withoutImages_ok() throws Exception {
        mockMvc.perform(withRole(createRequest(CREATE_BODY), UserRole.MERCHANT))
                .andExpect(status().isOk());

        verify(leafletService).createLeaflet(eq(1), eq(12), any(LeafletCreateRequest.class), eq(List.of()));
    }

    @Test
    void createLeaflet_titleTooLong_400() throws Exception {
        String body = CREATE_BODY.replace("\"제목\"", "\"" + "가".repeat(41) + "\"");

        mockMvc.perform(withRole(createRequest(body), UserRole.MERCHANT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void createLeaflet_linkUrlNotHttp_400() throws Exception {
        String body = CREATE_BODY.replace("https://example.com", "ftp://x");

        mockMvc.perform(withRole(createRequest(body), UserRole.MERCHANT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void createLeaflet_nullRegionCode_400() throws Exception {
        String body = CREATE_BODY.replace("[\"3017010100\"]", "[null]");

        mockMvc.perform(withRole(createRequest(body), UserRole.MERCHANT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void updateLeaflet_merchant_multipart_ok() throws Exception {
        String body = UPDATE_BODY.replace("IMAGES", "[{\"attachmentId\":3},{\"newFileIndex\":0}]");

        mockMvc.perform(withRole(multipart(HttpMethod.PUT, URL + "/{id}", 5)
                        .file(new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE, body.getBytes()))
                        .file(image("a.jpg")), UserRole.MERCHANT))
                .andExpect(status().isOk());

        verify(leafletService).updateLeaflet(eq(1), eq(12), eq(5),
                argThat(request -> request.images().equals(
                        List.of(new LeafletImageSlot(3, null), new LeafletImageSlot(null, 0)))),
                argThat(list -> list.size() == 1));
    }

    @Test
    void updateLeaflet_nullImageSlot_400() throws Exception {
        String body = UPDATE_BODY.replace("IMAGES", "[null]");

        mockMvc.perform(withRole(multipart(HttpMethod.PUT, URL + "/{id}", 5)
                        .file(new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE, body.getBytes())),
                        UserRole.MERCHANT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("V400"));
    }

    @Test
    void getMyLeaflet_merchant_ok() throws Exception {
        when(leafletService.getMyLeaflet(1, 12, 5)).thenReturn(new MyLeafletDetailResponse(5, 1, "제목", "요약", null, null,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 20), List.of("3017010100"), List.of(),
                LeafletPhase.DRAFT, null, null));

        mockMvc.perform(withRole(get(URL + "/5"), UserRole.MERCHANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.data.title").value("제목"));
    }

    @Test
    void extendLeaflet_ok() throws Exception {
        mockMvc.perform(withRole(post(URL + "/5/extend"), UserRole.MERCHANT)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"endDate\":\"2026-12-30\"}"))
                .andExpect(status().isOk());

        verify(leafletService).extendLeaflet(1, 12, 5, new LeafletExtendRequest(LocalDate.of(2026, 12, 30)));
    }

    @Test
    void repostLeaflet_returnsNewId() throws Exception {
        when(leafletService.repostLeaflet(1, 12, 5)).thenReturn(9);

        mockMvc.perform(withRole(post(URL + "/5/repost"), UserRole.MERCHANT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(9));
    }
}
