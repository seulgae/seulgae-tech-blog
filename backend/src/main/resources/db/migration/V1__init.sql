-- 기술 블로그 초기 스키마: 계정, 카테고리, 글, 로그인 세션

CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'ADMIN',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
COMMENT ON TABLE users IS '블로그 계정. 지금은 관리자 1명만 쓴다. 계정은 create-admin 명령으로 만든다.';

CREATE TABLE categories (
    id          VARCHAR(40)  PRIMARY KEY,
    group_id    VARCHAR(40)  NOT NULL,
    group_label VARCHAR(80)  NOT NULL,
    label       VARCHAR(80)  NOT NULL,
    sort_order  INT          NOT NULL
);
COMMENT ON TABLE categories IS '글 카테고리 (그룹 > 하위). 포트폴리오 블로그의 CATEGORY_DEFINITIONS 를 옮겼다.';

INSERT INTO categories (id, group_id, group_label, label, sort_order) VALUES
    ('java',             'backend',        'Backend & Architecture', 'Java',                    10),
    ('spring-mybatis',   'backend',        'Backend & Architecture', 'Spring · MyBatis',        20),
    ('kafka-di',         'backend',        'Backend & Architecture', 'Kafka · 데이터 정합성',    30),
    ('sql-tuning',       'database',       'Database & Performance', 'SQL · 실행계획 튜닝',      40),
    ('redis-cache',      'database',       'Database & Performance', 'Redis · 캐시 설계',        50),
    ('sast-cwe',         'security-infra', 'Security & Infra',       'SAST · 시큐어코딩 (CWE)',  60),
    ('linux-ops',        'security-infra', 'Security & Infra',       'Linux · 운영 자동화',      70),
    ('seulgae-odyssey',  'side-project',   'Side Project',           '슬개 오디세이',            80),
    ('seulgae-tech-lab', 'side-project',   'Side Project',           '슬개 기술 연구소',         90),
    ('home-server',      'side-project',   'Side Project',           '인프라',                  100),
    ('project-review',   'retrospective',  'Interview Prep',         '기업 면접 준비',           110);

CREATE TABLE posts (
    id          BIGSERIAL    PRIMARY KEY,
    slug        VARCHAR(120) NOT NULL UNIQUE,
    title       VARCHAR(200) NOT NULL,
    summary     VARCHAR(500) NOT NULL DEFAULT '',
    body_md     TEXT         NOT NULL,
    category_id VARCHAR(40)  NOT NULL REFERENCES categories (id),
    tags        TEXT[]       NOT NULL DEFAULT '{}',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at  TIMESTAMPTZ
);
COMMENT ON TABLE posts IS '블로그 글. 삭제는 deleted_at 만 채운다(복구 가능). slug 는 삭제 후에도 다시 쓰지 않는다.';
CREATE INDEX ix_posts_created_at ON posts (created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_posts_category ON posts (category_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_posts_tags ON posts USING GIN (tags);

-- 로그인 세션 (Spring Session JDBC, schema-postgresql.sql 과 같은 구조)
CREATE TABLE techblog_session (
    primary_id            CHAR(36)     NOT NULL,
    session_id            CHAR(36)     NOT NULL,
    creation_time         BIGINT       NOT NULL,
    last_access_time      BIGINT       NOT NULL,
    max_inactive_interval INT          NOT NULL,
    expiry_time           BIGINT       NOT NULL,
    principal_name        VARCHAR(100),
    CONSTRAINT pk_techblog_session PRIMARY KEY (primary_id)
);
CREATE UNIQUE INDEX uk_techblog_session_session_id ON techblog_session (session_id);
CREATE INDEX ix_techblog_session_expiry_time ON techblog_session (expiry_time);
CREATE INDEX ix_techblog_session_principal_name ON techblog_session (principal_name);

CREATE TABLE techblog_session_attributes (
    session_primary_id CHAR(36)     NOT NULL,
    attribute_name     VARCHAR(200) NOT NULL,
    attribute_bytes    BYTEA        NOT NULL,
    CONSTRAINT pk_techblog_session_attributes PRIMARY KEY (session_primary_id, attribute_name),
    CONSTRAINT fk_techblog_session_attributes_session FOREIGN KEY (session_primary_id)
        REFERENCES techblog_session (primary_id) ON DELETE CASCADE
);
