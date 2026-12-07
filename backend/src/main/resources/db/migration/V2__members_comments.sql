-- 회원 등급·상태, 글 작성자, 댓글. 운영 DB에 기존 계정·글이 있으므로 기존 행을 먼저 채운 뒤 제약을 건다.

-- 1) 회원 컬럼 추가 (email·name 은 기존 행을 채운 뒤 NOT NULL 로 바꾼다)
ALTER TABLE users
    ADD COLUMN grade         SMALLINT     NOT NULL DEFAULT 1 CHECK (grade IN (1, 2, 3)),
    ADD COLUMN email         VARCHAR(254),
    ADD COLUMN name          VARCHAR(50),
    ADD COLUMN signup_source VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACTIVE', 'REJECTED', 'SUSPENDED')),
    ADD COLUMN approved_at   TIMESTAMPTZ,
    ADD COLUMN approved_by   BIGINT       REFERENCES users (id);

-- 2) 기존 계정은 모두 관리자(3)·승인 완료. email·name 은 임시값이며 관리자 화면에서 고친다.
UPDATE users
   SET grade       = 3,
       status      = 'ACTIVE',
       email       = username || '@local.invalid',
       name        = username,
       approved_at = now();

ALTER TABLE users
    ALTER COLUMN email SET NOT NULL,
    ALTER COLUMN name SET NOT NULL;

-- 이메일은 대소문자 구분 없이 유일하다(서비스도 소문자로 저장한다).
CREATE UNIQUE INDEX uk_users_email_lower ON users (lower(email));

ALTER TABLE users DROP COLUMN role;

COMMENT ON TABLE users IS '블로그 회원. grade 1 일반, 2 운영자, 3 관리자. status 가 ACTIVE 인 회원만 로그인한다.';
COMMENT ON COLUMN users.grade IS '1 일반, 2 운영자, 3 관리자';
COMMENT ON COLUMN users.status IS 'PENDING 승인 대기, ACTIVE, REJECTED 거절, SUSPENDED 정지';

-- 3) 글 작성자. 기존 글은 가장 먼저 만들어진 관리자로 채운다(관리자가 없으면 NULL 로 남는다).
ALTER TABLE posts
    ADD COLUMN author_id BIGINT REFERENCES users (id) ON DELETE RESTRICT;

UPDATE posts
   SET author_id = (SELECT min(id) FROM users WHERE grade = 3);

CREATE INDEX ix_posts_author ON posts (author_id);

-- 4) 댓글. 대댓글은 1단계만 허용하며(부모의 parent_id 는 NULL) 이 규칙은 서비스에서 검증한다.
CREATE TABLE comments (
    id         BIGSERIAL    PRIMARY KEY,
    post_id    BIGINT       NOT NULL REFERENCES posts (id),
    parent_id  BIGINT       REFERENCES comments (id),
    author_id  BIGINT       NOT NULL REFERENCES users (id),
    body       TEXT         NOT NULL CHECK (char_length(body) <= 2000),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ
);
COMMENT ON TABLE comments IS '글 댓글. 삭제는 deleted_at 만 채운다. 대댓글은 1단계(부모의 parent_id 가 NULL).';
CREATE INDEX ix_comments_post_created ON comments (post_id, created_at);
CREATE INDEX ix_comments_parent ON comments (parent_id);
