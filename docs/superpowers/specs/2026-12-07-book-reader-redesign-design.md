# 책 뷰어형 블로그 개편 설계

작성일: 2026-12-07

## 1. 의도

벨로그 스타일 블로그를 버리고, 리디·교보문고 앱처럼 "책을 읽는" 경험의 기술 블로그로 바꾼다.
PC·모바일 어디서든 책처럼 읽을 수 있어야 한다. 글은 더 이상 md 파일이 아니라 DB가 원본이다.
글 작성 권한은 회원 등급으로 나누고, 관리자는 대시보드에서 글·회원·현황을 한눈에 관리한다.
백엔드 패키지 구조와 주석은 `seulgae-review-project`(과제 프로젝트)의 형태를 따른다.

## 2. 목표 / 비목표 / 실패 조건

목표
- 책장(홈) → 책(글) → 뷰어 흐름의 독자 화면. 페이지 넘김·스크롤 두 모드.
- 회원가입 → 관리자 승인 → 로그인. 등급 1 일반 / 2 운영자 / 3 관리자.
- 댓글·대댓글(1단계), 글 작성·수정(템플릿 삽입), 인쇄.
- 관리자 대시보드(현황, 승인 대기, 전체 글·댓글·회원 관리).
- md 106개 백업 후 DB가 유일한 원본.
- 도메인별 패키지 분리와 과제 프로젝트식 Javadoc.

비목표
- MyBatis 전환 (JPA 유지).
- 이메일 인증·비밀번호 찾기 메일 발송, 소셜 로그인, 알림.
- 이미지 업로드 저장소(본문은 기존처럼 외부/상대 링크 이미지).

실패 조건 (동작해도 실패로 본다)
- 페이지 넘김 모드에서 코드 블록·표가 잘려 읽을 수 없다.
- 등급 검사가 화면에만 있고 API에서 막히지 않는다.
- 이전 후 글 개수·본문이 md 원본과 다르다.
- 모바일에서 뷰어가 가로로 넘치거나 확대해야 읽힌다.

## 3. 제약

- 스택 유지: Spring Boot + JPA + Flyway + PostgreSQL, React 19 + Vite + react-markdown.
- 세션 로그인(Spring Session JDBC)·CSRF 구성 유지, 운영 배포 파이프라인(CI/Deploy) 그대로 동작해야 한다.
- 이미 운영 DB에 V1 스키마와 이전된 글이 있다 → 변경은 새 Flyway 마이그레이션(V2~)으로만.
- 개인정보 최소: 아이디·비밀번호(해시)·이메일·이름·가입경로만 저장.

## 4. 접근 방식

뷰어 방식 세 가지를 비교했다.
- A. 페이지 넘김 전용: 가장 책 같지만 긴 코드·표가 페이지 경계에서 깨진다.
- B. 책 스타일 스크롤 전용: 단순·안전하지만 넘기는 맛이 없다.
- **C. 둘 다 제공, 사용자가 전환 (선택)**: 리디·교보 앱과 같은 구성. 코드가 많은 기술 블로그라
  스크롤이 필요하고, 모바일 독서감은 페이지 넘김이 준다. 사용자 결정.

패키지는 MyBatis 전환도 검토했으나 사용자가 "JPA 유지, 폴더 구조만"으로 결정했다.

## 5. 결정된 설계

### 5.1 권한

| 등급 | 값 | 권한 |
|---|---|---|
| 일반 | 1 | 읽기, 댓글·대댓글 작성, 본인 댓글 수정·삭제 |
| 운영자 | 2 | + 글 작성, **본인 글** 수정·삭제 |
| 관리자 | 3 | + 대시보드, 가입 승인/거절, 모든 글·댓글 관리, 회원 등급 변경 |

- 비로그인: 글·댓글 읽기만.
- 회원 상태: `PENDING`(승인 대기) / `ACTIVE` / `REJECTED` / `SUSPENDED`. ACTIVE 만 로그인 가능.
- 관리자 메뉴는 등급 3에게만 렌더링하고, `/api/admin/**` 은 서버에서 등급 3만 허용.
- 기존 `create-admin` 계정은 마이그레이션에서 등급 3, ACTIVE 로 옮긴다. `create-admin` 명령은 등급 3 생성으로 유지(첫 관리자 부트스트랩용).
- 로그인 실패 제한(LoginAttemptLimiter) 유지.

### 5.2 데이터 (V2 마이그레이션)

- `users`: `role` 제거 → `grade SMALLINT NOT NULL DEFAULT 1 CHECK (grade IN (1,2,3))`,
  `email VARCHAR(254) NOT NULL UNIQUE`, `name VARCHAR(50) NOT NULL`,
  `signup_source VARCHAR(100) NOT NULL DEFAULT ''`, `status VARCHAR(20) NOT NULL DEFAULT 'PENDING'`,
  `approved_at`, `approved_by`. 기존 행은 grade 3, ACTIVE, email/name 은 임시값(관리자 화면에서 수정).
