package app.dongjeon.domain.user.entity;

public enum SocialProvider {
    // DB ENUM 과 같은 목록. 로그인 연동은 KAKAO 만 구현돼 있다.
    KAKAO,
    NAVER,
    APPLE,
    GOOGLE
}
