package app.dongjeon.domain.user.entity;

import app.dongjeon.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name="users")
public class User extends BaseEntity {

    // 소셜 가입자는 이메일이 없을 수 있다.
    @Column
    private String email;

    // 소셜 가입자는 비밀번호가 없다.
    @Column
    private String password;

    @Column
    private String name;

    // 숫자만 저장한다 (01012345678).
    @Column
    private String phone;

    @Column
    @Enumerated(EnumType.STRING)
    private UserRole role;

    @Column
    @Enumerated(EnumType.STRING)
    private UserStatus status;

    // 연속 로그인 실패 횟수와 잠금 해제 시각(LoginAttemptService)
    @Column(name = "failed_login_count")
    private int failedLoginCount;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Builder
    public User(String email, String password, String name) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.role = UserRole.USER;
        this.status = UserStatus.ACTIVE;
    }

    public boolean hasPassword() {
        return password != null && !password.isEmpty();
    }

    public void changeRole(UserRole role) {
        this.role = role;
    }

    public void inactivate() {
        this.status = UserStatus.INACTIVE;
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
    }

    public boolean isLocked(LocalDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    // maxFailures 번째 실패에서 lockMinutes 동안 잠그고 횟수를 처음부터 다시 센다.
    public void recordLoginFailure(LocalDateTime now, int maxFailures, int lockMinutes) {
        failedLoginCount++;
        if (failedLoginCount >= maxFailures) {
            lockedUntil = now.plusMinutes(lockMinutes);
            failedLoginCount = 0;
        }
    }

    public void recordLoginSuccess(LocalDateTime now) {
        failedLoginCount = 0;
        lockedUntil = null;
        lastLoginAt = now;
    }

}
