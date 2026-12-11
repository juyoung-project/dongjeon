-- 동전 스키마. 컬럼 설명과 관계는 docs/md/dongjeon-db.md 를 따른다.
-- spring.jpa.hibernate.ddl-auto=none 이므로 애플리케이션이 자동 적용하지 않는다. DB 적용은 수동으로 수행한다.
-- 전단의 예약/게시 중/마감은 상태 컬럼이 아니라 start_at, end_at 으로 계산한다.

CREATE TABLE users
(
    id                 INT UNSIGNED                       NOT NULL AUTO_INCREMENT,
    email              VARCHAR(50),
    name               VARCHAR(10)                        NOT NULL,
    phone              VARCHAR(11),
    role               ENUM ('USER','MERCHANT','ADMIN')   NOT NULL DEFAULT 'USER',
    status             ENUM ('ACTIVE','INACTIVE')         NOT NULL DEFAULT 'ACTIVE',
    password           CHAR(60),
    failed_login_count TINYINT UNSIGNED                   NOT NULL DEFAULT 0,
    locked_until       DATETIME,
    last_login_at      DATETIME,
    created_at         DATETIME                           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME                           NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at         DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_email (email),
    KEY idx_users_role (role)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE user_social_info
(
    id               INT UNSIGNED                              NOT NULL AUTO_INCREMENT,
    user_id          INT UNSIGNED                              NOT NULL,
    provider         ENUM ('KAKAO','NAVER','APPLE','GOOGLE')   NOT NULL,
    provider_user_id VARCHAR(50)                               NOT NULL,
    created_at       DATETIME                                  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME                                  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at       DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uq_user_social_info_provider (provider, provider_user_id),
    KEY idx_user_social_info_user_id (user_id),
    CONSTRAINT fk_user_social_info_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- 행은 db/regions.sql 로 넣는다(scripts/generate_regions_sql.py 참고).
CREATE TABLE regions
(
    code       CHAR(10)         NOT NULL,
    sido       VARCHAR(20)      NOT NULL,
    sigungu    VARCHAR(20),
    dong       VARCHAR(20)      NOT NULL,
    is_active  TINYINT UNSIGNED NOT NULL DEFAULT 1,
    is_open    TINYINT UNSIGNED NOT NULL DEFAULT 0,
    created_at DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at DATETIME,
    PRIMARY KEY (code),
    KEY idx_regions_active (is_active, sido, sigungu),
    KEY idx_regions_open (is_open)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE stores
(
    id             INT UNSIGNED                NOT NULL AUTO_INCREMENT,
    user_id        INT UNSIGNED                NOT NULL,
    name           VARCHAR(100)                NOT NULL,
    business_no    CHAR(10)                    NOT NULL,
    ceo_name       VARCHAR(10)                 NOT NULL,
    phone          VARCHAR(12)                 NOT NULL,
    business_hours VARCHAR(100),
    zip_code       CHAR(5)                     NOT NULL,
    road_address   VARCHAR(80)                 NOT NULL,
    jibun_address  VARCHAR(80),
    address_detail VARCHAR(40),
    region_code    CHAR(10),
    latitude       DECIMAL(10, 7)              NOT NULL,
    longitude      DECIMAL(10, 7)              NOT NULL,
    status         ENUM ('ACTIVE','INACTIVE')  NOT NULL DEFAULT 'ACTIVE',
    created_by     INT UNSIGNED,
    updated_by     INT UNSIGNED,
    created_at     DATETIME                    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME                    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at     DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uq_stores_business_no (business_no),
    KEY idx_stores_user_id (user_id),
    KEY idx_stores_location (latitude, longitude),
    CONSTRAINT fk_stores_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_stores_region FOREIGN KEY (region_code) REFERENCES regions (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE categories
(
    id         SMALLINT UNSIGNED NOT NULL AUTO_INCREMENT,
    code       VARCHAR(20)       NOT NULL,
    name       VARCHAR(10)       NOT NULL,
    icon       VARCHAR(30),
    sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
    is_active  TINYINT UNSIGNED  NOT NULL DEFAULT 1,
    created_at DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at DATETIME,
    PRIMARY KEY (id),
    UNIQUE KEY uq_categories_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE leaflets
(
    id          INT UNSIGNED                                                NOT NULL AUTO_INCREMENT,
    store_id    INT UNSIGNED                                                NOT NULL,
    category_id SMALLINT UNSIGNED                                           NOT NULL,
    title       VARCHAR(40)                                                 NOT NULL,
    summary     VARCHAR(20)                                                 NOT NULL,
    description VARCHAR(1000),
    link_url    VARCHAR(200),
    status      ENUM ('DRAFT','PENDING','APPROVED','REJECTED','HIDDEN')     NOT NULL DEFAULT 'DRAFT',
    start_at    DATETIME                                                    NOT NULL,
    end_at      DATETIME                                                    NOT NULL,
    view_count  INT UNSIGNED                                                NOT NULL DEFAULT 0,
    save_count  INT UNSIGNED                                                NOT NULL DEFAULT 0,
    approved_at DATETIME,
    hidden_at   DATETIME,
    created_by  INT UNSIGNED,
    updated_by  INT UNSIGNED,
    created_at  DATETIME                                                    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME                                                    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at  DATETIME,
    PRIMARY KEY (id),
    KEY idx_leaflets_store_id (store_id),
    KEY idx_leaflets_category_id (category_id),
    KEY idx_leaflets_status_period (status, start_at, end_at),
    CONSTRAINT fk_leaflets_store FOREIGN KEY (store_id) REFERENCES stores (id),
    CONSTRAINT fk_leaflets_category FOREIGN KEY (category_id) REFERENCES categories (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE leaflet_regions
(
    leaflet_id  INT UNSIGNED NOT NULL,
    region_code CHAR(10)     NOT NULL,
    PRIMARY KEY (leaflet_id, region_code),
    KEY idx_leaflet_regions_region_code (region_code),
    CONSTRAINT fk_leaflet_regions_leaflet FOREIGN KEY (leaflet_id) REFERENCES leaflets (id),
    CONSTRAINT fk_leaflet_regions_region FOREIGN KEY (region_code) REFERENCES regions (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE leaflet_attachments
(
    id         INT UNSIGNED                              NOT NULL AUTO_INCREMENT,
    leaflet_id INT UNSIGNED                              NOT NULL,
    file_type  ENUM ('ORIGINAL','THUMBNAIL','DETAIL')    NOT NULL,
    file_name  VARCHAR(100)                              NOT NULL,
    file_path  VARCHAR(100)                              NOT NULL,
    file_ext   VARCHAR(5)                                NOT NULL,
    mime_type  VARCHAR(30)                               NOT NULL,
    file_size  INT UNSIGNED                              NOT NULL,
    width      SMALLINT UNSIGNED,
    height     SMALLINT UNSIGNED,
    sort_order TINYINT UNSIGNED                          NOT NULL DEFAULT 0,
    created_by INT UNSIGNED,
    created_at DATETIME                                  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at DATETIME,
    PRIMARY KEY (id),
    KEY idx_leaflet_attachments_leaflet_id (leaflet_id),
    CONSTRAINT fk_leaflet_attachments_leaflet FOREIGN KEY (leaflet_id) REFERENCES leaflets (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE leaflet_reviews
(
    id                 INT UNSIGNED                                                                          NOT NULL AUTO_INCREMENT,
    leaflet_id         INT UNSIGNED                                                                          NOT NULL,
    status             ENUM ('PENDING','APPROVED','REJECTED','CANCELED')                                      NOT NULL DEFAULT 'PENDING',
    reject_reason_code ENUM ('PERIOD_MISSING','BLURRY_IMAGE','MISMATCH','EXAGGERATED','WRONG_CATEGORY','ETC'),
    reject_memo        VARCHAR(200),
    requested_by       INT UNSIGNED                                                                          NOT NULL,
    requested_at       DATETIME                                                                              NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by        INT UNSIGNED,
    reviewed_at        DATETIME,
    PRIMARY KEY (id),
    KEY idx_leaflet_reviews_leaflet_id (leaflet_id),
    KEY idx_leaflet_reviews_status (status, requested_at),
    CONSTRAINT fk_leaflet_reviews_leaflet FOREIGN KEY (leaflet_id) REFERENCES leaflets (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE leaflet_saves
(
    id         INT UNSIGNED NOT NULL AUTO_INCREMENT,
    leaflet_id INT UNSIGNED NOT NULL,
    user_id    INT UNSIGNED NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_leaflet_saves_user_leaflet (user_id, leaflet_id),
    KEY idx_leaflet_saves_leaflet_id (leaflet_id),
    CONSTRAINT fk_leaflet_saves_leaflet FOREIGN KEY (leaflet_id) REFERENCES leaflets (id),
    CONSTRAINT fk_leaflet_saves_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE leaflet_issues
(
    id          INT UNSIGNED                                                       NOT NULL AUTO_INCREMENT,
    leaflet_id  INT UNSIGNED                                                       NOT NULL,
    user_id     INT UNSIGNED,
    device_id   CHAR(36)                                                           NOT NULL,
    reason_code ENUM ('CLOSED','EXPIRED','FALSE_INFO','INAPPROPRIATE','ETC')       NOT NULL,
    detail      VARCHAR(300),
    status      ENUM ('RECEIVED','HANDLED','DISMISSED')                            NOT NULL DEFAULT 'RECEIVED',
    handled_by  INT UNSIGNED,
    handled_at  DATETIME,
    handle_memo VARCHAR(200),
    created_at  DATETIME                                                           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_leaflet_issues_leaflet_id (leaflet_id),
    KEY idx_leaflet_issues_status (status, created_at),
    CONSTRAINT fk_leaflet_issues_leaflet FOREIGN KEY (leaflet_id) REFERENCES leaflets (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE store_suggestions
(
    id          INT UNSIGNED                                                NOT NULL AUTO_INCREMENT,
    region_code CHAR(10)                                                    NOT NULL,
    store_name  VARCHAR(50)                                                 NOT NULL,
    memo        VARCHAR(200),
    user_id     INT UNSIGNED,
    device_id   CHAR(36)                                                    NOT NULL,
    status      ENUM ('RECEIVED','CONTACTED','REGISTERED','DISMISSED')      NOT NULL DEFAULT 'RECEIVED',
    handled_by  INT UNSIGNED,
    handled_at  DATETIME,
    created_at  DATETIME                                                    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_store_suggestions_device (device_id, created_at),
    KEY idx_store_suggestions_region (region_code, status),
    CONSTRAINT fk_store_suggestions_region FOREIGN KEY (region_code) REFERENCES regions (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- 쓰기 성능과 90일 삭제를 위해 FK 를 걸지 않는다.
CREATE TABLE leaflet_events
(
    id          BIGINT UNSIGNED                                                                         NOT NULL AUTO_INCREMENT,
    event_id    CHAR(36)                                                                                NOT NULL,
    leaflet_id  INT UNSIGNED                                                                            NOT NULL,
    store_id    INT UNSIGNED                                                                            NOT NULL,
    event_type  ENUM ('IMPRESSION','VIEW','SAVE','UNSAVE','CALL','DIRECTIONS','SHARE','URL_CLICK')      NOT NULL,
    device_id   CHAR(36)                                                                                NOT NULL,
    user_id     INT UNSIGNED,
    source      ENUM ('HOME','CATEGORY','SEARCH','SHARE_LINK','SAVED','STORE_PAGE'),
    distance_m  SMALLINT UNSIGNED,
    platform    ENUM ('WEB','IOS','ANDROID')                                                            NOT NULL,
    occurred_at DATETIME                                                                                NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_leaflet_events_event_id (event_id),
    KEY idx_leaflet_events_leaflet (leaflet_id, occurred_at),
    KEY idx_leaflet_events_store (store_id, occurred_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE terms
(
    id           SMALLINT UNSIGNED                                                       NOT NULL AUTO_INCREMENT,
    type         ENUM ('SERVICE','PRIVACY','LOCATION','MARKETING','OWNER_SERVICE')       NOT NULL,
    version      VARCHAR(10)                                                             NOT NULL,
    title        VARCHAR(50)                                                             NOT NULL,
    content_url  VARCHAR(200)                                                            NOT NULL,
    is_required  TINYINT UNSIGNED                                                        NOT NULL DEFAULT 1,
    effective_at DATETIME                                                                NOT NULL,
    created_at   DATETIME                                                                NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_terms_type_version (type, version)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE terms_agreements
(
    id           INT UNSIGNED      NOT NULL AUTO_INCREMENT,
    user_id      INT UNSIGNED      NOT NULL,
    terms_id     SMALLINT UNSIGNED NOT NULL,
    agreed       TINYINT UNSIGNED  NOT NULL,
    agreed_at    DATETIME          NOT NULL,
    withdrawn_at DATETIME,
    ip           VARCHAR(45)       NOT NULL,
    user_agent   VARCHAR(300),
    created_at   DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_terms_agreements_user_id (user_id),
    KEY idx_terms_agreements_terms_id (terms_id),
    CONSTRAINT fk_terms_agreements_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_terms_agreements_terms FOREIGN KEY (terms_id) REFERENCES terms (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE admin_audit_logs
(
    id          INT UNSIGNED NOT NULL AUTO_INCREMENT,
    admin_id    INT UNSIGNED NOT NULL,
    action      VARCHAR(30)  NOT NULL,
    target_type VARCHAR(20)  NOT NULL,
    target_id   INT UNSIGNED NOT NULL,
    before_data JSON,
    after_data  JSON,
    ip          VARCHAR(45)  NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_admin_audit_logs_admin_id (admin_id),
    KEY idx_admin_audit_logs_target (target_type, target_id),
    CONSTRAINT fk_admin_audit_logs_admin FOREIGN KEY (admin_id) REFERENCES users (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
