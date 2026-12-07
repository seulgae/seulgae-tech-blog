# seulgae-tech-blog
슬개 기술 블로그. 카드 목록과 스크롤로 읽는 글 화면(블루 톤, 라이트·다크), 회원 등급, 댓글, 관리자 대시보드를 갖춘 Spring Boot + React 프로젝트입니다.

## 구조

```
backend/    Spring Boot API (패키지 com.seulgae.techblog)
  <도메인>/{controller, dto/request, dto/response, repository, service, service/impl}
  global/{exception, config, security}
  src/main/resources/db/migration   Flyway (V1 초기, V2 회원·댓글)
frontend/   React + Vite 화면 (홈 카드 목록·글 상세·글쓰기·로그인·관리자)
backup/posts-md/   글 md 원본 백업 (DB 가 원본, 재가져오기용)
deploy/     배포 스크립트·절차 (deploy/README.md)
docs/       설계 문서
```

주요 화면: `/`, `/posts/:slug`(글 상세, 예전 `/posts/:slug/read` 는 여기로 이동), `/write`, `/write/:slug`, `/login`, `/signup`, `/admin`, `/admin/members`, `/admin/posts`, `/admin/comments`.
테마(라이트·다크)만 브라우저 localStorage(`theme`)에 저장합니다. DB 테이블은 `tb_blog_<이름>` 규칙(V3)입니다.

## 회원 등급

| 등급 | 이름 | 할 수 있는 일 |
|---|---|---|
| 1 | 일반 | 글 읽기, 댓글·대댓글(1단계, 2000자 이하) 작성, 본인 댓글 삭제 |
| 2 | 운영자 | 일반 + 글 작성·수정(서식 도구·문서 틀·미리보기) |
| 3 | 관리자 | 운영자 + 회원 승인·거절·정지·등급 변경, 글·댓글 관리, 대시보드 |

상태는 `PENDING`/`ACTIVE`/`REJECTED`/`SUSPENDED` 이며 `ACTIVE` 만 로그인할 수 있습니다.

## 가입 → 승인 흐름

1. `/signup` 에서 가입 신청(아이디, 비밀번호·확인, 이메일, 이름, 가입경로). 상태는 `PENDING` 이고 승인 대기 안내가 보입니다.
2. 관리자가 `/admin/members` 에서 승인하면 `ACTIVE`(등급 1)가 되어 로그인할 수 있습니다. 거절은 `REJECTED`.
3. 필요하면 관리자가 등급을 2(운영자)로 올립니다.

## 실행 방법

개발 DB 환경변수를 불러온 뒤 실행합니다(자세한 DB 준비는 [deploy/README.md](deploy/README.md)).

```powershell
. .\deploy\dev-env.ps1
cd backend; .\gradlew.bat bootRun        # API 127.0.0.1:8080
cd frontend; npm install; npm run dev    # 화면 localhost:5173
```

테스트·빌드:

```powershell
cd backend; .\gradlew.bat test           # DB 없는 단위 테스트
cd backend; .\gradlew.bat dbTest         # DB 테스트 (TEST_DB_URL 필요)
cd frontend; npm test; npm run build
```

관리자 계정 생성(비밀번호는 콘솔 입력, 새 계정은 이메일·이름 필요):

```powershell
java -jar build\libs\techblog.jar --spring.profiles.active=local,create-admin --spring.main.web-application-type=none --admin.username=seulgae --admin.email=me@example.com --admin.name=슬개
```

## md 백업과 재가져오기

글 md 원본은 `backup/posts-md/` 에 백업으로만 두며 DB 가 원본입니다. 다시 DB 로 가져오려면(이미 있는 slug 는 건너뜀, 작성자는 첫 활성 관리자라 관리자 계정이 먼저 필요):

```powershell
cd backend; .\gradlew.bat bootJar
java -jar build\libs\techblog.jar --spring.profiles.active=local,import --spring.main.web-application-type=none --import.dir=..\backup\posts-md
```

## 배포 전 확인

- [ ] `./gradlew dbTest` 를 TEST_DB_URL(테스트 DB)에 대해 실행해 전부 통과 (V2 마이그레이션 포함)
- [ ] `./gradlew test`, `npm test`, `npm run build` 통과
- [ ] 실제 시나리오 점검: 가입 → 관리자 승인 → 댓글/대댓글 → 운영자 승격 → 문서 틀로 글 작성 → 글 상세(모바일/데스크톱) → 인쇄 미리보기 → 대시보드 수치 확인
