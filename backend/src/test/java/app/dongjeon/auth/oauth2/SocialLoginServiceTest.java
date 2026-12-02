package app.dongjeon.auth.oauth2;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.user.entity.UserSocialInfo;
import app.dongjeon.domain.user.entity.SocialProvider;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.repository.UserSocialInfoRepository;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SocialLoginServiceTest {

    @Mock private UserSocialInfoRepository userSocialInfoRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private SocialLoginService socialLoginService;

    private final OAuth2UserInfo kakao = new TestUserInfo("123", "홍길동", "a@b.c");

    @Test
    void existingLink_returnsLinkedUser() {
        User linked = User.builder().name("기존").build();
        when(userSocialInfoRepository.findByProviderAndProviderUserId(SocialProvider.KAKAO, "123"))
                .thenReturn(Optional.of(UserSocialInfo.builder().user(linked).provider(SocialProvider.KAKAO).providerUserId("123").build()));

        User user = socialLoginService.loginOrRegister(kakao);

        assertThat(user).isSameAs(linked);
        assertThat(user.getLastLoginAt()).isNotNull();
        verify(userRepository, never()).save(any());
        verify(userSocialInfoRepository, never()).save(any());
    }

    @Test
    void newKakaoUser_createdAsUserRole() {
        when(userSocialInfoRepository.findByProviderAndProviderUserId(SocialProvider.KAKAO, "123")).thenReturn(Optional.empty());
        when(userRepository.existsByEmail("a@b.c")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = socialLoginService.loginOrRegister(kakao);

        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.hasPassword()).isFalse();
        assertThat(user.getName()).isEqualTo("홍길동");
        assertThat(user.getEmail()).isEqualTo("a@b.c");
        assertThat(user.getLastLoginAt()).isNotNull();
        ArgumentCaptor<UserSocialInfo> saved = ArgumentCaptor.forClass(UserSocialInfo.class);
        verify(userSocialInfoRepository).save(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(user);
        assertThat(saved.getValue().getProvider()).isEqualTo(SocialProvider.KAKAO);
        assertThat(saved.getValue().getProviderUserId()).isEqualTo("123");
    }

    // 이메일이 같아도 기존 계정과 합치지 않는다. 유니크 키 충돌을 피하려고 이메일 없이 만든다.
    @Test
    void emailAlreadyUsed_createdWithoutEmail() {
        when(userSocialInfoRepository.findByProviderAndProviderUserId(SocialProvider.KAKAO, "123")).thenReturn(Optional.empty());
        when(userRepository.existsByEmail("a@b.c")).thenReturn(true);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = socialLoginService.loginOrRegister(kakao);

        assertThat(user.getEmail()).isNull();
    }

    @Test
    void suspendedLinkedUser_throws() {
        User linked = User.builder().name("기존").build();
        linked.inactivate();
        when(userSocialInfoRepository.findByProviderAndProviderUserId(SocialProvider.KAKAO, "123"))
                .thenReturn(Optional.of(UserSocialInfo.builder().user(linked).provider(SocialProvider.KAKAO).providerUserId("123").build()));

        assertThatThrownBy(() -> socialLoginService.loginOrRegister(kakao))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.USER_SUSPENDED);
    }

    private record TestUserInfo(String providerUserId, String name, String email) implements OAuth2UserInfo {
        @Override
        public SocialProvider provider() {
            return SocialProvider.KAKAO;
        }
    }
}
