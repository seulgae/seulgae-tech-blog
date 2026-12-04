# 슬개 기술 블로그 이전 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 포트폴리오의 정적 블로그를 홈서버에서 도는 독립 블로그(관리자 글쓰기·수정·삭제)로 옮기고, 포트폴리오에서 블로그를 걷어 낸다.

**Architecture:** `backend/`(Spring Boot, PostgreSQL `techblog`, 세션 로그인)와 `frontend/`(React·Vite, Nginx가 정적 파일 서빙 + `/api` 프록시)를 한 저장소에 둔다. GitHub Actions가 테스트 후 GHCR 이미지를 게시하고, Tailscale 경유 강제 명령 SSH로 홈서버에 배포한다(오디세이와 같은 방식).

**Tech Stack:** Java 17, Gradle, Spring Boot 4.1.3(오디세이와 동일), Spring Security, Spring Data JPA, Flyway, PostgreSQL 18 / React 19, Vite, react-router-dom, react-markdown + remark-gfm + rehype-slug, Vitest / Docker Compose, Nginx, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-05-tech-blog-migration-design.md`

## Global Constraints

- 공개 주소 `https://seulgae-lab.tail2fcf41.ts.net:10000` → 서버 `127.0.0.1:18086`. 웹 컨테이너는 127.0.0.1에만 바인딩.
- DB `techblog`, 앱 역할 `techblog_app`, 외부 Docker 네트워크 `lab-infra`.
- 쓰기 API는 `ROLE_ADMIN`만. 회원가입 없음.
- 글 주소 `/posts/<slug>`, slug = 원본 md 파일명.
- 삭제는 `deleted_at` 기록(소프트 삭제).
- 커밋 메시지: `[YYYYMMDD]제목` + 빈 줄 없이 `- 세부내용` 줄, Co-Authored-By 줄 없음.
- 비밀값(DB 비밀번호, 관리자 비밀번호, SSH 키)은 저장소에 넣지 않는다.
- 브랜치: `develop`(개발, 작업은 여기서 커밋·푸시)과 `main`(운영). CI는 두 브랜치 push·PR에서 돌고, 이미지 게시와 운영 배포는 `main` push에서만 한다(오디세이와 동일).
- 환경 순서: 먼저 `ssh dev`(개발 VM 192.168.250.10)의 공용 PostgreSQL에 `techblog` DB·역할을 만들고 개발 PC에서 앱을 그 DB에 붙여 Task 1~4를 끝낸다. 그다음 `ssh prd`(운영)에 Task 5로 배포한다.
- DB 역할은 오디세이처럼 둘로 나눈다: `techblog_migrator`(Flyway, 스키마 소유), `techblog_app`(DML만). 개발 PC 비밀번호 파일은 `%USERPROFILE%\.config\seulgae-tech-blog\{techblog_app,techblog_migrator}.password`, 환경 변수는 `deploy/dev-env.ps1`이 읽는다(`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_MIGRATOR_USERNAME`, `DB_MIGRATOR_PASSWORD`).
- 테스트 DB: Testcontainers 대신 환경 변수 `TEST_DB_URL`이 가리키는 PostgreSQL을 쓴다. CI는 `postgres:18.7` 서비스 컨테이너, 로컬은 dev VM의 `techblog_test` DB. (이 PC에는 Docker가 없다.)
- 실행 방식: Native(이 세션에서 직접 구현, 끝에 전체 검토 1회). 서버에서 sudo가 필요한 명령은 내가 정리하고 사용자가 실행한다.

## Review Focus

- 로그인 안 한 요청의 POST/PUT/DELETE → 401, CSRF 토큰 없는 관리자 요청 → 403. (Task 2 테스트)
- 이미 있는 slug로 새 글 작성 → 409, slug에 `/`·공백·대문자 → 400. (Task 2 테스트)
- 삭제한 글의 상세 조회 → 404, 같은 slug로 다시 작성 → 409 유지(복구 경로 보존). (Task 2 테스트)
- import 두 번 실행 → 두 번째는 0건 추가, 106건 그대로. (Task 4 테스트)
- 본문 코드블록 안의 `/blog/` 문자열은 바꾸지 않는다. 링크 문법 `](/blog/...)`만 바꾼다. (Task 4 테스트)

---

### Task 1: 백엔드 골격, DB 스키마, 계정

**Files:**
- Create: `backend/build.gradle`, `backend/settings.gradle`, Gradle wrapper, `backend/src/main/java/io/github/seulgae/techblog/TechBlogApplication.java`
- Create: `backend/src/main/resources/application.yml`, `db/migration/V1__init.sql`
- Create: `backend/src/main/java/.../user/{User.java, UserRepository.java, AdminAccountCommand.java}`
- Test: `backend/src/test/java/.../SchemaTest.java`, `.../user/AdminAccountCommandTest.java`

