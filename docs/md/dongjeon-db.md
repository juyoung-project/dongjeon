# 동전 (dongjeon) DB 테이블 정의

MySQL 8.0 · InnoDB · utf8mb4 (utf8mb4_0900_ai_ci) · 기준: 수정한 Workbench 모델

- 전단의 예약 / 게시 중 / 마감은 상태값이 아니라 `start_at`, `end_at`으로 계산
- `leaflet_events`는 쓰기 성능과 90일 삭제를 위해 FK를 걸지 않음
- `created_by`, `updated_by` 등 처리자 컬럼은 기록용으로 FK 없음

## 테이블 목록

| 테이블 | 설명 | 컬럼 수 |
|---|---|---|
| `users` | 회원 (사용자 / 사장님 / 관리자) | 13 |
| `user_social_info` | 소셜 로그인 연결 정보 (회원 1 : N 소셜 계정) | 7 |
| `stores` | 가게 | 20 |
| `categories` | 업종 | 9 |
| `regions` | 법정동 읍면동 (서비스 지역 선택) | 9 |
| `leaflets` | 전단 | 19 |
| `leaflet_regions` | 전단 노출 동네 (전단 1 : N 동) | 2 |
| `leaflet_attachments` | 전단 이미지 | 14 |
| `leaflet_reviews` | 전단 심사 이력 (요청 1건 = 1행) | 9 |
| `leaflet_saves` | 사용자가 저장한 전단 | 4 |
| `leaflet_issues` | 잘못된 정보 알리기 | 11 |
| `store_suggestions` | 빈 동네에서 이웃이 남긴 가게 추천 | 10 |
| `leaflet_events` | 노출/조회/클릭 원본 기록 (90일 보관, FK 없음) | 11 |
| `terms` | 약관 버전 | 8 |
| `terms_agreements` | 약관 동의 이력 | 9 |
| `admin_audit_logs` | 관리자 처리 기록 | 9 |

## 관계

```
users 1 ──< N user_social_info   (user_id → users.id)
users 1 ──< N stores   (user_id → users.id)
stores 1 ──< N leaflets   (store_id → stores.id)
categories 1 ──< N leaflets   (category_id → categories.id)
leaflets 1 ──< N leaflet_regions   (leaflet_id → leaflets.id)
regions 1 ──< N leaflet_regions   (region_code → regions.code)
regions 1 ──< N stores   (region_code → regions.code)
leaflets 1 ──< N leaflet_attachments   (leaflet_id → leaflets.id)
leaflets 1 ──< N leaflet_reviews   (leaflet_id → leaflets.id)
leaflets 1 ──< N leaflet_saves   (leaflet_id → leaflets.id)
users 1 ──< N leaflet_saves   (user_id → users.id)
leaflets 1 ──< N leaflet_issues   (leaflet_id → leaflets.id)
regions 1 ──< N store_suggestions   (region_code → regions.code)
users 1 ──< N terms_agreements   (user_id → users.id)
terms 1 ──< N terms_agreements   (terms_id → terms.id)
users 1 ──< N admin_audit_logs   (admin_id → users.id)
```

## users — 회원 (사용자 / 사장님 / 관리자)

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `email` | VARCHAR(50) | Y |  | 이메일. 이메일 가입자는 필수, 소셜 가입자는 제공 시에만 |
| `name` | VARCHAR(10) |  |  | 닉네임 |
| `phone` | VARCHAR(11) | Y |  | 휴대폰 번호, 숫자만 (01012345678) |
| `role` | ENUM('USER','MERCHANT','ADMIN') |  | 'USER' | 역할 |
| `status` | ENUM('ACTIVE','INACTIVE') |  | 'ACTIVE' | 상태 |
| `password` | CHAR(60) | Y |  | 이메일 로그인 비밀번호 (bcrypt). 소셜 가입자는 NULL |
| `failed_login_count` | TINYINT UNSIGNED |  | 0 | 연속 로그인 실패 횟수. 5회 실패 시 잠그고 0으로 초기화 |
| `locked_until` | DATETIME | Y |  | 로그인 잠금 해제 일시 (10분) |
| `last_login_at` | DATETIME | Y |  | 마지막 로그인 |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `updated_at` | DATETIME |  | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 수정 일시 |
| `deleted_at` | DATETIME | Y |  | 삭제 일시 (소프트 삭제) |