- `posts`: `author_id BIGINT REFERENCES users(id)` 추가. 기존 글은 기존 관리자 계정으로 채운다.
- `comments`: `id, post_id, parent_id(NULL 또는 최상위 댓글만), author_id, body(최대 2000자),
  created_at, updated_at, deleted_at`. 대댓글의 parent 는 반드시 parent_id 가 NULL 인 댓글.
  삭제는 soft delete, 자식이 있으면 "삭제된 댓글입니다"로 표시.
- 독서 설정·읽던 위치는 서버에 저장하지 않고 브라우저 localStorage 에 둔다(내 결정: 비로그인 독자도 써야 함).

### 5.3 md 백업과 DB 적재

- `content/posts/*.md` → `backup/posts-md/` 로 `git mv` (이력 보존). `content/` 디렉터리는 제거.
- 적재는 기존 import 명령을 사용한다. 운영은 이미 적재 완료(skipped=106), 개발 DB도 확인.
  import 명령은 백업 경로를 읽도록 바꿔 "재적재 도구"로만 남긴다.
- 운영 이미지에서 md 복사(`COPY content/posts`)를 뺀다. 런타임은 DB만 본다.
- 검증: 백업 md 개수 = DB 글 개수, 각 slug 의 본문 일치 테스트(기존 ContentLinkIntegrityTest 갱신).

### 5.4 백엔드 패키지

`com.seulgae.techblog.<도메인>` 아래:
```
controller/            *Controller (REST), 관리자용은 Admin*Controller
dto/request/           *RequestDTO (record)
dto/response/          *ResponseDTO (record + 빌더, 과제 프로젝트 방식)
repository/            Entity + *Repository (JPA) — 과제의 mapper 자리
service/               *Service (interface), *ResponseAssembler (엔티티→DTO 정적 변환)
service/impl/          *ServiceImpl
```
도메인: `post`, `category`, `comment`, `member`(회원·가입·승인, 기존 user+auth), `admin`(대시보드 집계),
`importer`, 공통은 `global/`(config, security, exception, web).

주석 규칙(과제 프로젝트 학습):
- 모든 타입: 한 줄 설명(“~한다/~이다.”) + `@author seulgae` + `@version 1.0, <변경 요약>` + `@see <관련 타입 또는 "None">`.
- record 는 `@param` 으로 컴포넌트 설명.
- public 메서드: 설명 + `@param`/`@return`. 구현 메서드는 `/** {@inheritDoc} */`.
- 테스트 클래스도 같은 형식.

### 5.5 API (요약)

