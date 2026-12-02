package app.dongjeon.auth.oauth2;

import app.dongjeon.domain.user.entity.SocialProvider;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KakaoUserInfoTest {

    @Test
    void fullResponse() {
        OAuth2UserInfo info = KakaoUserInfo.from(Map.of(
                "id", 123456789L,
                "kakao_account", Map.of(
                        "email", "a@b.c",
                        "is_email_valid", true,
                        "is_email_verified", true,
                        "profile", Map.of("nickname", "홍길동"))));

        assertThat(info.provider()).isEqualTo(SocialProvider.KAKAO);
        assertThat(info.providerUserId()).isEqualTo("123456789");
        assertThat(info.name()).isEqualTo("홍길동");
        assertThat(info.email()).isEqualTo("a@b.c");
    }

    // 동의 항목을 받지 못하면 kakao_account 자체가 오지 않을 수 있다.
    @Test
    void noAccountObject() {
        OAuth2UserInfo info = KakaoUserInfo.from(Map.of("id", 1));

        assertThat(info.providerUserId()).isEqualTo("1");
        assertThat(info.name()).isEqualTo("카카오 사용자");
        assertThat(info.email()).isNull();
    }

    @Test
    void blankNickname_defaultName() {
        OAuth2UserInfo info = KakaoUserInfo.from(Map.of("id", 1L,
                "kakao_account", Map.of("profile", Map.of("nickname", " "))));

        assertThat(info.name()).isEqualTo("카카오 사용자");
    }

    // users.name 은 VARCHAR(10) 이라 긴 닉네임은 앞 10글자만 쓴다. 이모지도 한 글자로 센다.
    @Test
    void longNickname_cutToTenCharacters() {
        OAuth2UserInfo info = KakaoUserInfo.from(Map.of("id", 1L,
                "kakao_account", Map.of("profile", Map.of("nickname", "가나다라마바사아자차카타"))));
        OAuth2UserInfo emoji = KakaoUserInfo.from(Map.of("id", 1L,
                "kakao_account", Map.of("profile", Map.of("nickname", "😀😀😀😀😀😀😀😀😀😀😀"))));

        assertThat(info.name()).isEqualTo("가나다라마바사아자차");
        assertThat(emoji.name()).isEqualTo("😀😀😀😀😀😀😀😀😀😀");
    }

    // 다른 카카오계정에 쓰여 만료됐거나 인증되지 않은 이메일은 쓰지 않는다.
    @Test
    void emailNotValidOrNotVerified() {
        OAuth2UserInfo invalid = KakaoUserInfo.from(Map.of("id", 1L,
                "kakao_account", Map.of("email", "a@b.c", "is_email_valid", false, "is_email_verified", true)));
        OAuth2UserInfo unverified = KakaoUserInfo.from(Map.of("id", 1L,
                "kakao_account", Map.of("email", "a@b.c", "is_email_valid", true, "is_email_verified", false)));

        assertThat(invalid.email()).isNull();
        assertThat(unverified.email()).isNull();
    }
}