- UNIQUE `uq_users_email` (email). NULL은 여러 행 허용. 소셜 가입 시 이미 쓰는 이메일이면 이메일 없이 가입
- INDEX `idx_users_role` (role)

## user_social_info — 소셜 로그인 연결 정보 (회원 1 : N 소셜 계정)

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `user_id` | INT UNSIGNED |  |  | users.id |
| `provider` | ENUM('KAKAO','NAVER','APPLE','GOOGLE') |  |  | 로그인 제공자 |
| `provider_user_id` | VARCHAR(50) |  |  | 제공자 회원번호 (애플은 44자 안팎) |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `updated_at` | DATETIME |  | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 수정 일시 |
| `deleted_at` | DATETIME | Y |  | 삭제 일시 (소프트 삭제) |

- UNIQUE `uq_user_social_info_provider` (provider, provider_user_id)
- INDEX `idx_user_social_info_user_id` (user_id)
- FK `fk_user_social_info_user`: user_id → users.id

## stores — 가게

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `user_id` | INT UNSIGNED |  |  | 사장님 users.id |
| `name` | VARCHAR(100) |  |  | 가게 이름 |
| `business_no` | CHAR(10) |  |  | 사업자등록번호, 숫자만 |
| `ceo_name` | VARCHAR(10) |  |  | 대표자명 |
| `phone` | VARCHAR(12) |  |  | 가게 연락처, 숫자만 |
| `business_hours` | VARCHAR(100) | Y |  | 영업시간, 자유 입력 (평일 10:00~21:00, 일요일 휴무). "지금 영업 중" 같은 기능이 생기면 구조화 |
| `zip_code` | CHAR(5) |  |  | 우편번호 |
| `road_address` | VARCHAR(80) |  |  | 도로명 주소 |
| `jibun_address` | VARCHAR(80) | Y |  | 지번 주소 |
| `address_detail` | VARCHAR(40) | Y |  | 상세 주소 |
| `region_code` | CHAR(10) | Y |  | 가게가 있는 법정동 regions.code. 주소 변환 응답의 법정 코드로 채우며, 없거나 regions에 없으면 NULL |
| `latitude` | DECIMAL(10,7) |  |  | 위도 |
| `longitude` | DECIMAL(10,7) |  |  | 경도 |
| `status` | ENUM('ACTIVE','INACTIVE') |  | 'ACTIVE' | 상태 |
| `created_by` | INT UNSIGNED | Y |  | 생성자 users.id |
| `updated_by` | INT UNSIGNED | Y |  | 수정자 users.id |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `updated_at` | DATETIME |  | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 수정 일시 |
| `deleted_at` | DATETIME | Y |  | 삭제 일시 (소프트 삭제) |

- UNIQUE `uq_stores_business_no` (business_no)
- INDEX `idx_stores_user_id` (user_id). 한 회원이 가게 여러 개를 둔다(앱에서 지우지 않은 가게 5개까지).
- INDEX `idx_stores_location` (latitude, longitude)
- FK `fk_stores_user`: user_id → users.id
- FK `fk_stores_region`: region_code → regions.code

## categories — 업종

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | SMALLINT UNSIGNED AI |  |  | PK |
| `code` | VARCHAR(20) |  |  | 코드 (fitness, mart ...) |
| `name` | VARCHAR(10) |  |  | 이름 (운동, 마트 ...) |
| `icon` | VARCHAR(30) | Y |  | 아이콘 이름 |
| `sort_order` | SMALLINT UNSIGNED |  | 0 | 정렬 순서 |
| `is_active` | TINYINT UNSIGNED |  | 1 | 사용 여부 (1/0) |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `updated_at` | DATETIME |  | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 수정 일시 |
| `deleted_at` | DATETIME | Y |  | 삭제 일시 (소프트 삭제) |

