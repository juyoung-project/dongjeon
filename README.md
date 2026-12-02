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
2. `backend/src/main/resources/application-local.yaml.example` 을 같은 폴더의 `application-local.yaml` 로 복사합니다.
3. 환경변수를 설정하고 실행합니다.

```
./gradlew :backend:bootRun
```

| 환경변수 | 필수 | 설명 |
|---|---|---|
| `DB_PASSWORD` | O | MySQL 비밀번호 |
| `JWT_SECRET` | O | Base64 로 인코딩한 32바이트 이상 키 (`openssl rand -base64 32`) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` | | 기본값 `localhost`, `3306`, `dongjeon`, `root` |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | 카카오 로그인 시 | 카카오 개발자 콘솔의 REST API 키와 Client Secret |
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
