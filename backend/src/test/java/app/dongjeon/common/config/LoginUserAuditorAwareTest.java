package app.dongjeon.common.config;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.domain.user.entity.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LoginUserAuditorAwareTest {

    private final LoginUserAuditorAware auditorAware = new LoginUserAuditorAware();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loggedIn_userId() {
        UserPrincipal principal = new UserPrincipal(3, UserRole.MERCHANT);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(principal.authority()))));

        assertThat(auditorAware.getCurrentAuditor()).contains(3);
    }

    // 소셜 가입처럼 로그인 전에 저장하는 경우에는 비워 둔다. 저장을 막지 않는다.
    @Test
    void notLoggedIn_empty() {
        assertThat(auditorAware.getCurrentAuditor()).isEmpty();

        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThat(auditorAware.getCurrentAuditor()).isEmpty();
    }
}