- UNIQUE `uq_categories_code` (code)

## regions — 법정동 읍면동 (서비스 지역 선택)

선택은 전국(`is_active`), 전단 등록은 오픈 동네(`is_open`)만. 오픈 동네를 닫아도 이미 게시된 전단은 끝날 때까지 보인다.

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `code` | CHAR(10) |  |  | PK. 법정동코드 |
| `sido` | VARCHAR(20) |  |  | 시도 (대전광역시) |
| `sigungu` | VARCHAR(20) | Y |  | 시군구 (유성구, 청주시 흥덕구). 세종특별자치시처럼 시군구가 없으면 NULL |
| `dong` | VARCHAR(20) |  |  | 읍면동 (봉명동) |
| `is_active` | TINYINT UNSIGNED |  | 1 | 고를 수 있는 동 (1/0). 사용자 동네 선택·가게 추천에는 1인 행만 나온다 |
| `is_open` | TINYINT UNSIGNED |  | 0 | 오픈 동네 (1/0). 사장님은 1인 동에만 전단을 걸 수 있다. 관리자 화면에서 바꾼다 |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `updated_at` | DATETIME |  | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 수정 일시 |
| `deleted_at` | DATETIME | Y |  | 폐지 일시. 법정동코드 파일에서 폐지된 동 |

- INDEX `idx_regions_active` (is_active, sido, sigungu)
- INDEX `idx_regions_open` (is_open)
- 리(里) 단위는 넣지 않는다.
- 데이터: 국토교통부 법정동코드 파일(공공데이터포털)을 `scripts/generate_regions_sql.py`로 변환한 `backend/src/main/resources/db/regions.sql`. 파일을 새로 받으면 같은 방법으로 다시 만들어 적용한다.
- 동 중심 좌표는 법정동코드 파일에 없어 아직 컬럼을 두지 않는다.

## leaflets — 전단

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `store_id` | INT UNSIGNED |  |  | stores.id |
| `category_id` | SMALLINT UNSIGNED |  |  | categories.id |
| `title` | VARCHAR(40) |  |  | 혜택 제목 |
| `summary` | VARCHAR(20) |  |  | 카드에 크게 보이는 한 줄 (체험 무료) |
| `description` | VARCHAR(1000) | Y |  | 혜택 상세 내용 |
| `link_url` | VARCHAR(200) | Y |  | 사장님 링크 |
| `status` | ENUM('DRAFT','PENDING','APPROVED','REJECTED','HIDDEN') |  | 'DRAFT' | 상태. 예약/게시 중/마감은 start_at, end_at으로 계산 |
| `start_at` | DATETIME |  |  | 게시 시작 (미래면 예약) |
| `end_at` | DATETIME |  |  | 게시 종료 |
| `view_count` | INT UNSIGNED |  | 0 | 조회 수 (표시용 누적) |
| `save_count` | INT UNSIGNED |  | 0 | 저장 수 (표시용 누적) |
| `approved_at` | DATETIME | Y |  | 최종 승인 일시 |
| `hidden_at` | DATETIME | Y |  | 내린 일시 |
| `created_by` | INT UNSIGNED | Y |  | 생성자 users.id |
| `updated_by` | INT UNSIGNED | Y |  | 수정자 users.id |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `updated_at` | DATETIME |  | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 수정 일시 |
| `deleted_at` | DATETIME | Y |  | 삭제 일시 (소프트 삭제) |

- INDEX `idx_leaflets_store_id` (store_id)
- INDEX `idx_leaflets_category_id` (category_id)
- INDEX `idx_leaflets_status_period` (status, start_at, end_at)
- FK `fk_leaflets_store`: store_id → stores.id
- FK `fk_leaflets_category`: category_id → categories.id

