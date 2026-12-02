package app.dongjeon.auth.oauth2;

import app.dongjeon.domain.user.entity.SocialProvider;

import java.util.Map;

// 제공자마다 다른 사용자 정보 응답을 같은 모양으로 바꾼다. 제공자를 더할 때는 구현체와 of 의 분기만 더한다.
public interface OAuth2UserInfo {

    SocialProvider provider();

    String providerUserId();

    String name();

    // 제공자가 주지 않았거나 믿을 수 없으면 null
    String email();

    static OAuth2UserInfo of(String registrationId, Map<String, Object> attributes) {
        return switch (registrationId) {
            case "kakao" -> KakaoUserInfo.from(attributes);
            default -> throw new IllegalArgumentException("Unsupported OAuth2 registration: " + registrationId);
        };
    }
}
