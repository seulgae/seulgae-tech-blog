# 책 뷰어형 블로그 개편 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 벨로그식 블로그를 리디·교보형 책 뷰어 블로그로 바꾸고, 등급제 회원(일반/운영자/관리자)·댓글·관리자 대시보드를 붙이며, 백엔드를 과제 프로젝트식 패키지·주석으로 정리한다.

**Architecture:** 백엔드는 JPA 유지, 도메인별 `controller / dto.request / dto.response / repository / service / service.impl` 로 분리. 인증은 기존 세션+CSRF 유지, 세션엔 회원 id 만 두고 매 요청 DB 에서 등급·상태를 다시 읽는 필터로 권한을 만든다. 프런트는 독자 화면(서재·책 소개·뷰어)과 관리자 대시보드를 새로 작성하고 기존 컴포넌트·CSS 는 버린다.

**Tech Stack:** Spring Boot 3 + Spring Security + JPA + Flyway + PostgreSQL / React 19 + Vite + react-router 6 + react-markdown + Vitest(MSW 기반 `src/test/server.js`).

**Spec:** `docs/superpowers/specs/2026-12-07-book-reader-redesign-design.md`

## Global Constraints

- JPA 유지, MyBatis 도입 금지. 스키마 변경은 새 Flyway 파일(V2~)로만, V1 수정 금지.
- 등급 값: `1` 일반, `2` 운영자, `3` 관리자. 상태: `PENDING` / `ACTIVE` / `REJECTED` / `SUSPENDED`. ACTIVE 만 로그인.
- 회원 저장 필드: username, password_hash, email, name, signup_source (그 외 개인정보 금지).
- 대댓글은 1단계(부모의 parent_id 는 NULL 이어야 함), 댓글 본문 최대 2000자.
- slug 는 `^[a-z0-9]+(?:-[a-z0-9]+)*$`, 수정 불가, 삭제 후 재사용 불가.
- 모든 Java 타입 Javadoc: 한 줄 설명(“~한다/~이다.”) + `@author seulgae` + `@version 1.0, <변경 요약>` + `@see <타입 또는 "None">`. record 는 `@param`, public 메서드는 `@param/@return`, 구현 메서드는 `/** {@inheritDoc} */`. 테스트 클래스 포함.
- 응답 DTO 는 `*ResponseDTO` record + 정적 `builder()` (과제 프로젝트 `ReviewResponseDTO` 와 같은 fluent·chain 빌더. 블로그엔 Lombok 이 없으므로 Task 1 에서 `compileOnly`·`annotationProcessor` `org.projectlombok:lombok` 을 build.gradle 에 추가해 같은 방식으로 쓴다), 요청은 `*RequestDTO` record. 엔티티→DTO 변환은 `service/*ResponseAssembler` 정적 메서드.
- 프런트 URL: `/`, `/posts/:slug`(책 소개), `/posts/:slug/read`(뷰어), `/write`, `/write/:slug`, `/login`, `/signup`, `/admin`, `/admin/members`, `/admin/posts`, `/admin/comments`.
- 독서 설정·읽던 위치는 localStorage 키 `reader.settings`, `reader.progress.<slug>` (서버 저장 금지).
- DB 테스트는 기존처럼 `@Tag("db")` + `TEST_DB_URL` 환경변수.

## Review Focus

1. 정지·등급 하향된 회원이 이미 로그인된 세션으로 쓰기 요청 → 다음 요청에서 403/401. (Task 3 `suspendedMemberSessionIsRejectedOnNextRequest`)
2. 페이지 넘김 모드에서 한 페이지보다 긴 코드 블록 → 잘리지 않고 블록 안에서 스크롤. (Task 10 `long code block is capped and scrollable`)
3. 운영자가 남의 글 수정·삭제 시도, 또는 강등 후 본인 글 수정 → 403. (Task 4 `operatorCannotEditOthersPost`, `demotedAuthorCannotEditOwnPost`)
4. 대댓글에 다시 답글(2단계) 요청 → 400. (Task 5 `replyToReplyIsRejected`)
5. 마지막 ACTIVE 관리자 본인 강등·정지 → 409. (Task 6 `cannotDemoteLastAdmin`, `cannotSuspendSelf`)

---

### Task 1: 백엔드 패키지 재배치와 주석 정리 (동작 변경 없음)

