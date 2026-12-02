package app.dongjeon.common.security;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.domain.user.entity.UserRole;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleAnnotationTest {

    private static AnnotationConfigApplicationContext context;
    private static Guarded guarded;

    @BeforeAll
    static void startContext() {
        context = new AnnotationConfigApplicationContext(Config.class);
        guarded = context.getBean(Guarded.class);
    }

    @AfterAll
    static void closeContext() {
        context.close();
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void user_deniedBoth() {
        loginAs(UserRole.USER);

        assertThatThrownBy(guarded::merchant).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(guarded::admin).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void merchant_allowedMerchantOnly() {
        loginAs(UserRole.MERCHANT);

        assertThatCode(guarded::merchant).doesNotThrowAnyException();
        assertThatThrownBy(guarded::admin).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void admin_allowedBoth() {
        loginAs(UserRole.ADMIN);

        assertThatCode(guarded::merchant).doesNotThrowAnyException();
        assertThatCode(guarded::admin).doesNotThrowAnyException();
    }

    private void loginAs(UserRole role) {
        UserPrincipal principal = new UserPrincipal(1L, role);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(principal.authority()))));
    }

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean
        Guarded guarded() {
            return new Guarded();
        }
    }

    static class Guarded {
        @MerchantOnly
        public void merchant() {
        }

        @AdminOnly
        public void admin() {
        }
    }
}
