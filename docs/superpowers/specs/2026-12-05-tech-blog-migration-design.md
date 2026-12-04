# 슬개 기술 블로그 이전 설계

작성일: 2026-12-05

## 왜 하는가

포트폴리오(`seulgae.github.io`) 안의 `/blog`는 md 파일을 빌드에 묶어 보여 주는 정적 블로그라서, 글을 쓰거나 고치려면 매번 저장소에 커밋해야 한다.
블로그를 독립 서비스로 떼어 내 브라우저에서 바로 쓰고·고치고·지우게 하고, 포트폴리오는 포트폴리오만 남긴다.

## 목표

- `seulgae/seulgae-tech-blog`(로컬 `C:\IdeaProjects\seulgae-tech-blog`)에 React·Vite 프런트엔드와 Spring Boot 백엔드로 새로 만든다.
- velog 형태의 디자인: 카드 목록 홈, 넓은 본문과 오른쪽 목차, 왼쪽 편집·오른쪽 미리보기의 글쓰기 화면.
- 관리자 로그인 후 글쓰기·수정·삭제.
- 기존 md 글 106편을 모두 옮긴다.
- 홈서버 운영 배포까지 GitHub Actions로 자동화한다.
- 이전이 끝나면 포트폴리오에서 블로그 버튼·코드를 지우고, git 이력에서도 블로그 파일을 지운다.

## 하지 않는 것 (1차 범위 밖)

- 회원가입, 다른 사람의 글쓰기, 댓글, 좋아요, 시리즈 묶음, 이미지 업로드(현재 글에 이미지 없음).

## 실패로 보는 것

- 이전 후 글 본문·날짜·카테고리가 원본과 달라짐.
- 글 안의 내부 링크(`/blog/...`, 384곳)가 깨짐.
- 로그인 없이 쓰기 API가 동작함.
- 배포가 오디세이·연구소 운영에 영향을 줌.

## 정해진 것

| 항목 | 결정 |
|---|---|
| 배포 | 홈서버 전부 (Nginx 정적 서빙 + `/api` → Spring Boot), 기존 두 앱과 같은 방식 |
| 공개 주소 | Tailscale Funnel `https://seulgae-lab.tail2fcf41.ts.net:10000` → `127.0.0.1:18086` |
| DB | 공용 PostgreSQL 18에 새 DB `techblog`, 새 역할 `techblog_app` |
| 계정 | 관리자 본인 1명만 쓰기, 방문자는 읽기, 회원가입 없음. 계정은 `users` 테이블 |

## 검토한 방식

1. **홈서버에 전부 (선택).** 기존 파이프라인 재사용, 저장소 비공개 유지, 같은 주소라 로그인 쿠키가 단순하다. 홈서버가 꺼지면 블로그도 꺼진다.
2. 화면은 GitHub Pages, API만 홈서버. 저장소 공개가 필요하고 CORS가 생기며, 데이터는 어차피 DB라 화면만 떠도 의미가 적어 제외.
3. md를 git에 두고 GitHub API로 커밋. DB·계정 요청과 맞지 않아 제외.

## 구조

```
seulgae-tech-blog/
  frontend/   React 19 + Vite, react-router, react-markdown(remark-gfm, rehype-slug)
  backend/    Spring Boot 3 (Java 17), Spring Security, JPA, Flyway
  content/posts/*.md   이전 원본 (최초 import 용, 이후 원본은 DB)
  deploy/     compose, nginx.conf, 배포 게이트웨이, 서버 준비 스크립트
  .github/workflows/  ci.yml, deploy.yml
```

### DB (Flyway)

- `users(id, username unique, password_hash(BCrypt), role, created_at)`
- `categories(id, group_id, group_label, label, sort_order)` — 현재 `CATEGORY_DEFINITIONS` 11개를 시드로 넣는다.
- `posts(id, slug unique, title, summary, body_md, category_id, tags text[], created_at, updated_at, deleted_at)`
- 삭제는 `deleted_at`을 채우는 방식(실수 복구 가능). 목록·상세에서는 빠진다.
- 관리자 계정은 마이그레이션에 넣지 않는다. 서버에서 한 번 실행하는 명령(비밀번호는 대화형 입력)으로 만든다.

