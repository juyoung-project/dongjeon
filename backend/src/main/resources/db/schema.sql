-- 동네 전단지 서비스 스키마 (MySQL 8)
-- spring.jpa.hibernate.ddl-auto=none 이므로 애플리케이션이 자동 적용하지 않는다. DB 적용은 수동으로 수행한다.
-- BaseEntity 상속 테이블은 id, created_at, updated_at, deleted_at 컬럼을 공통으로 가진다.

CREATE TABLE users
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    -- 소셜 가입자는 이메일 제공에 동의하지 않았을 수 있어 NULL 을 허용한다. 유니크 키는 NULL 을 여러 개 허용한다.
    email          VARCHAR(255),
    -- 소셜 가입자는 비밀번호가 없다. NULL 이면 이메일 로그인을 할 수 없다.
    password       VARCHAR(255),
    name           VARCHAR(100) NOT NULL,
    -- USER(일반), MERCHANT(사장님), ADMIN(관리자)
    role           VARCHAR(20)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    -- 연속 로그인 실패 횟수와 잠금 해제 시각. 5번 실패하면 10분 잠근다.
    failed_login_count INT      NOT NULL DEFAULT 0,
    locked_until   DATETIME(6),
    created_at     DATETIME(6),
    updated_at     DATETIME(6),
    deleted_at     DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
);

CREATE TABLE social_accounts
(
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    user_id          BIGINT       NOT NULL,
    -- KAKAO
    provider         VARCHAR(20)  NOT NULL,
    -- 제공자가 발급한 사용자 식별자(카카오는 회원번호)
    provider_user_id VARCHAR(100) NOT NULL,
    created_at       DATETIME(6),
    updated_at       DATETIME(6),
    deleted_at       DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_social_accounts_provider_user (provider, provider_user_id),
    CONSTRAINT fk_social_accounts_user FOREIGN KEY (user_id) REFERENCES users (id)
);
