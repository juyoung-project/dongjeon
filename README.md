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
2. `backend/.env.example` 을 `backend/.env` 로 복사해 값을 채웁니다. 같은 이름의 OS 환경변수가 있으면 그 값이 우선합니다.
3. 실행합니다. 프로필은 `SPRING_PROFILES_ACTIVE` 로 고르며 기본값은 `local` 입니다(`application-{profile}.yaml`).

```
./gradlew :backend:bootRun
```

`.env` 는 실행 디렉터리 기준으로 읽으므로 `bootRun` 에서는 `backend/.env` 가 쓰입니다. IDE 에서 실행할 때는 작업 디렉터리를 `backend` 로 지정합니다.

| 환경변수 | 필수 | 설명 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | | `local`, `dev`, `prod`. 기본값 `local`. `prod` 에서는 `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `APP_FRONTEND_URL`, `CORS_ALLOWED_ORIGINS` 도 필수 |
| `DB_PASSWORD` | O | MySQL 비밀번호 |
| `JWT_SECRET` | O | Base64 로 인코딩한 32바이트 이상 키 (`openssl rand -base64 32`) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` | | 기본값 `localhost`, `3306`, `dongjeon`, `root` |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | 카카오 로그인 시 | 카카오 개발자 콘솔의 REST API 키와 Client Secret. REST API 키는 가게 주소 좌표 변환에도 쓴다 |
| `APP_FRONTEND_URL` | | 소셜 로그인 후 돌아갈 프론트 주소. 기본값 `http://localhost:3012` |
| `CORS_ALLOWED_ORIGINS` | | 기본값 `http://localhost:3012` |

카카오 개발자 콘솔의 Redirect URI 에는 `http://localhost:8078/login/oauth2/code/kakao` 를 등록합니다.

### Frontend (포트 3012)

`frontend/.env.example` 을 `frontend/.env` 로 복사한 뒤 실행합니다.

```
cd frontend
pnpm install
pnpm dev
```
