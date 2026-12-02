package app.dongjeon.auth.service;

import app.dongjeon.domain.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class LoginLockTest {

    private final LocalDateTime now = LocalDateTime.of(2026, 11, 23, 9, 0);

    @Test
    void fifthFailureLocksForTenMinutes() {
        User user = User.builder().email("a@example.com").name("가").build();
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES - 1; i++) {
            user.recordLoginFailure(now, LoginAttemptService.MAX_FAILURES, LoginAttemptService.LOCK_MINUTES);
        }
        assertThat(user.isLocked(now)).isFalse();

        user.recordLoginFailure(now, LoginAttemptService.MAX_FAILURES, LoginAttemptService.LOCK_MINUTES);

        assertThat(user.isLocked(now.plusMinutes(9))).isTrue();
        assertThat(user.isLocked(now.plusMinutes(10))).isFalse();
        assertThat(user.getFailedLoginCount()).isZero();
    }

    @Test
    void successResetsCount() {
        User user = User.builder().email("a@example.com").name("가").build();
        user.recordLoginFailure(now, 5, 10);
        user.recordLoginSuccess(now);

        assertThat(user.getFailedLoginCount()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.getLastLoginAt()).isEqualTo(now);
    }
}
