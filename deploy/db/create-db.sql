-- 기술 블로그 DB·역할 준비 (개발 VM, 운영 서버, CI 공용)
-- 실행: DB_PASSWORD, DB_MIGRATOR_PASSWORD 환경변수를 넣고 슈퍼유저로 실행한다. (peer 인증이라 -u postgres 필요)
--   sudo docker exec -i -u postgres -e DB_PASSWORD -e DB_MIGRATOR_PASSWORD postgresql psql -d postgres -f - < create-db.sql
--   techblog      : 앱 DB
--   techblog_test : DB 통합 테스트(gradlew dbTest) 전용 DB
-- 역할
--   techblog_owner    : 스키마·테이블 소유 (로그인 불가)
--   techblog_migrator : Flyway 실행 계정, SET ROLE techblog_owner 로 DDL
--   techblog_app      : 서비스 계정, DML만
\set ON_ERROR_STOP on
\getenv app_password DB_PASSWORD
\getenv migrator_password DB_MIGRATOR_PASSWORD

CREATE ROLE techblog_owner NOLOGIN;
CREATE ROLE techblog_migrator LOGIN PASSWORD :'migrator_password';
CREATE ROLE techblog_app LOGIN PASSWORD :'app_password';
GRANT techblog_owner TO techblog_migrator WITH ADMIN FALSE, INHERIT FALSE, SET TRUE;

CREATE DATABASE techblog OWNER techblog_owner;
CREATE DATABASE techblog_test OWNER techblog_owner;
REVOKE ALL ON DATABASE techblog FROM PUBLIC;
REVOKE ALL ON DATABASE techblog_test FROM PUBLIC;
GRANT CONNECT ON DATABASE techblog TO techblog_app, techblog_migrator;
GRANT CONNECT ON DATABASE techblog_test TO techblog_app, techblog_migrator;

\connect techblog
REVOKE ALL ON SCHEMA public FROM PUBLIC;
CREATE SCHEMA techblog AUTHORIZATION techblog_owner;
GRANT USAGE ON SCHEMA techblog TO techblog_app;
ALTER DEFAULT PRIVILEGES FOR ROLE techblog_owner IN SCHEMA techblog
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO techblog_app;
ALTER DEFAULT PRIVILEGES FOR ROLE techblog_owner IN SCHEMA techblog
    GRANT USAGE, SELECT ON SEQUENCES TO techblog_app;

\connect techblog_test
REVOKE ALL ON SCHEMA public FROM PUBLIC;
CREATE SCHEMA techblog AUTHORIZATION techblog_owner;
GRANT USAGE ON SCHEMA techblog TO techblog_app;
ALTER DEFAULT PRIVILEGES FOR ROLE techblog_owner IN SCHEMA techblog
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO techblog_app;
ALTER DEFAULT PRIVILEGES FOR ROLE techblog_owner IN SCHEMA techblog
    GRANT USAGE, SELECT ON SEQUENCES TO techblog_app;