**Files:**
- Move: `post/*` → `post/controller/PostController`, `post/dto/request/PostRequestDTO`, `post/dto/response/{PostSummaryResponseDTO, PostDetailResponseDTO, PostLinkResponseDTO, PostPageResponseDTO}`, `post/repository/{Post, PostRepository}`, `post/service/{PostService(interface), PostResponseAssembler}`, `post/service/impl/PostServiceImpl`
- Move: `category/*` → `category/controller/CategoryController`, `category/dto/response/CategoryResponseDTO`, `category/repository/{Category, CategoryRepository}`, `category/service/{CategoryService, CategoryResponseAssembler}`, `category/service/impl/CategoryServiceImpl`
- Move: `common/*`, `security/*` → `global/exception/{ApiException, ApiExceptionHandler}`, `global/config/ClockConfig`, `global/security/{SecurityConfig, PasswordConfig}`
- Move: `user/*`, `auth/*` → `member/...` 는 Task 3 에서 처리 (이 Task 에선 `user`, `auth` 그대로 두되 import 만 갱신)
- Delete: `post/PostDtos.java`
- Test: 기존 테스트를 같은 하위 패키지로 이동

**Interfaces:**
- Produces: `PostService` 메서드 `PostPageResponseDTO list(PostListRequestDTO)`, `PostDetailResponseDTO get(String slug)`, `create(PostRequestDTO)`, `update(String slug, PostRequestDTO)`, `void delete(String slug)`. `PostListRequestDTO(String category, String tag, String q, int page, int size)` 는 `@ModelAttribute` 로 받는다.
- JSON 필드명은 기존과 동일(프런트·테스트 호환).

- [ ] **Step 1:** 클래스를 위 경로로 옮기고 PostDtos 를 개별 record 로 분리, 서비스를 interface+impl 로 나눈다. 모든 타입·메서드에 Global Constraints 의 Javadoc 형식 적용.
- [ ] **Step 2:** `cd backend && ./gradlew test` — 기존 테스트(비 db) 전부 PASS. `./gradlew dbTest` (TEST_DB_URL 설정 시) PASS.
- [ ] **Step 3:** Commit `[20261207]백엔드 도메인별 패키지 분리와 Javadoc 형식 통일`

### Task 2: V2 스키마 (회원 등급·상태, 글 작성자, 댓글)

**Files:**
- Create: `backend/src/main/resources/db/migration/V2__members_comments.sql`
- Modify: `backend/src/test/java/com/seulgae/techblog/db/SchemaTest.java`

SQL 요지:
- `users`: `ADD grade SMALLINT NOT NULL DEFAULT 1 CHECK (grade IN (1,2,3))`, `email VARCHAR(254)`, `name VARCHAR(50)`, `signup_source VARCHAR(100) NOT NULL DEFAULT ''`, `status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','ACTIVE','REJECTED','SUSPENDED'))`, `approved_at TIMESTAMPTZ`, `approved_by BIGINT REFERENCES users(id)`. 기존 행: `grade=3, status='ACTIVE', email=username||'@local.invalid', name=username, approved_at=now()`. 그 뒤 email·name `SET NOT NULL`, `email UNIQUE`, `DROP COLUMN role`.
- `posts`: `ADD author_id BIGINT REFERENCES users(id) ON DELETE RESTRICT`, 기존 글은 `(SELECT min(id) FROM users WHERE grade=3)` 로 채움(사용자 없으면 NULL 허용 유지 — 컬럼은 NULL 허용, 신규 글은 서비스에서 항상 채움).
- `comments`: spec 5.2 그대로 + `CHECK (char_length(body) <= 2000)`, 인덱스 `(post_id, created_at)`.

- [ ] **Step 1: 실패 테스트** `SchemaTest.v2AddsMemberColumnsAndComments`: information_schema 로 `users.grade/status/email/name/signup_source` 존재, `users.role` 없음, `posts.author_id`, `comments` 테이블 존재를 단언. `existingUserBecomesActiveAdmin`: V1 상태에서 넣은 사용자 → V2 후 grade=3, status='ACTIVE', email=`<username>@local.invalid`.
- [ ] **Step 2:** `./gradlew dbTest --tests '*SchemaTest*'` → FAIL.
- [ ] **Step 3:** V2 SQL 작성.
- [ ] **Step 4:** 테스트 PASS.
- [ ] **Step 5:** Commit.

### Task 3: member 도메인 — 가입·승인 대기·로그인·요청마다 권한 재확인