## leaflet_regions — 전단 노출 동네

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `leaflet_id` | INT UNSIGNED |  |  | PK. leaflets.id |
| `region_code` | CHAR(10) |  |  | PK. 노출 동네 regions.code. 전단당 1~4곳, 오픈 동네만 |

- INDEX `idx_leaflet_regions_region_code` (region_code) — 동별 전단 목록 조회에 사용
- FK `fk_leaflet_regions_leaflet`: leaflet_id → leaflets.id
- FK `fk_leaflet_regions_region`: region_code → regions.code

## leaflet_attachments — 전단 이미지

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `leaflet_id` | INT UNSIGNED |  |  | leaflets.id |
| `file_type` | ENUM('ORIGINAL','THUMBNAIL','DETAIL') |  |  | 원본 / 썸네일 / 상세 |
| `file_name` | VARCHAR(100) |  |  | 업로드한 원래 파일명 |
| `file_path` | VARCHAR(100) |  |  | 서버 저장 경로 (나중에 S3로 옮기면 S3 키로 사용) |
| `file_ext` | VARCHAR(5) |  |  | 확장자 (jpg, png, webp) |
| `mime_type` | VARCHAR(30) |  |  | image/jpeg ... |
| `file_size` | INT UNSIGNED |  |  | 바이트 |
| `width` | SMALLINT UNSIGNED | Y |  | 가로 px |
| `height` | SMALLINT UNSIGNED | Y |  | 세로 px |
| `sort_order` | TINYINT UNSIGNED |  | 0 | 정렬 순서 |
| `created_by` | INT UNSIGNED | Y |  | 생성자 users.id |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |
| `deleted_at` | DATETIME | Y |  | 삭제 일시 (소프트 삭제) |

- INDEX `idx_leaflet_attachments_leaflet_id` (leaflet_id)
- FK `fk_leaflet_attachments_leaflet`: leaflet_id → leaflets.id

## leaflet_reviews — 전단 심사 이력 (요청 1건 = 1행)

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `leaflet_id` | INT UNSIGNED |  |  | leaflets.id |
| `status` | ENUM('PENDING','APPROVED','REJECTED','CANCELED') |  | 'PENDING' | 심사 상태. CANCELED는 사장님이 요청을 취소한 경우 |
| `reject_reason_code` | ENUM('PERIOD_MISSING','BLURRY_IMAGE','MISMATCH','EXAGGERATED','WRONG_CATEGORY','ETC') | Y |  | 반려 사유 |
| `reject_memo` | VARCHAR(200) | Y |  | 사장님에게 보내는 추가 설명 |
| `requested_by` | INT UNSIGNED |  |  | 요청자 users.id |
| `requested_at` | DATETIME |  | CURRENT_TIMESTAMP | 요청 일시 |
| `reviewed_by` | INT UNSIGNED | Y |  | 처리 관리자 users.id |
| `reviewed_at` | DATETIME | Y |  | 처리 일시 |

- INDEX `idx_leaflet_reviews_leaflet_id` (leaflet_id)
- INDEX `idx_leaflet_reviews_status` (status, requested_at)
- FK `fk_leaflet_reviews_leaflet`: leaflet_id → leaflets.id

## leaflet_saves — 사용자가 저장한 전단

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `leaflet_id` | INT UNSIGNED |  |  | leaflets.id |
| `user_id` | INT UNSIGNED |  |  | users.id |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |

- UNIQUE `uq_leaflet_saves_user_leaflet` (user_id, leaflet_id)
- INDEX `idx_leaflet_saves_leaflet_id` (leaflet_id)
- FK `fk_leaflet_saves_leaflet`: leaflet_id → leaflets.id
- FK `fk_leaflet_saves_user`: user_id → users.id

