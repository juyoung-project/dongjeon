package app.dongjeon.auth.oauth2;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuth2LoginSuccessHandlerTest {

    // 테스트 전용 서명 키(실제 설정값과 무관)
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String FRONTEND_URL = "http://localhost:3012";

    @Mock private SocialLoginService socialLoginService;

    private JwtProvider jwtProvider;
    private OAuth2LoginSuccessHandler handler;

    @BeforeEach
    void setUp() {
        jwtProvider = new JwtProvider(TEST_SECRET, 60_000L);
        handler = new OAuth2LoginSuccessHandler(socialLoginService, jwtProvider, FRONTEND_URL);
    }

    @Test
    void success_redirectsWithTokenInFragment() throws Exception {
        User user = User.builder().name("홍길동").build();
        ReflectionTestUtils.setField(user, "id", 5L);
        when(socialLoginService.loginOrRegister(any())).thenReturn(user);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, kakaoAuthentication());

        String location = response.getRedirectedUrl();
        assertThat(location).startsWith(FRONTEND_URL + "/oauth/callback#token=");
        String token = location.substring(location.indexOf("#token=") + "#token=".length());
        assertThat(jwtProvider.getUserId(jwtProvider.parseClaims(token))).isEqualTo(5L);
    }

    @Test
    void suspended_redirectsToLoginWithoutToken() throws Exception {
        when(socialLoginService.loginOrRegister(any())).thenThrow(new ApiException(ErrorType.USER_SUSPENDED));
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, kakaoAuthentication());

        assertThat(response.getRedirectedUrl()).isEqualTo(FRONTEND_URL + "/login?error=suspended");
    }

    @Test
    void unexpectedFailure_redirectsToLoginWithOauthError() throws Exception {
        when(socialLoginService.loginOrRegister(any())).thenThrow(new IllegalStateException("db down"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, kakaoAuthentication());

        assertThat(response.getRedirectedUrl()).isEqualTo(FRONTEND_URL + "/login?error=oauth");
    }

    private OAuth2AuthenticationToken kakaoAuthentication() {
        var authorities = List.of(new SimpleGrantedAuthority("OAUTH2_USER"));
        DefaultOAuth2User principal = new DefaultOAuth2User(authorities, Map.of("id", 123L), "id");
        return new OAuth2AuthenticationToken(principal, authorities, "kakao");
    }
}