**Files:**
- Create: `member/controller/AuthController`, `member/dto/request/{SignupRequestDTO, LoginRequestDTO}`, `member/dto/response/MemberResponseDTO`, `member/repository/{Member, MemberRepository, MemberGrade, MemberStatus}`, `member/service/{MemberService, AuthService, MemberResponseAssembler, LoginAttemptLimiter}`, `member/service/impl/{MemberServiceImpl, AuthServiceImpl}`, `member/command/AdminAccountCommand`, `global/security/{MemberPrincipal, MemberAuthorityFilter}`
- Delete: `user/*`, `auth/*`
- Modify: `global/security/SecurityConfig`
- Test: `member/...` 하위로 이동한 `AuthControllerTest`, `LoginAttemptLimiterTest`, `AdminAccountServiceTest` + 신규 `member/MemberAuthDbTest`

**Interfaces:**
- `enum MemberGrade { MEMBER(1), OPERATOR(2), ADMIN(3); short code(); static MemberGrade of(int) }` — JPA `AttributeConverter` 로 SMALLINT 매핑.
- `enum MemberStatus { PENDING, ACTIVE, REJECTED, SUSPENDED }`
- `record MemberPrincipal(long id, String username) implements Serializable` — 세션 SecurityContext 의 principal.
- `MemberAuthorityFilter extends OncePerRequestFilter`: principal 이 있으면 `MemberRepository.findById` → ACTIVE 가 아니면 세션 무효화 후 익명 처리, ACTIVE 면 grade 로 권한 재설정: grade≥1 `ROLE_MEMBER`, ≥2 `ROLE_OPERATOR`, 3 `ROLE_ADMIN`.
- API: `POST /api/auth/signup` (201, `{username,status:"PENDING"}`), `POST /api/auth/login`(PENDING→403 "관리자 승인 대기 중입니다.", REJECTED→403 "가입이 거절된 계정입니다.", SUSPENDED→403 "이용이 정지된 계정입니다."), `GET /api/auth/me` → `MemberResponseDTO(long id, String username, String name, int grade)`.
- `SignupRequestDTO(username 4~50 `^[a-z0-9_]+$`, password 8~72, email @Email ≤254, name 1~50, signupSource ≤100)`.
- SecurityConfig 규칙: GET `/api/posts/**`, `/api/categories` 공개; `/api/auth/**` 공개; `/api/posts/*/comments/**` 쓰기 `ROLE_MEMBER`; `/api/posts/**` 쓰기 `ROLE_OPERATOR`; `/api/admin/**` `ROLE_ADMIN`.
- `AdminAccountCommand` 옵션: `--admin.username --admin.email --admin.name` (비밀번호는 기존 방식), grade 3 ACTIVE 로 생성/갱신.

- [ ] **Step 1: 실패 테스트** (`MemberAuthDbTest`): `signupCreatesPendingMember`, `pendingMemberCannotLogin`(403 + 메시지), `duplicateUsernameOrEmailIsRejected`(409), `activeMemberMeReturnsGrade`(grade=1), `suspendedMemberSessionIsRejectedOnNextRequest`(로그인 세션 유지 중 DB status=SUSPENDED → 다음 `GET /api/auth/me` 401), `demotedOperatorLosesWriteOnNextRequest`(grade 2→1 후 `POST /api/posts` 403).
- [ ] **Step 2:** FAIL 확인.
- [ ] **Step 3:** 구현.
- [ ] **Step 4:** `./gradlew test` + `./gradlew dbTest` PASS.
- [ ] **Step 5:** Commit.

### Task 4: 글 작성자와 수정 권한

**Files:**
- Modify: `post/repository/Post`(`authorId` 필드), `post/service/impl/PostServiceImpl`, `post/dto/response/PostDetailResponseDTO`(+`authorName`, `canEdit`)
- Test: `post/service/PostServiceDbTest`

**Interfaces:**
- `PostService.create(PostRequestDTO, MemberPrincipal)`, `update(String, PostRequestDTO, MemberPrincipal)`, `delete(String, MemberPrincipal)`; `get(String slug, MemberPrincipal nullable)` 가 `canEdit` 계산.
- 규칙: `canEdit = (grade≥2 && authorId==me) || grade==3`. 위반 시 `ApiException.forbidden("이 글을 수정할 권한이 없습니다.")` (없으면 ApiException 에 forbidden 추가).

