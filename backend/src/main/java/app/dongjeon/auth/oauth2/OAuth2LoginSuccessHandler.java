package app.dongjeon.auth.oauth2;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.user.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

// 소셜 인증이 끝나면 우리 서비스의 JWT 를 발급해 프론트로 돌려보낸다.
// 토큰은 서버 요청과 Referer 에 실리지 않는 URL fragment 로 넘긴다. 근거: docs/superpowers/specs/2026-12-02-project-scaffold-design.md
@Slf4j
@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final SocialLoginService socialLoginService;
    private final JwtProvider jwtProvider;
    private final String frontendUrl;

    public OAuth2LoginSuccessHandler(SocialLoginService socialLoginService, JwtProvider jwtProvider,
                                     @Value("${app.frontend-url}") String frontendUrl) {
        this.socialLoginService = socialLoginService;
        this.jwtProvider = jwtProvider;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
        // 세션은 카카오 인증 요청(state)을 잠깐 담는 데만 쓰므로 여기서 정리한다.
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        String target;
        try {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            OAuth2UserInfo info = OAuth2UserInfo.of(token.getAuthorizedClientRegistrationId(), token.getPrincipal().getAttributes());
            User user = socialLoginService.loginOrRegister(info);
            target = frontendUrl + "/oauth/callback#token=" + jwtProvider.generateToken(user.getId());
        } catch (ApiException e) {
            log.warn("Social login rejected: [{}] {}", e.getErrorType().getCode(), e.getMessage());
            target = frontendUrl + "/login?error=" + (e.getErrorType() == ErrorType.USER_SUSPENDED ? "suspended" : "oauth");
        } catch (RuntimeException e) {
            log.error("Social login failed", e);
            target = frontendUrl + "/login?error=oauth";
        }
        response.sendRedirect(target);
    }
}
