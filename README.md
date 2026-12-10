# Dongjeon

## 프로젝트 소개

동네 가게 전단지를 모아 보여 주는 서비스입니다.

## 기술 스택

### Backend

- Java 17
- Spring Boot 4.1
- MySQL
- JPA
- Spring Security / JWT / OAuth2 Client(카카오 로그인)

### Frontend

- React
- Vite
- TypeScript
- Tailwind CSS
- shadcn/ui

## 프로젝트 구조

```
dongjeon/
├── backend/    # Spring Boot 백엔드
└── frontend/   # React 프론트엔드
```

## 실행

### Backend (포트 8078)

1. MySQL 에 `dongjeon` 데이터베이스를 만들고 `backend/src/main/resources/db/schema.sql` 을 적용합니다.
   이어서 같은 폴더의 `regions.sql`(전국 법정동 읍면동)을 적용합니다. 새 법정동코드 파일로 다시 만드는 방법은 `scripts/generate_regions_sql.py` 상단 설명을 따릅니다.
2. `backend/src/main/resources/application-local.example.yaml` 을 같은 폴더의 `application-local.yaml` 로 복사하고(git 에서 제외), `backend/.env.example` 을 `backend/.env` 로 복사해 값을 채웁니다. 같은 이름의 OS 환경변수가 있으면 그 값이 우선합니다.
3. 실행합니다. 프로필은 `SPRING_PROFILES_ACTIVE` 로 고르며 기본값은 `local` 입니다(`application-{profile}.yaml`).

```
./gradlew :backend:bootRun
```

설정 파일은 공통 값을 `application.yaml` 에, 환경마다 다른 값을 `application-{profile}.yaml` 에 둡니다. `.env` 파일은 `local` 프로필만 읽으며, 실행 디렉터리 기준이라 `bootRun` 에서는 `backend/.env` 가 쓰입니다. IDE 에서 실행할 때는 작업 디렉터리를 `backend` 로 지정합니다. `dev`·`prod` 는 `.env` 를 직접 읽지 않고, Docker 로 배포할 때 서버의 `.env` 가 넣어 주는 환경변수만 씁니다.

| 환경변수 | 필수 | 설명 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | | `local`, `dev`, `prod`. 기본값 `local`. `dev`·`prod` 에서는 `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `APP_FRONTEND_URL`, `CORS_ALLOWED_ORIGINS` 도 필수 |
| `DB_PASSWORD` | O | MySQL 비밀번호 |
| `JWT_SECRET` | O | Base64 로 인코딩한 32바이트 이상 키 (`openssl rand -base64 32`) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` | | `local` 기본값 `localhost`, `3306`, `dongjeon`, `root`. `DB_PORT` 는 모든 환경에서 기본값 `3306` |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | `dev`·`prod` 에서 O | 카카오 개발자 콘솔의 REST API 키와 Client Secret. REST API 키는 가게 주소 좌표 변환에도 쓴다. 환경마다 카카오 앱이 달라 프로필 파일에서 읽는다 |
| `FILE_STORAGE_DIR` | `dev`·`prod` 에서 O | 업로드 사진을 저장하는 폴더. 컨테이너 재시작에도 남도록 볼륨 경로를 지정한다. `local` 기본값 `./uploads` (실행 디렉터리 기준) |
| `APP_FRONTEND_URL` | `dev`·`prod` 에서 O | 소셜 로그인 후 돌아갈 프론트 주소. `local` 기본값 `http://localhost:3012` |
| `CORS_ALLOWED_ORIGINS` | `dev`·`prod` 에서 O | `local` 기본값 `http://localhost:3012` |

서버 JVM 은 `Asia/Seoul` 시간대로 실행해야 합니다(`-Duser.timezone=Asia/Seoul` 또는 `TZ=Asia/Seoul`). 전단 노출 기간과 감사 시각이 JVM 기본 시간대를 따릅니다.

카카오 개발자 콘솔의 Redirect URI 에는 `http://localhost:8078/login/oauth2/code/kakao` 를 등록합니다.

### 관리자 계정과 샘플 데이터

관리자 계정을 만드는 화면은 없습니다. 먼저 이메일로 가입한 뒤 DB 에서 역할을 바꿉니다.

```sql
UPDATE users SET role = 'ADMIN' WHERE email = '<가입한 이메일>';
```

심사·업체 관리 화면을 확인할 샘플 데이터(사장님 4명, 가게 4곳, 전단 10개)는 스크립트로 만듭니다. 저장 폴더는 백엔드의 `FILE_STORAGE_DIR` 과 같아야 하고, 출력 SQL 은 `out/` 아래에 두어 저장소에 올라가지 않게 합니다.

```
python3 scripts/generate_sample_data.py backend/uploads scripts/out/sample.sql
```

만들어진 SQL 을 로컬 DB 에 적용합니다. `schema.sql`, `regions.sql`, `categories.sql` 을 먼저 적용해야 하며, `sample1`~`sample4@example.com` 회원과 그 가게·전단만 지우고 다시 넣으므로 여러 번 적용해도 같습니다. 날짜는 DB 세션의 `CURDATE()`/`NOW()` 기준이라 DB 시간대를 앱과 같은 Asia/Seoul 로 맞추고, 심사 처리자(`reviewed_by`)가 비지 않도록 ADMIN 계정을 만든 뒤에 적용합니다. 운영 DB 에는 적용하지 않습니다. 샘플 회원은 비밀번호가 없어 로그인할 수 없습니다. 게시 중인 샘플 전단에는 최근 14일의 조회·저장 기록(`leaflet_events`, `leaflet_saves`)도 함께 들어갑니다.

DB 작업은 `scripts/out/db-todo.md` 에 모아 순서대로 실행합니다. 이 파일은 git 에서 제외되며 손으로 관리합니다.

### Frontend (포트 3012)

`frontend/.env.example` 을 `frontend/.env` 로 복사한 뒤 실행합니다.

```
cd frontend
pnpm install
pnpm dev
```

휴대폰에서 LAN IP 주소로 접속해 확인하려면 HTTPS 또는 localhost 여야 합니다. 그렇지 않으면 `crypto.randomUUID` 와 위치 API 를 쓸 수 없어 저장이 실패하고 가까운순이 마감 임박순으로 돌아갑니다.