## leaflet_issues — 잘못된 정보 알리기

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `leaflet_id` | INT UNSIGNED |  |  | leaflets.id |
| `user_id` | INT UNSIGNED | Y |  | 알린 사용자 (로그인 시) |
| `device_id` | CHAR(36) |  |  | 익명 기기 ID (UUID) |
| `reason_code` | ENUM('CLOSED','EXPIRED','FALSE_INFO','INAPPROPRIATE','ETC') |  |  | 폐업 / 혜택 종료 / 내용이 달라요 / 부적절 / 기타 |
| `detail` | VARCHAR(300) | Y |  | 추가 설명 |
| `status` | ENUM('RECEIVED','HANDLED','DISMISSED') |  | 'RECEIVED' | 처리 상태 |
| `handled_by` | INT UNSIGNED | Y |  | 처리 관리자 users.id |
| `handled_at` | DATETIME | Y |  | 처리 일시 |
| `handle_memo` | VARCHAR(200) | Y |  | 처리 메모 |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |

- INDEX `idx_leaflet_issues_leaflet_id` (leaflet_id)
- INDEX `idx_leaflet_issues_status` (status, created_at)
- FK `fk_leaflet_issues_leaflet`: leaflet_id → leaflets.id

## store_suggestions — 빈 동네에서 이웃이 남긴 가게 추천

운영팀이 대신 등록할 가게와 다음에 열 동네를 고르는 데 쓴다. 비로그인도 남길 수 있고 기기마다 하루 5건까지 받는다.

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `region_code` | CHAR(10) |  |  | 추천한 동 regions.code |
| `store_name` | VARCHAR(50) |  |  | 가게 이름 (앞뒤 공백 제거) |
| `memo` | VARCHAR(200) | Y |  | 메모 |
| `user_id` | INT UNSIGNED | Y |  | 추천한 회원 (로그인 시). FK 없음 |
| `device_id` | CHAR(36) |  |  | 익명 기기 ID (UUID) |
| `status` | ENUM('RECEIVED','CONTACTED','REGISTERED','DISMISSED') |  | 'RECEIVED' | 받음 / 연락함 / 등록됨 / 제외 |
| `handled_by` | INT UNSIGNED | Y |  | 마지막으로 상태를 바꾼 관리자 users.id |
| `handled_at` | DATETIME | Y |  | 마지막 상태 변경 일시 |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 추천 일시 |

- INDEX `idx_store_suggestions_device` (device_id, created_at): 하루 건수 제한
- INDEX `idx_store_suggestions_region` (region_code, status)
- FK `fk_store_suggestions_region`: region_code → regions.code

## leaflet_events — 노출/조회/클릭 원본 기록 (90일 보관, FK 없음)

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED AI |  |  | PK (쌓이는 양이 많아 BIGINT) |
| `event_id` | CHAR(36) |  |  | 앱이 만든 UUID, 재전송 중복 방지 |
| `leaflet_id` | INT UNSIGNED |  |  | leaflets.id |
| `store_id` | INT UNSIGNED |  |  | stores.id |
| `event_type` | ENUM('IMPRESSION','VIEW','SAVE','UNSAVE','CALL','DIRECTIONS','SHARE','URL_CLICK') |  |  | 이벤트 종류 |
| `device_id` | CHAR(36) |  |  | 익명 기기 ID (UUID) |
| `user_id` | INT UNSIGNED | Y |  | 로그인 사용자 |
| `source` | ENUM('HOME','CATEGORY','SEARCH','SHARE_LINK','SAVED','STORE_PAGE') | Y |  | 어디서 봤는지 |
| `distance_m` | SMALLINT UNSIGNED | Y |  | 가게까지 거리, 100m 단위 |
| `platform` | ENUM('WEB','IOS','ANDROID') |  |  | 플랫폼 |
| `occurred_at` | DATETIME |  | CURRENT_TIMESTAMP | 발생 일시 |

- UNIQUE `uq_leaflet_events_event_id` (event_id)
- INDEX `idx_leaflet_events_leaflet` (leaflet_id, occurred_at)
- INDEX `idx_leaflet_events_store` (store_id, occurred_at)

