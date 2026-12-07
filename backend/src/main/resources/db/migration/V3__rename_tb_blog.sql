-- 테이블 이름을 tb_blog_<이름> 규칙으로 바꾼다. 이름만 바꾸므로 데이터·권한·외래키·로그인 세션이 그대로 유지된다.
-- 인덱스·제약·시퀀스 이름도 새 테이블 이름에 맞춘다(제약 이름은 PostgreSQL 기본 규칙 <테이블>_<컬럼>_<종류>).

-- 1) 회원: users -> tb_blog_member
ALTER TABLE users RENAME TO tb_blog_member;
ALTER TABLE tb_blog_member RENAME CONSTRAINT users_pkey TO pk_tb_blog_member;
ALTER TABLE tb_blog_member RENAME CONSTRAINT users_username_key TO uk_tb_blog_member_username;
ALTER TABLE tb_blog_member RENAME CONSTRAINT users_grade_check TO ck_tb_blog_member_grade;
ALTER TABLE tb_blog_member RENAME CONSTRAINT users_status_check TO ck_tb_blog_member_status;
ALTER TABLE tb_blog_member RENAME CONSTRAINT users_approved_by_fkey TO fk_tb_blog_member_approved_by;
ALTER INDEX uk_users_email_lower RENAME TO uk_tb_blog_member_email_lower;
ALTER SEQUENCE users_id_seq RENAME TO tb_blog_member_id_seq;

-- 2) 카테고리: categories -> tb_blog_category
ALTER TABLE categories RENAME TO tb_blog_category;
ALTER TABLE tb_blog_category RENAME CONSTRAINT categories_pkey TO pk_tb_blog_category;

-- 3) 글: posts -> tb_blog_post
ALTER TABLE posts RENAME TO tb_blog_post;
ALTER TABLE tb_blog_post RENAME CONSTRAINT posts_pkey TO pk_tb_blog_post;
ALTER TABLE tb_blog_post RENAME CONSTRAINT posts_slug_key TO uk_tb_blog_post_slug;
ALTER TABLE tb_blog_post RENAME CONSTRAINT posts_category_id_fkey TO fk_tb_blog_post_category;
ALTER TABLE tb_blog_post RENAME CONSTRAINT posts_author_id_fkey TO fk_tb_blog_post_author;
ALTER INDEX ix_posts_created_at RENAME TO ix_tb_blog_post_created_at;
ALTER INDEX ix_posts_category RENAME TO ix_tb_blog_post_category;
ALTER INDEX ix_posts_tags RENAME TO ix_tb_blog_post_tags;
ALTER INDEX ix_posts_author RENAME TO ix_tb_blog_post_author;
ALTER SEQUENCE posts_id_seq RENAME TO tb_blog_post_id_seq;

-- 4) 댓글: comments -> tb_blog_comment
ALTER TABLE comments RENAME TO tb_blog_comment;
ALTER TABLE tb_blog_comment RENAME CONSTRAINT comments_pkey TO pk_tb_blog_comment;
ALTER TABLE tb_blog_comment RENAME CONSTRAINT comments_body_check TO ck_tb_blog_comment_body;
ALTER TABLE tb_blog_comment RENAME CONSTRAINT comments_post_id_fkey TO fk_tb_blog_comment_post;
ALTER TABLE tb_blog_comment RENAME CONSTRAINT comments_parent_id_fkey TO fk_tb_blog_comment_parent;
ALTER TABLE tb_blog_comment RENAME CONSTRAINT comments_author_id_fkey TO fk_tb_blog_comment_author;
ALTER INDEX ix_comments_post_created RENAME TO ix_tb_blog_comment_post_created;
ALTER INDEX ix_comments_parent RENAME TO ix_tb_blog_comment_parent;
ALTER SEQUENCE comments_id_seq RENAME TO tb_blog_comment_id_seq;

-- 5) 로그인 세션 (Spring Session JDBC: 속성 테이블은 <세션 테이블>_ATTRIBUTES 이름이어야 한다)
ALTER TABLE techblog_session RENAME TO tb_blog_session;
ALTER TABLE tb_blog_session RENAME CONSTRAINT pk_techblog_session TO pk_tb_blog_session;
ALTER INDEX uk_techblog_session_session_id RENAME TO uk_tb_blog_session_session_id;
ALTER INDEX ix_techblog_session_expiry_time RENAME TO ix_tb_blog_session_expiry_time;
ALTER INDEX ix_techblog_session_principal_name RENAME TO ix_tb_blog_session_principal_name;

ALTER TABLE techblog_session_attributes RENAME TO tb_blog_session_attributes;
ALTER TABLE tb_blog_session_attributes RENAME CONSTRAINT pk_techblog_session_attributes TO pk_tb_blog_session_attributes;
ALTER TABLE tb_blog_session_attributes RENAME CONSTRAINT fk_techblog_session_attributes_session TO fk_tb_blog_session_attributes_session;