- [ ] **Step 1: 실패 테스트:** `createStoresAuthor`, `operatorCanEditOwnPost`, `operatorCannotEditOthersPost`(403), `adminCanEditAnyPost`, `demotedAuthorCannotEditOwnPost`(403), `detailCanEditFlag`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 5: comment 도메인

**Files:**
- Create: `comment/controller/CommentController`, `comment/dto/request/CommentRequestDTO(String body, Long parentId)`, `comment/dto/response/CommentResponseDTO(long id, Long parentId, String authorName, String body, boolean deleted, boolean mine, OffsetDateTime createdAt, OffsetDateTime updatedAt, List<CommentResponseDTO> replies)`, `comment/repository/{Comment, CommentRepository}`, `comment/service/{CommentService, CommentResponseAssembler}`, `comment/service/impl/CommentServiceImpl`
- Test: `comment/CommentDbTest`

**Interfaces:**
- `GET /api/posts/{slug}/comments` → 최상위 댓글 오래된 순, 각 `replies` 오래된 순. 삭제된 댓글은 답글이 있을 때만 `deleted=true, body="삭제된 댓글입니다."`, 없으면 목록에서 제외.
- `POST /api/posts/{slug}/comments`(201), `PUT .../{id}`, `DELETE .../{id}`(204): 본인만(관리자는 삭제 가능).
- `CommentService.listForAdmin(int page, int size)` 는 Task 6 에서 사용.

- [ ] **Step 1: 실패 테스트:** `memberCanCommentAndReply`, `replyToReplyIsRejected`(400 "답글에는 답글을 달 수 없습니다."), `bodyOver2000IsRejected`(400), `otherMemberCannotEditComment`(403), `deletedParentWithRepliesShowsPlaceholder`, `anonymousCanReadButNotWrite`(GET 200, POST 401), `commentOnDeletedPostIs404`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 6: admin 도메인 — 대시보드·회원·글·댓글 관리 API

**Files:**
- Create: `admin/controller/{AdminDashboardController, AdminMemberController, AdminPostController, AdminCommentController}`, `admin/dto/request/{MemberGradeRequestDTO(int grade), MemberStatusRequestDTO(String status)}`, `admin/dto/response/{DashboardResponseDTO, CategoryCountResponseDTO, AdminMemberResponseDTO, AdminPostResponseDTO, AdminCommentResponseDTO}`, `admin/service/{AdminService, AdminResponseAssembler}`, `admin/service/impl/AdminServiceImpl`
- Test: `admin/AdminDbTest`

**Interfaces:**
- `GET /api/admin/dashboard` → `DashboardResponseDTO(long totalPosts, long postsThisMonth, long deletedPosts, List<CategoryCountResponseDTO> byCategory, List<PostSummaryResponseDTO> recentPosts /*updated_at desc 5*/, Map<Integer,Long> membersByGrade, Map<String,Long> membersByStatus, long pendingMembers, List<AdminCommentResponseDTO> recentComments /*5*/)`. 이번 달은 주입된 `Clock` 기준(Asia/Seoul).
- `GET /api/admin/members?status=` , `PUT /api/admin/members/{id}/status`(PENDING→ACTIVE 시 approved_at/by 기록), `PUT /api/admin/members/{id}/grade`.
- 보호 규칙: 자기 자신 등급/상태 변경 409 "자기 계정은 바꿀 수 없습니다.", ACTIVE 관리자가 1명일 때 그 관리자 강등·정지 409 "마지막 관리자는 바꿀 수 없습니다.". 거절→ACTIVE 허용.
- `GET /api/admin/posts?includeDeleted=true&page&size`, `POST /api/admin/posts/{slug}/restore`, `DELETE /api/admin/posts/{slug}`.
- `GET /api/admin/comments?page&size`, `DELETE /api/admin/comments/{id}`.

- [ ] **Step 1: 실패 테스트:** `dashboardCountsMatchData`(글 3개 중 1개 삭제·카테고리 2종·회원 등급별 수), `approvePendingMember`, `cannotDemoteLastAdmin`, `cannotSuspendSelf`, `restoreDeletedPost`, `nonAdminGets403`(grade 2 → 403).
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 7: md 백업 이동과 DB 원본화

