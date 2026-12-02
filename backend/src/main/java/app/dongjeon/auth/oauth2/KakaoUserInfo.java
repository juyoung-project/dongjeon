package app.dongjeon.auth.oauth2;

import app.dongjeon.domain.user.entity.SocialProvider;

import java.util.Map;

// 카카오 사용자 정보(GET https://kapi.kakao.com/v2/user/me) 응답. 닉네임·이메일은 동의 항목이라 없을 수 있다.
public record KakaoUserInfo(String providerUserId, String name, String email) implements OAuth2UserInfo {

    static final String DEFAULT_NAME = "카카오 사용자";

    @Override
    public SocialProvider provider() {
        return SocialProvider.KAKAO;
    }

    public static KakaoUserInfo from(Map<String, Object> attributes) {
        Map<?, ?> account = attributes.get("kakao_account") instanceof Map<?, ?> map ? map : Map.of();
        Map<?, ?> profile = account.get("profile") instanceof Map<?, ?> map ? map : Map.of();

        String nickname = profile.get("nickname") instanceof String value && !value.isBlank() ? value : DEFAULT_NAME;
        // 다른 카카오계정에 쓰여 만료됐거나(is_email_valid) 인증되지 않은(is_email_verified) 이메일은 쓰지 않는다.
        String email = Boolean.TRUE.equals(account.get("is_email_valid"))
                && Boolean.TRUE.equals(account.get("is_email_verified"))
                && account.get("email") instanceof String value ? value : null;

        return new KakaoUserInfo(String.valueOf(attributes.get("id")), nickname, email);
    }
}
