package app.dongjeon.auth.oauth2;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.user.entity.UserSocialInfo;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.repository.UserSocialInfoRepository;
import app.dongjeon.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SocialLoginService {

    private final UserSocialInfoRepository userSocialInfoRepository;
    private final UserRepository userRepository;

    // 연결된 소셜 계정이 있으면 그 사용자로, 없으면 USER 로 새로 가입시킨다.
    @Transactional
    public User loginOrRegister(OAuth2UserInfo info) {
        User user = userSocialInfoRepository.findByProviderAndProviderUserId(info.provider(), info.providerUserId())
                .map(UserSocialInfo::getUser)
                .orElseGet(() -> register(info));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorType.USER_SUSPENDED);
        }
        user.recordLoginSuccess(LocalDateTime.now());
        return user;
    }

    // 이메일이 같은 기존 계정과는 합치지 않는다. 제공자 이메일만으로 본인임을 확신할 수 없어서다.
    // 이미 쓰는 이메일이면 유니크 키 충돌을 피하려고 이메일 없이 만든다.
    private User register(OAuth2UserInfo info) {
        String email = info.email() != null && !userRepository.existsByEmail(info.email()) ? info.email() : null;
        User user = userRepository.save(User.builder().email(email).name(info.name()).build());
        userSocialInfoRepository.save(UserSocialInfo.builder()
                .user(user)
                .provider(info.provider())
                .providerUserId(info.providerUserId())
                .build());
        return user;
    }
}