**Files:**
- Move: `git mv content/posts backup/posts-md` (디렉터리 `content/` 제거)
- Modify: `backend/Dockerfile`(md COPY 제거), `importer/PostImportCommand` Javadoc 실행 예시 `--import.dir=../backup/posts-md`, 가져온 글의 author_id 는 첫 관리자, `importer` 를 `importer/command`, `importer/service`(Parser, LinkRewriter, ParsedPost) 로 분리, `deploy/README.md`·`README.md` 의 경로 언급, `.dockerignore` 등에서 `content` 참조.
- Test: `ContentLinkIntegrityTest`, `PostImportDbTest` 경로 갱신 + `PostImportDbTest.importedBodiesMatchBackup`(백업 106개 import 후 개수=106, 각 slug 의 body_md == `LinkRewriter.rewrite(parse(file).bodyMd())`).

- [ ] **Step 1:** 테스트 경로를 `backup/posts-md` 로 바꾸고 신규 단언 추가 → 이동 전 FAIL 확인.
- [ ] **Step 2:** `git mv` 및 참조 수정. `grep -rn "content/posts" --exclude-dir=node_modules .` 결과가 문서의 역사 기록 외엔 0건.
- [ ] **Step 3:** `./gradlew test`+ `./gradlew dbTest` PASS, `docker build -f backend/Dockerfile .` 성공.
- [ ] **Step 4:** Commit.

### Task 8: 프런트 기반 — 기존 화면 제거, 디자인 토큰, 인증 상태, 라우팅

**Files:**
- Delete: `frontend/src/components/{CategoryFilter,Header,PostCard}.jsx`, `frontend/src/styles/app.css`, 기존 페이지(`HomePage, PostPage, WritePage, LoginPage`)와 해당 테스트
- Keep/Move: `MarkdownView.jsx`, `headings.js`, `format.js` → `frontend/src/reader/`
- Create: `frontend/src/styles/{tokens.css, base.css}`, `frontend/src/auth/AuthContext.jsx`(재작성), `frontend/src/layout/{ReaderShell.jsx, AdminShell.jsx}`, `frontend/src/App.jsx`(라우트 Global Constraints 대로, `/admin/**` 은 `RequireGrade min={3}`, `/write/**` 은 `min={2}`)
- Modify: `frontend/src/api/client.js` (signup, comments, admin API 함수 추가), `frontend/index.html`(본문 명조 웹폰트: Noto Serif KR, UI: Pretendard)

**Interfaces:**
- `useAuth() → { me: {id, username, name, grade} | null, loading, login(username, password), logout(), refresh() }`
- `<RequireGrade min={n}>`: 비로그인 → `/login?next=...`, 등급 부족 → "권한이 없습니다" 화면.
- 토큰: `--paper`, `--ink`, `--accent`, 테마 `[data-reader-theme="white|sepia|dark"]`.
- 헤더 메뉴: 등급 3 에게만 "관리자" 링크, 등급≥2 에게만 "글쓰기".

- [ ] **Step 1: 실패 테스트** `test/App.test.jsx`: `admin link only for grade 3`, `write link for grade 2`, `admin route redirects anonymous to login`, `grade 2 sees forbidden on /admin`.
- [ ] **Step 2–4:** `npm test` FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 9: 서재(홈)와 책 소개 화면

**Files:**
- Create: `frontend/src/pages/LibraryPage.jsx`, `frontend/src/pages/BookPage.jsx`, `frontend/src/library/{Bookshelf.jsx, BookCover.jsx, coverStyle.js}`, `frontend/src/reader/progress.js`
- Test: `frontend/src/test/{LibraryPage.test.jsx, BookPage.test.jsx}`

**Interfaces:**
- `coverStyle(categoryId, slug) → { background, accent }` 결정적(같은 입력 같은 결과).
- `progress.js`: `loadProgress(slug) → {ratio:number, updatedAt} | null`, `saveProgress(slug, ratio)`, `listInProgress() → [{slug, ratio}]`.
- 서재: 카테고리 그룹별 선반(가로 스크롤), 검색어·카테고리 필터, "이어 읽기" 선반(진행률 0<r<1). 모바일 표지 2~3열 그리드.
- 책 소개: 표지·제목·요약·카테고리·태그·작성자·날짜·목차, 버튼 "읽기 시작"/"이어 읽기 (N%)" → `/posts/:slug/read`, 권한 시 "수정".

