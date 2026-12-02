package app.dongjeon.auth.service;

import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// 비밀번호 대입을 막기 위해 계정별 연속 실패를 센다. 로그인 거절 예외와 무관하게 기록이 남도록 별도 트랜잭션으로 저장한다.
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final int LOCK_MINUTES = 10;

    private final UserRepository userRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Integer userId) {
        userRepository.findById(userId)
                .ifPresent(user -> user.recordLoginFailure(LocalDateTime.now(), MAX_FAILURES, LOCK_MINUTES));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(Integer userId) {
        userRepository.findById(userId).ifPresent(user -> user.recordLoginSuccess(LocalDateTime.now()));
    }
}
