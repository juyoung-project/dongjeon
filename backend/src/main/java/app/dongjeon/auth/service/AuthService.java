package app.dongjeon.auth.service;

import app.dongjeon.auth.dto.SignInRequest;
import app.dongjeon.auth.dto.SignInResponse;
import app.dongjeon.auth.dto.SignUpRequest;
import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.domain.user.dto.UserCreateRequest;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final DateTimeFormatter LOCK_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final UserService userService;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    @Transactional
    public void signUp(SignUpRequest request) {

        // 1. 이메일 중복 확인
        if(userService.existsByEmail(request.email())) {
            throw new ApiException(ErrorType.EMAIL_DUPLICATION);
        }

        // 2. 유저생성
        userService.create(new UserCreateRequest(request.email(), request.password(), request.name()));

    }

    public SignInResponse signIn(SignInRequest request) {

        // 1. 이메일로 유저찾기
        User user = userService.findByEmail(request.email());

        // 2. 소셜로만 가입해 비밀번호가 없는 계정은 이메일 로그인을 할 수 없다. 대입 시도가 아니므로 실패 횟수에 넣지 않는다.
        if (!user.hasPassword()) {
            throw new ApiException(ErrorType.INVALID_CREDENTIALS);
        }

        // 3. 잠긴 계정은 비밀번호가 맞아도 거절한다. 잠금 중 시도는 실패 횟수에 넣지 않는다.
        if (user.isLocked(LocalDateTime.now())) {
            throw new ApiException(ErrorType.ACCOUNT_LOCKED,
                    "로그인에 여러 번 실패해 잠시 잠겼습니다. " + user.getLockedUntil().format(LOCK_TIME_FORMAT) + " 이후 다시 시도해주세요.");
        }

        // 4. 비밀번호 일치하는지 확인
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            loginAttemptService.recordFailure(user.getId());
            throw new ApiException(ErrorType.INVALID_CREDENTIALS);
        }
        loginAttemptService.recordSuccess(user.getId());
        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new ApiException(ErrorType.USER_SUSPENDED);
        }

        // 5. 토큰 발급과 Response 조립
        return new SignInResponse(
                jwtProvider.generateToken(user.getId()),
                user.getName(),
                user.getRole()
        );

    }
}
