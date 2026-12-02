package app.dongjeon.auth.service;

import app.dongjeon.auth.dto.SignInRequest;
import app.dongjeon.auth.dto.SignInResponse;
import app.dongjeon.auth.dto.SignUpRequest;
import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserService userService;
    @Mock private JwtProvider jwtProvider;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private LoginAttemptService loginAttemptService;

    @InjectMocks
    private AuthService authService;

    // 카카오로만 가입한 사용자는 비밀번호가 없어 이메일 로그인을 할 수 없다.
    @Test
    void signIn_socialOnlyUser_invalidCredentials() {
        User user = user(null);
        when(userService.findByEmail("a@example.com")).thenReturn(user);

        assertThatThrownBy(() -> authService.signIn(new SignInRequest("a@example.com", "pw123456")))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_CREDENTIALS);
        verify(passwordEncoder, never()).matches(any(), any());
        verify(loginAttemptService, never()).recordFailure(any());
    }

    @Test
    void signIn_suspended() {
        User user = user("encoded");
        user.inactivate();
        when(userService.findByEmail("a@example.com")).thenReturn(user);
        when(passwordEncoder.matches("pw123456", "encoded")).thenReturn(true);

        assertThatThrownBy(() -> authService.signIn(new SignInRequest("a@example.com", "pw123456")))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.USER_SUSPENDED);
    }

    @Test
    void signIn_success_returnsRole() {
        User user = user("encoded");
        user.changeRole(UserRole.MERCHANT);
        when(userService.findByEmail("a@example.com")).thenReturn(user);
        when(passwordEncoder.matches("pw123456", "encoded")).thenReturn(true);
        when(jwtProvider.generateToken(7L)).thenReturn("jwt");

        SignInResponse response = authService.signIn(new SignInRequest("a@example.com", "pw123456"));

        assertThat(response.token()).isEqualTo("jwt");
        assertThat(response.name()).isEqualTo("가");
        assertThat(response.role()).isEqualTo(UserRole.MERCHANT);
    }

    @Test
    void signUp_duplicateEmail() {
        when(userService.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.signUp(new SignUpRequest("a@example.com", "pw123456", "가")))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.EMAIL_DUPLICATION);
        verify(userService, never()).create(any());
    }

    private User user(String password) {
        User user = User.builder().email("a@example.com").password(password).name("가").build();
        ReflectionTestUtils.setField(user, "id", 7L);
        return user;
    }
}