## terms — 약관 버전

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | SMALLINT UNSIGNED AI |  |  | PK |
| `type` | ENUM('SERVICE','PRIVACY','LOCATION','MARKETING','OWNER_SERVICE') |  |  | 약관 종류 |
| `version` | VARCHAR(10) |  |  | 버전 (1.0) |
| `title` | VARCHAR(50) |  |  | 제목 |
| `content_url` | VARCHAR(200) |  |  | 약관 원문 주소 |
| `is_required` | TINYINT UNSIGNED |  | 1 | 필수 여부 (1/0) |
| `effective_at` | DATETIME |  |  | 시행 일시 |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |

- UNIQUE `uq_terms_type_version` (type, version)

## terms_agreements — 약관 동의 이력

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `user_id` | INT UNSIGNED |  |  | users.id |
| `terms_id` | SMALLINT UNSIGNED |  |  | terms.id |
| `agreed` | TINYINT UNSIGNED |  |  | 동의 여부 (1/0) |
| `agreed_at` | DATETIME |  |  | 동의 일시 |
| `withdrawn_at` | DATETIME | Y |  | 철회 일시 |
| `ip` | VARCHAR(45) |  |  | IP (IPv6 최대 45자) |
| `user_agent` | VARCHAR(300) | Y |  | 브라우저/앱 정보 |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |

- INDEX `idx_terms_agreements_user_id` (user_id)
- INDEX `idx_terms_agreements_terms_id` (terms_id)
- FK `fk_terms_agreements_user`: user_id → users.id
- FK `fk_terms_agreements_terms`: terms_id → terms.id

## admin_audit_logs — 관리자 처리 기록

| 컬럼 | 타입 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | INT UNSIGNED AI |  |  | PK |
| `admin_id` | INT UNSIGNED |  |  | 관리자 users.id |
| `action` | VARCHAR(30) |  |  | LEAFLET_APPROVE, STORE_SUSPEND ... |
| `target_type` | VARCHAR(20) |  |  | LEAFLET, STORE, USER, ISSUE |
| `target_id` | INT UNSIGNED |  |  | 대상 id |
| `before_data` | JSON | Y |  | 변경 전 |
| `after_data` | JSON | Y |  | 변경 후 |
| `ip` | VARCHAR(45) |  |  | IP |
| `created_at` | DATETIME |  | CURRENT_TIMESTAMP | 생성 일시 |

- INDEX `idx_admin_audit_logs_admin_id` (admin_id)
- INDEX `idx_admin_audit_logs_target` (target_type, target_id)
- FK `fk_admin_audit_logs_admin`: admin_id → users.id

## 기존 DB에 적용

`schema.sql`은 새 DB용이다. 이미 만든 DB에는 아래를 순서대로 실행한다. 업종 초기 데이터는 `backend/src/main/resources/db/categories.sql`로 넣는다.

```sql
ALTER TABLE leaflets DROP COLUMN radius_m;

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

ALTER TABLE stores
    ADD COLUMN region_code CHAR(10) NULL AFTER address_detail,
    ADD CONSTRAINT fk_stores_region FOREIGN KEY (region_code) REFERENCES regions (code);

ALTER TABLE leaflet_reviews
    MODIFY COLUMN status ENUM ('PENDING','APPROVED','REJECTED','CANCELED') NOT NULL DEFAULT 'PENDING';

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
```

## 나중에 추가할 것

| 시점 | 내용 |
|---|---|
| 사업자 진위확인 도입 시 | `stores`에 `opened_on`(개업일), `verify_status`, `verified_at` 추가. 국세청 진위확인 API는 대표자명 + 개업일이 필요 |
| S3 전환 시 | `leaflet_attachments.file_path`를 S3 키로 그대로 사용. 서버 파일을 같은 경로로 업로드하면 DB 수정 없이 전환 가능 |