**Interfaces:**
- Produces: 테이블 `users(id bigserial, username varchar(50) unique, password_hash varchar(100), role varchar(20), created_at timestamptz)`, `categories(id varchar(40) pk, group_id, group_label, label, sort_order int)`, `posts(id bigserial, slug varchar(120) unique, title varchar(200), summary varchar(500), body_md text, category_id fk, tags text[], created_at, updated_at, deleted_at timestamptz null)`.
- Produces: `AdminAccountCommand` — `create-admin` 프로필에서 username 인자와 콘솔 비밀번호 입력으로 BCrypt 계정 생성, 이미 있으면 비밀번호만 교체.

- [ ] Step 0: dev VM 준비 명령(`deploy/dev-db-setup.sql`, DB `techblog`·`techblog_test`, 역할 2개)을 사용자에게 전달 → 사용자가 `ssh dev`에서 실행, 비밀번호 파일 작성.
- [ ] Step 1: `SchemaTest` 작성 — `TEST_DB_URL` DB에 Flyway 후 세 테이블과 categories 시드 11건(`java, spring-mybatis, kafka-di, sql-tuning, redis-cache, sast-cwe, linux-ops, seulgae-odyssey, seulgae-tech-lab, home-server, project-review`)을 확인.
- [ ] Step 2: 실행해 실패 확인 — `./gradlew test` (프로젝트 없음/테이블 없음).
- [ ] Step 3: Gradle 프로젝트·`V1__init.sql`(시드 포함, group/label은 포트폴리오 `src/lib/posts.js`의 `CATEGORY_DEFINITIONS` 그대로) 작성.
- [ ] Step 4: `AdminAccountCommandTest` — 생성 후 `passwordEncoder.matches` 참, 재실행 시 행 1개 유지.
- [ ] Step 5: 구현 후 `./gradlew test` PASS.
- [ ] Step 6: 커밋.

### Task 2: 인증과 글 API

**Files:**
- Create: `.../security/SecurityConfig.java`, `.../auth/AuthController.java`, `.../auth/LoginAttemptLimiter.java`
- Create: `.../post/{Post.java, PostRepository.java, PostService.java, PostController.java, PostDto.java, PostRequest.java}`, `.../category/CategoryController.java`
- Test: `.../auth/AuthControllerTest.java`, `.../post/PostControllerTest.java`

**Interfaces:**
- Consumes: Task 1 테이블.
- Produces (JSON):
  - `GET /api/posts?category=&tag=&q=&page=0&size=20` → `{items:[PostSummary], page, size, total}`; `PostSummary{slug,title,summary,categoryId,tags[],createdAt,updatedAt}`, 최신순, 삭제 제외. `q`는 제목·요약·본문 ILIKE.
  - `GET /api/posts/{slug}` → `PostDetail{...PostSummary, bodyMd, prev{slug,title}|null, next{slug,title}|null}`.
  - `GET /api/categories` → `[{groupId,groupLabel,subs:[{id,label,count}]}]`.
  - `POST /api/posts` body `PostRequest{slug,title,summary,categoryId,tags[],bodyMd}` → 201 PostDetail. `PUT /api/posts/{slug}` 같은 body(slug 변경 불가) → 200. `DELETE /api/posts/{slug}` → 204.
  - `POST /api/auth/login {username,password}` → 200 `{username}` / 401; `POST /api/auth/logout` → 204; `GET /api/auth/me` → 200 `{username}` / 401.
  - CSRF: `CookieCsrfTokenRepository.withHttpOnlyFalse()`, 쿠키 `XSRF-TOKEN`, 헤더 `X-XSRF-TOKEN`.
  - 세션 쿠키 HttpOnly·Secure·SameSite=Lax. 같은 username 5회 연속 실패 시 15분 잠금(429).

- [ ] Step 1: `PostControllerTest` — 목록 페이지·필터·검색, 상세 prev/next, 그리고 Review Focus 1~3줄의 경우(401, 403, 409, 400 slug 규칙 `^[a-z0-9]+(-[a-z0-9]+)*$`, 삭제 후 404·재작성 409).
- [ ] Step 2: `AuthControllerTest` — 로그인 성공·실패, me, 로그아웃, 5회 실패 후 429.
- [ ] Step 3: 실패 확인 → 구현 → `./gradlew test` PASS.
- [ ] Step 4: 커밋.

### Task 3: 프런트엔드 (velog 형태)