- [ ] **Step 1: 실패 테스트:** `groups books by category group`, `continue-reading shelf shows in-progress books`, `search filters shelf`, `book page shows toc and continue button with percent`, `edit button only when canEdit`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 10: 뷰어 (페이지 넘김 ↔ 스크롤), 설정, 인쇄

**Files:**
- Create: `frontend/src/pages/ReaderPage.jsx`, `frontend/src/reader/{PagedView.jsx, ScrollView.jsx, ReaderToolbar.jsx, ReaderSettings.jsx, settings.js, pagination.js}`, `frontend/src/styles/{reader.css, print.css}`
- Test: `frontend/src/test/ReaderPage.test.jsx`, `frontend/src/test/pagination.test.js`

**Interfaces:**
- `settings.js`: `loadSettings() → {mode:'paged'|'scroll'|null, fontSize:14..24 (기본 17), lineHeight:1.5..2.2 (기본 1.8), theme:'white'|'sepia'|'dark'}`, `saveSettings(partial)`.
- `defaultMode({isMobile, codeBlockCount}) → 'scroll'` if `codeBlockCount >= 3`, else `'paged'` if mobile else `'scroll'`. 사용자가 저장한 mode 가 있으면 그것 우선.
- `pagination.js`: `pageCount(scrollWidth, pageWidth) → Math.max(1, Math.round(scrollWidth / pageWidth))`, `pageForRatio(ratio, count)`, `ratioForPage(page, count)`.
- PagedView: CSS multi-column (`column-width` = 뷰포트 너비, 데스크톱 ≥1024px 는 두 쪽 펼침), `translateX` 로 이동, 화면 좌 30%/우 30% 탭·스와이프·←/→ 키, 중앙 탭은 툴바 토글. 리사이즈·글꼴 변경 시 현재 ratio 유지하며 재계산.
- `pre, table, img, blockquote { break-inside: avoid; max-height: calc(var(--page-height) - 2rem); overflow: auto }`.
- 툴바: 목차, 글꼴 크기, 줄 간격, 배경, 모드 전환, 인쇄(`window.print()`), 수정(canEdit). 하단 진행 바 + "p / N".
- print.css: 툴바·댓글 입력 숨김, 단일 컬럼, `pre { white-space: pre-wrap }`, 흰 배경.
- 마지막 페이지 뒤(스크롤은 본문 아래)에 `<CommentSection>` (Task 11).

- [ ] **Step 1: 실패 테스트:** `pagination.test.js` 계산 단언(`pageCount(3000,1000)=3`, `pageForRatio(0.5,4)=2`, `ratioForPage(3,4)=0.75`); `ReaderPage`: `defaults to scroll when 3+ code blocks`, `remembers chosen mode`, `arrow keys move page and save progress`, `theme switch sets data-reader-theme`, `long code block is capped and scrollable`(pre 에 reader.css 클래스 적용 확인), `print button calls window.print`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** 브라우저 확인: `npm run dev` + 백엔드, 모바일 375×812 와 데스크톱에서 긴 코드 글·일반 글 열어 넘김·스크롤·인쇄 미리보기 스크린샷.
- [ ] **Step 6:** Commit.

### Task 11: 댓글 UI

**Files:**
- Create: `frontend/src/comments/{CommentSection.jsx, CommentItem.jsx, CommentForm.jsx}`
- Test: `frontend/src/test/CommentSection.test.jsx`

**Interfaces:** Task 5 API 사용. 비로그인은 "로그인하고 댓글 쓰기" 링크(`/login?next=`). 최상위 댓글에만 "답글" 버튼. `mine` 이면 수정·삭제. 2000자 카운터.

- [ ] **Step 1: 실패 테스트:** `anonymous sees login prompt`, `member posts comment and it appears`, `reply button only on top-level`, `deleted placeholder rendered`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 12: 글 작성·수정과 템플릿

**Files:**
- Create: `frontend/src/pages/WritePage.jsx`, `frontend/src/editor/{EditorToolbar.jsx, snippets.js, documentTemplates.js, insert.js}`, `frontend/src/reader/remarkCallout.js`
- Modify: `frontend/src/reader/MarkdownView.jsx`(콜아웃 렌더)
- Test: `frontend/src/test/{WritePage.test.jsx, insert.test.js, callout.test.jsx}`

