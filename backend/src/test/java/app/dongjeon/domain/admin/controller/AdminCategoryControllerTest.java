package app.dongjeon.domain.admin.controller;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.auth.oauth2.SocialLoginService;
import app.dongjeon.common.config.SecurityConfig;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.admin.dto.CategoryCreateRequest;
import app.dongjeon.domain.admin.service.AdminCategoryService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 인증·역할 검사와 요청 검증, 처리자 IP 전달을 확인한다. DB 없이 웹 계층만 띄운다.
@WebMvcTest(AdminCategoryController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtProvider.class,
        OAuth2LoginSuccessHandler.class, OAuth2LoginFailureHandler.class})
@TestPropertySource(properties = {
        // 테스트 전용 서명 키(32바이트 0을 Base64 로 인코딩, 실제 설정값과 무관)
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration=60000",
        "app.cors.allowed-origins=http://localhost:3012"
})
class AdminCategoryControllerTest {

    private static final String URL = "/api/v1/admin/categories";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtProvider jwtProvider;

    @MockitoBean private AdminCategoryService adminCategoryService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SocialLoginService socialLoginService;

    private <T extends AbstractMockHttpServletRequestBuilder<T>> T withRole(T request, UserRole role) {
        User user = User.builder().name("홍길동").build();
        user.changeRole(role);
        when(userRepository.findByIdAndStatus(1, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
        request.header("Authorization", "Bearer " + jwtProvider.generateToken(1));
        return request;
    }

    private void putJson(String path, String json, int expected) throws Exception {
        mockMvc.perform(withRole(put(URL + path), UserRole.ADMIN).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(expected));
    }

    @Test
    void getCategoryList_user_403() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(withRole(get(URL), UserRole.USER)).andExpect(status().isForbidden());
        verifyNoInteractions(adminCategoryService);
    }

    @Test
    void getCategoryList_admin_ok() throws Exception {
        when(adminCategoryService.getCategoryList()).thenReturn(List.of());

        mockMvc.perform(withRole(get(URL), UserRole.ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void createCategory_validates() throws Exception {
        mockMvc.perform(withRole(post(URL), UserRole.ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"cafe\",\"name\":\"카페\"}"))
                .andExpect(status().isOk());
        verify(adminCategoryService).createCategory(new CategoryCreateRequest("cafe", "카페"));

        for (String json : new String[]{"{\"code\":\"Cafe\",\"name\":\"카페\"}", "{\"code\":\"c\",\"name\":\"카페\"}",
                "{\"code\":\"cafe\",\"name\":\"" + "가".repeat(11) + "\"}", "{\"code\":\"cafe\"}"}) {
            mockMvc.perform(withRole(post(URL), UserRole.ADMIN).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void changeCategory_passesArgs() throws Exception {
        putJson("/1", "{\"name\":\"마트\"}", 200);
        putJson("/1/active", "{\"active\":false}", 200);
        putJson("/order", "{\"ids\":[2,1]}", 200);

        verify(adminCategoryService).changeCategoryName(1, "마트");
        verify(adminCategoryService).changeCategoryActive(1, false);
        verify(adminCategoryService).changeCategoryOrder(List.of(2, 1));
    }

    @Test
    void changeCategory_invalid_400() throws Exception {
        putJson("/1", "{}", 400);
        putJson("/1/active", "{}", 400);
        putJson("/order", "{\"ids\":[]}", 400);
        verifyNoInteractions(adminCategoryService);
    }
}