**Files:**
- Create: `frontend/` Vite React 프로젝트. `src/api/client.js`, `src/auth/AuthContext.jsx`, `src/pages/{HomePage,PostPage,WritePage,LoginPage,NotFoundPage}.jsx`, `src/components/{Header,PostCard,CategoryFilter,Toc,MarkdownView,ThemeToggle}.jsx`, `src/styles/*.css`
- Create: `frontend/vite.config.js` (dev 서버 `/api` → `http://localhost:8080` 프록시)
- Test: `src/**/*.test.jsx` (Vitest + Testing Library, `fetch` 모킹)

**Interfaces:**
- Consumes: Task 2 JSON 계약 그대로.
- Produces: 라우트 `/`, `/posts/:slug`, `/write`, `/write/:slug`, `/login`, `*`.
- `client.js`: `api.get/post/put/delete(path, body)` — `credentials:"same-origin"`, 쓰기 요청에 `XSRF-TOKEN` 쿠키를 `X-XSRF-TOKEN`으로 실어 보냄, 401이면 `UnauthorizedError`.

- [ ] Step 1: 테스트 — 홈에 카드 렌더·카테고리 필터 클릭 시 `category=` 요청, 상세에 본문·목차(h2/h3)·관리자일 때만 수정·삭제 버튼, 삭제는 확인 대화 후 DELETE 호출하고 홈 이동, 글쓰기 화면은 편집 내용이 미리보기에 반영되고 출간 시 POST, 비로그인으로 `/write` 접근 시 `/login` 이동.
- [ ] Step 2: 실패 확인 → 구현. 디자인: 흰 배경·카드 그리드(4/3/2/1열 반응형), 강조색 `#12B886`, 본문 최대폭 768px, 오른쪽 sticky 목차(1200px 이상), 글쓰기는 좌우 50% 분할, 다크 테마.
- [ ] Step 3: `npm test`, `npm run build` PASS. 백엔드 로컬 기동 후 브라우저로 목록·상세·로그인·작성·수정·삭제 흐름 확인.
- [ ] Step 4: 커밋.

### Task 4: md 글 이전

**Files:**
- Create: `content/posts/*.md` (포트폴리오 `src/posts/` 106편 복사)
- Create: `.../importer/{MarkdownPostParser.java, LinkRewriter.java, PostImportCommand.java}`
- Test: `.../importer/{MarkdownPostParserTest, LinkRewriterTest, PostImportCommandTest}.java`

**Interfaces:**
- `MarkdownPostParser.parse(String fileName, String raw) -> ParsedPost{slug,title,summary,categoryId,tags,createdAt,bodyMd}` — `createdAt`은 frontmatter `createdAt`, 없으면 `date`의 00:00 +09:00. category 없으면 포트폴리오 `inferCategory` 규칙(`cwe-`→sast-cwe, `interview-`→project-review 등) 그대로.
- `LinkRewriter.rewrite(String md) -> String` — 코드블록·인라인 코드 밖의 `](/blog/<slug>...)`와 `](/blog)`만 `/posts/<slug>`, `/`로.
- `PostImportCommand` — `import` 프로필, 인자로 디렉터리, 이미 있는 slug는 건너뜀, 끝에 `imported=N skipped=M` 출력.

- [ ] Step 1: 테스트 — frontmatter 파싱, `createdAt` 대체 규칙, Review Focus 4·5줄(재실행 0건, 코드블록 보존).
- [ ] Step 2: 실패 확인 → 구현 → PASS.
- [ ] Step 3: 로컬 DB에 실제 106편 import → `imported=106 skipped=0`, 재실행 `imported=0 skipped=106`. 모든 글의 본문 안 `/posts/<slug>` 링크가 존재하는 slug인지 검사하는 테스트(`ContentLinkIntegrityTest`, `content/posts` 기준) PASS.
- [ ] Step 4: 커밋.

### Task 5: 컨테이너, CI/CD, 서버 준비

**Files:**
- Create: `backend/Dockerfile`, `frontend/Dockerfile`, `frontend/nginx.conf`
- Create: `deploy/compose.yaml`, `deploy/production.env.example`, `deploy/apply-release.sh`, `deploy/ssh-deploy-gateway.sh`, `deploy/bootstrap-prod-host.sh`, `deploy/README.md`
- Create: `.github/workflows/ci.yml`, `.github/workflows/deploy.yml`

