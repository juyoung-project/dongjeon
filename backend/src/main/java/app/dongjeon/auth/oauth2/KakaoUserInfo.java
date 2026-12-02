package app.dongjeon.auth.oauth2;

import app.dongjeon.domain.user.entity.SocialProvider;

import java.util.Map;

// 카카오 사용자 정보(GET https://kapi.kakao.com/v2/user/me) 응답. 닉네임·이메일은 동의 항목이라 없을 수 있다.
public record KakaoUserInfo(String providerUserId, String name, String email) implements OAuth2UserInfo {

    static final String DEFAULT_NAME = "카카오 사용자";
    // users.name 컬럼 길이(VARCHAR(10), 문자 단위)
    static final int MAX_NAME_LENGTH = 10;

    @Override
    public SocialProvider provider() {
        return SocialProvider.KAKAO;
    }

    public static KakaoUserInfo from(Map<String, Object> attributes) {
        Map<?, ?> account = attributes.get("kakao_account") instanceof Map<?, ?> map ? map : Map.of();
        Map<?, ?> profile = account.get("profile") instanceof Map<?, ?> map ? map : Map.of();

        String nickname = profile.get("nickname") instanceof String value && !value.isBlank() ? cut(value) : DEFAULT_NAME;
        // 다른 카카오계정에 쓰여 만료됐거나(is_email_valid) 인증되지 않은(is_email_verified) 이메일은 쓰지 않는다.
        String email = Boolean.TRUE.equals(account.get("is_email_valid"))
                && Boolean.TRUE.equals(account.get("is_email_verified"))
                && account.get("email") instanceof String value ? value : null;

        return new KakaoUserInfo(String.valueOf(attributes.get("id")), nickname, email);
    }

    // DB(utf8mb4)는 이모지도 한 글자로 세므로 char 가 아닌 코드 포인트로 자른다.
    private static String cut(String value) {
        if (value.codePointCount(0, value.length()) <= MAX_NAME_LENGTH) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, MAX_NAME_LENGTH));
    }
}