**Interfaces:**
- `insert.js`: `insertSnippet(text, selStart, selEnd, snippet) → {text, cursor}`; snippet 의 `$SELECTION` 은 선택 영역, `$CURSOR` 는 커서 위치.
- `snippets.js` 항목(id: 문자열): `code`(```` ```<lang>\n$SELECTION$CURSOR\n``` ````, 언어 선택: java, sql, js, ts, bash, yaml, json, xml, text), `note` `> [!NOTE]\n> `, `tip` `> [!TIP]\n> `, `warning` `> [!WARNING]\n> `, `table`(3열 헤더+1행), `image` `![설명](URL)`, `details` `<details>\n<summary>제목</summary>\n\n$CURSOR\n\n</details>`, `quote`.
- `documentTemplates.js`: `troubleshooting`(문제/원인/해결/배운 점), `retrospective`(배경/잘한 점/아쉬운 점/다음), `tech-note`(개요/핵심 개념/예제 코드/정리) — 빈 글에서만 선택 가능.
- `remarkCallout`: `> [!NOTE|TIP|WARNING]` 인용을 `<aside class="callout callout-note">` 로 렌더(제목: 참고/팁/주의).
- 화면: 메타(slug—수정 시 비활성, 제목, 요약, 카테고리 select, 태그), 좌 편집/우 미리보기(모바일은 탭 전환), 저장 후 `/posts/:slug`.

- [ ] **Step 1: 실패 테스트:** `insertSnippet wraps selection in code fence`, `callout renders aside with label`, `template only offered on empty body`, `slug disabled when editing`, `save posts payload and navigates`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 13: 로그인·회원가입 화면

**Files:**
- Create: `frontend/src/pages/{LoginPage.jsx, SignupPage.jsx}`
- Test: `frontend/src/test/{LoginPage.test.jsx, SignupPage.test.jsx}`

**Interfaces:** 가입 필드: 아이디, 비밀번호, 비밀번호 확인, 이메일, 이름, 가입경로(선택 select: 지인 추천, 검색, GitHub, 기타 + 기타 입력). 성공 시 "가입 신청이 접수되었습니다. 관리자 승인 후 로그인할 수 있습니다." 로그인 403 메시지는 서버 메시지 그대로 표시, 성공 시 `next` 로 이동.

- [ ] **Step 1: 실패 테스트:** `signup shows pending notice`, `password mismatch blocks submit`, `pending login shows server message`, `login redirects to next`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 14: 관리자 대시보드 화면

**Files:**
- Create: `frontend/src/pages/admin/{DashboardPage.jsx, MembersPage.jsx, PostsPage.jsx, CommentsPage.jsx}`, `frontend/src/admin/{StatCard.jsx, BarChart.jsx}`, `frontend/src/styles/admin.css`
- Test: `frontend/src/test/admin/{DashboardPage.test.jsx, MembersPage.test.jsx}`

**Interfaces:** Task 6 API. 대시보드: 상단 지표 카드(전체 글, 이번 달 작성, 승인 대기(클릭 시 회원 관리 필터), 회원 수), 카테고리 분포 SVG 막대 차트, 최근 글 5, 최근 댓글 5. 회원 관리: 상태 탭(승인 대기 기본), 승인/거절/정지/해제, 등급 select. 409 메시지 토스트. 글 관리: 삭제 포함 토글, 복구·삭제·수정 링크. 사이드 내비(모바일은 상단 탭).

- [ ] **Step 1: 실패 테스트:** `dashboard renders stat values`, `pending tab lists members and approve calls API`, `409 message shown`.
- [ ] **Step 2–4:** FAIL → 구현 → PASS.
- [ ] **Step 5:** Commit.

### Task 15: 전체 검증과 문서

**Files:**
- Modify: `README.md`(새 구조·등급·실행법), `deploy/README.md`(create-admin 새 인자, md 백업 위치)

- [ ] **Step 1:** `cd backend && ./gradlew test` + `./gradlew dbTest` 전부 PASS, `cd frontend && npm test && npm run build` PASS.
- [ ] **Step 2:** 로컬 실행(dev DB)로 시나리오: 가입 → 관리자 승인 → 일반 회원 댓글/대댓글 → 운영자로 승격 → 템플릿으로 글 작성 → 뷰어(모바일/데스크톱, 두 모드) → 인쇄 미리보기 → 관리자 대시보드 수치 확인. 스크린샷 첨부.
- [ ] **Step 3:** `grep -rLn "@author seulgae" backend/src --include=*.java` 결과 0건.
- [ ] **Step 4:** Commit.