### API

| 메서드·경로 | 권한 |
|---|---|
| `GET /api/posts?category=&tag=&q=&page=` | 누구나 |
| `GET /api/posts/{slug}` | 누구나 |
| `GET /api/categories` | 누구나 |
| `POST /api/posts`, `PUT /api/posts/{slug}`, `DELETE /api/posts/{slug}` | ADMIN |
| `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me` | — |

- 세션 쿠키(HttpOnly, Secure, SameSite=Lax) + CSRF 토큰(쿠키 방식). 로그인 실패 횟수 제한.

### 화면 (velog 형태)

- `/` 최신 글 카드 그리드, 카테고리·태그 필터, 검색.
- `/posts/:slug` 본문, 오른쪽 고정 목차, 이전·다음 글. 관리자면 수정·삭제 버튼.
- `/write`, `/write/:slug` 왼쪽 markdown 편집·오른쪽 미리보기, 제목·태그·카테고리·요약 입력, 출간 버튼.
- `/login` 관리자 로그인.
- 라이트·다크 테마. 강조색은 velog 계열 초록(#12B886).

### 글 이전

- 포트폴리오 `src/posts/*.md` 106편을 `content/posts/`로 복사.
- import 명령(`import` 프로필)이 frontmatter(title, date, createdAt, tags, summary, category)와 본문을 읽어 `posts`에 넣는다. slug는 파일명.
- 본문의 `/blog/<slug>` 링크는 `/posts/<slug>`로 바꾼다. 같은 slug가 있으면 덮어쓰지 않고 건너뛴다(재실행 안전).
- 검증: 건수 106, 글마다 본문 해시 비교, 깨진 내부 링크 0.

### 배포

- 이미지: `ghcr.io/seulgae/seulgae-tech-blog-web`(Nginx + 빌드 결과), `-api`(Spring Boot).
- `ci.yml`: 프런트 테스트·빌드, 백엔드 테스트(PostgreSQL 서비스 컨테이너), main push에서 이미지 게시.
- `deploy.yml`: CI 성공 후 Tailscale OAuth로 tailnet 접속 → 배포 전용 사용자의 강제 명령(ssh-deploy-gateway)으로 `deploy <run_id> <sha>` 요청. 오디세이 방식과 같다.
- 서버: `/srv/techblog`에 compose. 웹은 `127.0.0.1:18086`에만 바인딩, DB는 기존 공용 네트워크로 접속.
- 서버 준비(배포 사용자·DB·역할·secret·Funnel 10000 설정)는 sudo가 필요해서, 명령을 내가 준비하고 실행은 사용자가 한다.

### 포트폴리오 정리 (블로그 운영 확인 후)

1. 코드 제거: `BlogLayout`·`BlogListPage`·`BlogPostPage`·`BlogHeader`·`BlogSidebar`·`BlogFooter`, `lib/posts.js`, `postMetaPlugin`, 블로그 CSS 3개, `src/posts/`, `/blog` 라우트와 테스트.
2. 링크 정리: 푸터·소개 포스터의 블로그 버튼 제거, 프로젝트 카드·구조도의 글 링크와 릴리스 문서가 없는 "해결 과정" 링크는 새 블로그 주소(`:10000/posts/<slug>`)로 바꾼다.
3. 이력 제거: `git filter-repo`로 블로그 파일을 전체 이력에서 지우고 main에 강제 푸시. 실행 전 전체 저장소 백업(bundle)을 만들고, **실행 직전에 따로 확인을 받는다.**

## 작업 순서

1. 백엔드 골격 + DB·인증 + 글 API (테스트 포함)
2. 프런트엔드 (목록·상세·로그인·글쓰기)
3. md import와 검증
4. CI/CD와 서버 준비 명령, 첫 배포
5. 포트폴리오 코드·링크 정리
6. 이력 제거 (확인 후)

## 구현자가 정할 것

- 라이브러리 세부 버전, 컴포넌트 분리, CSS 구조, 페이지 크기.