- 공개: `GET /api/posts`, `GET /api/posts/{slug}`, `GET /api/categories`, `GET /api/posts/{slug}/comments`
- 인증: `POST /api/auth/signup`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`(grade 포함)
- 등급≥1: 댓글 `POST/PUT/DELETE /api/posts/{slug}/comments[/{id}]`
- 등급≥2: 글 `POST /api/posts`, `PUT/DELETE /api/posts/{slug}`(본인 글, 관리자는 전체)
- 등급 3: `/api/admin/dashboard`, `/api/admin/members`(목록·승인·거절·등급·정지),
  `/api/admin/posts`(삭제 글 포함 목록·복구), `/api/admin/comments`

### 5.6 프런트 화면

디자인 언어: 종이·책 질감(따뜻한 흰색/세피아/다크), 명조 계열 본문 서체, 독자 화면에서는 기존 벨로그 스타일·컴포넌트를 모두 버린다.

- **서재(홈)**: 카테고리 그룹별 "책장" 선반에 글을 책 표지(제목·카테고리 색·생성 표지)로 진열. 검색·카테고리 필터. 이어 읽기(로컬 진행률) 선반.
- **책 소개**: 표지, 요약, 목차(헤딩), 읽기 시작/이어 읽기, 진행률.
- **뷰어**:
  - 모드 전환 `페이지 넘김 ↔ 스크롤`. 기본: 모바일=페이지, 코드 블록이 많은 글(예: 3개 이상)=스크롤. 사용자가 바꾸면 그 선택을 기억.
  - 페이지 넘김: CSS multi-column 으로 화면 단위 분할, PC 두 쪽 펼침·모바일 한 쪽. 탭(좌/우 영역)·스와이프·키보드 화살표. 하단 진행 바와 쪽수.
  - 코드 블록·표·이미지는 한 페이지 높이를 넘지 않게 제한하고 넘치면 블록 내부 스크롤. 컬럼 사이에서 쪼개지지 않게 `break-inside: avoid`.
  - 상단/하단 메뉴는 본문 중앙 탭으로 표시/숨김: 목차, 글꼴 크기, 줄 간격, 배경(흰/세피아/다크), 모드 전환, 인쇄, (권한 있으면) 수정.
  - 마지막 쪽(스크롤 모드는 본문 끝) 뒤에 댓글 영역.
  - 읽던 위치·설정은 localStorage.
- **인쇄**: 인쇄 전용 CSS(뷰어 UI 숨김, 단일 컬럼, 코드 줄바꿈, 페이지 나눔 정리). 버튼은 `window.print()`.
- **글쓰기/수정**(등급≥2): 마크다운 편집 + 미리보기(뷰어 모양). 템플릿 삽입 툴바: 코드 박스(언어 선택), 정보/주의/팁 박스, 표, 이미지, 접기(details), 인용. 문서 전체 템플릿(예: 트러블슈팅, 회고, 기술 정리) 선택으로 시작.
  콜아웃 박스는 마크다운 확장 문법(`> [!NOTE]` 등 GitHub 스타일)으로 저장해 md 호환 유지.
- **로그인/회원가입**: 가입 완료 시 "관리자 승인 후 이용 가능" 안내. 승인 대기·거절 계정 로그인 시 상태 안내.
- **관리자**(등급 3, 독자 화면과 분리된 대시보드 디자인):
  - 대시보드: 전체 글 수/이번 달 작성, 카테고리별 분포 차트, 최근 작성·수정 글, 회원 수(등급·상태별), 승인 대기 수, 최근 댓글.
  - 회원 관리: 승인/거절, 등급 변경, 정지.
  - 글 관리: 전체(삭제 포함) 목록, 수정·삭제·복구.
  - 댓글 관리: 목록, 삭제.

### 5.7 정리 대상

- 기존 프런트 컴포넌트·CSS(벨로그 스타일) 제거 후 재작성. 테스트도 새 화면 기준으로 교체.
- 백엔드 기존 클래스는 새 패키지로 이동하며 주석 교체, 테스트 패키지도 동일하게 이동.

### 5.8 세부 규칙 (검토 후 확정, 설계자 결정)

- 글 삭제: V1 의 `posts.deleted_at` soft delete 그대로. 공개 API 는 삭제 글 제외, slug 는 삭제 후에도 재사용 불가(UNIQUE 유지). 삭제 글의 댓글은 관리자 화면에서만 보인다.
- 권한은 매 요청 DB 기준: 인증 시 세션에는 회원 id 만 두고, 요청마다 회원의 등급·상태를 조회한다. 정지·거절·등급 하향은 다음 요청부터 즉시 반영(정지 시 해당 세션도 삭제).
- 글 수정 권한 = (현재 등급≥2 AND 본인 글) OR 등급 3. 강등된 작성자는 본인 글도 수정 불가, 관리자가 관리한다. 회원은 물리 삭제하지 않으므로 `author_id` FK 는 ON DELETE RESTRICT.
- 글 메타: 지금 요청 DTO 그대로 slug(영소문자·숫자·하이픈, 직접 입력, 제목 영문 변환 제안만), 제목, 요약, 카테고리(기존 목록에서 선택), 태그. slug 는 수정 불가. 카테고리 생성 기능은 범위 밖.
- 기존 md 본문은 변환하지 않는다(콜아웃 문법은 새 글부터). 이전 검증은 백업 md 파싱 결과와 DB 본문의 원문 일치.
- V2 는 기존 users 전 행을 grade 3·ACTIVE 로, email 은 `<username>@local.invalid`, name 은 username 으로 채운다(관리자 화면에서 수정). `create-admin` 에 `--email`, `--name` 인자 추가.
- 관리자 보호: 자기 자신 강등·정지 불가, ACTIVE 관리자가 1명뿐이면 강등·정지 불가. 정지 해제 가능. 거절 계정은 같은 아이디·이메일로 재가입 불가(관리자가 승인으로 되돌릴 수 있음).
- URL 유지: `/posts/:slug` 는 책 소개, `/posts/:slug/read` 는 뷰어, `/write`, `/write/:slug`, `/login`, `/signup`, `/admin/**`. 외부 링크가 깨지지 않는다.

## 6. 빌더에게 맡기는 것

- 서체·색상 세부값, 책 표지 생성 규칙(카테고리 색 + 제목 타이포).
- 차트 구현 방법(라이브러리 없이 SVG 권장).
- 페이지 분할의 세부 알고리즘(리사이즈·글꼴 변경 시 재계산, 위치는 비율로 보존).
- 페이지 크기, 기본 정렬 등 세부 UX 값.