**Interfaces:**
- 이미지: `ghcr.io/seulgae/seulgae-tech-blog-api:<sha>`, `ghcr.io/seulgae/seulgae-tech-blog-web:<sha>`.
- compose: 서비스 `api`(네트워크 `default`, `lab-infra`), `web`(`127.0.0.1:${TECHBLOG_WEB_PORT:-18086}:8080`). Flyway는 api 기동 시 실행.
- 게이트웨이: `SSH_ORIGINAL_COMMAND`가 `^deploy ([1-9][0-9]*) ([0-9a-f]{40})$`일 때만 `sudo -n /usr/local/sbin/techblog-apply-release <run> <sha>`.
- deploy.yml: 오디세이 `deploy.yml` 구조 그대로, 태그 `tag:techblog-ci`, 사용자 `techblog-deploy`, 변수 `DEPLOY_ENABLED`, `DEPLOY_TARGET=seulgae-lab`, `DEPLOY_HOST=seulgae-lab.tail2fcf41.ts.net`.

- [ ] Step 1: `docker compose -f deploy/compose.yaml config --quiet` 통과, 로컬에서 두 이미지 빌드·기동 후 `curl 127.0.0.1:18086/api/posts` 200.
- [ ] Step 2: ci.yml — frontend `npm ci && npm test && npm run build`, backend `./gradlew test`, main push일 때 GHCR 게시. 푸시 후 Actions 녹색 확인.
- [ ] Step 3: `deploy/README.md`에 사용자가 sudo로 실행할 서버 준비 명령 정리: `techblog-deploy` 사용자·authorized_keys 강제 명령, `/srv/techblog`, DB·역할 생성(`\password`), `production.env`, `create-admin` 실행, import 실행, `sudo tailscale funnel --bg --https=10000 http://127.0.0.1:18086`. GitHub secrets/vars 목록.
- [ ] Step 4: 사용자가 서버 준비 완료 → 첫 배포 → `https://seulgae-lab.tail2fcf41.ts.net:10000` 목록·상세·로그인·글쓰기 확인.
- [ ] Step 5: 커밋·푸시.

### Task 6: 포트폴리오에서 블로그 제거 (seulgae.github.io)

**Files:**
- Delete: `src/pages/Blog{Layout,ListPage,PostPage}.jsx`, `src/components/Blog{Header,Sidebar,Footer}.jsx`, `src/lib/posts.js`, `src/lib/posts.test.js`, `scripts/postMetaPlugin.js`, `src/styles/blog{,Dark,Layout}.css`, `src/posts/`
- Modify: `src/App.jsx`, `src/App.test.jsx`, `src/routes.js`, `vite.config.js`, `src/components/Footer.jsx`, `src/components/posters/AboutPoster.jsx`, `src/components/posters/ProjectsPoster.jsx`, `src/components/ProjectArchitecture.jsx`, `src/components/BillingArchitecture.jsx`, `src/components/ProjectRelatedPosts.jsx`, `src/data/profile.js`, `src/data/releases.js`(주석), 나머지 CSS의 블로그 선택자
- Create: `src/siteConfig.js`에 `techBlogUrl: "https://seulgae-lab.tail2fcf41.ts.net:10000"`

**Interfaces:**
- `paths.blog`, `paths.blogPost` 제거 → 외부 글 링크는 `techBlogPostUrl(slug) = ${techBlogUrl}/posts/${slug}` (`src/routes.js`), 새 탭.

- [ ] Step 1: `App.test.jsx`에 `/blog`가 404 화면인지, 푸터·소개에 "Tech Blog" 버튼이 없는지 테스트 추가 → 실패 확인.
- [ ] Step 2: 삭제·수정 → `npm test`, `npm run build` PASS, `grep -rn "paths.blog\|lib/posts\|/blog" src` 결과가 새 블로그 URL 외 0건.
- [ ] Step 3: 브라우저로 홈·프로젝트 상세의 글 링크가 새 블로그로 열리는지 확인.
- [ ] Step 4: main에 커밋·푸시(메모리 규칙: 메인 체크아웃에서 작업).

### Task 7: 포트폴리오 git 이력에서 블로그 파일 제거

- [ ] Step 1: 백업 `git bundle create C:\IdeaProjects\seulgae.github.io-before-blog-purge.bundle --all`, 열린 PR·다른 워크트리 확인.
- [ ] Step 2: **사용자에게 대상 경로·강제 푸시를 다시 확인받는다.**
- [ ] Step 3: 새 클론에서 `git filter-repo --invert-paths` 로 Task 6 삭제 경로 전부 + 블로그 전용 테스트 경로 제거.
- [ ] Step 4: `git log --all -- src/posts` 0건, 최신 트리가 Task 6 결과와 동일(`git diff` 없음), `npm test` PASS.
- [ ] Step 5: `git push --force origin main`, Pages 배포 성공 확인, 기존 로컬 체크아웃·워크트리를 새 이력으로 맞추는 방법 안내.
