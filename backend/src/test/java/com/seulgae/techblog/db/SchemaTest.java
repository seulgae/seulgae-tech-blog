package com.seulgae.techblog.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * 테스트 DB(TEST_DB_URL)에 마이그레이션을 적용해 스키마와 기존 데이터 이관을 검증하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, V2 회원 등급·댓글 스키마 검증 추가
 * @see None
 */
@Tag("db")
class SchemaTest {

    private final String url = System.getenv("TEST_DB_URL");
    private final String user = System.getenv("DB_MIGRATOR_USERNAME");
    private final String password = System.getenv("DB_MIGRATOR_PASSWORD");

    private Flyway flyway(String target) {
        return Flyway.configure()
                .dataSource(url, user, password)
                .schemas("techblog")
                .defaultSchema("techblog")
                .createSchemas(false)
                .initSql("SET ROLE techblog_owner")
                .cleanDisabled(false)
                .target(target)
                .load();
    }

    private List<String> column(Statement statement, String sql) throws Exception {
        List<String> values = new ArrayList<>();
        try (var rs = statement.executeQuery(sql)) {
            while (rs.next()) values.add(rs.getString(1));
        }
        return values;
    }

    @Test
    void 마이그레이션_후_테이블과_카테고리_11개가_있다() throws Exception {
        Flyway flyway = flyway("latest");
        flyway.clean();
        flyway.migrate();

        try (var connection = DriverManager.getConnection(url, user, password);
             var statement = connection.createStatement()) {
            // migrator 는 테이블 권한이 없어 information_schema 에 보이지 않으므로 소유 역할로 조회한다.
            statement.execute("SET ROLE techblog_owner");
            List<String> tables = column(statement,
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = 'techblog' ORDER BY 1");
            assertThat(tables).contains("tb_blog_member", "tb_blog_category", "tb_blog_post",
                    "tb_blog_session", "tb_blog_session_attributes", "tb_blog_comment")
                    .doesNotContain("users", "categories", "posts", "comments", "techblog_session");

            List<String> categories = column(statement, "SELECT id FROM techblog.tb_blog_category ORDER BY sort_order");
            assertThat(categories).containsExactly("java", "spring-mybatis", "kafka-di", "sql-tuning",
                    "redis-cache", "sast-cwe", "linux-ops", "seulgae-odyssey", "seulgae-tech-lab",
                    "home-server", "project-review");
        }
    }

    @Test
    void v2AddsMemberColumnsAndComments() throws Exception {
        Flyway flyway = flyway("latest");
        flyway.clean();
        flyway.migrate();

        try (var connection = DriverManager.getConnection(url, user, password);
             var statement = connection.createStatement()) {
            statement.execute("SET ROLE techblog_owner");
            List<String> userColumns = column(statement,
                    "SELECT column_name FROM information_schema.columns "
                            + "WHERE table_schema = 'techblog' AND table_name = 'tb_blog_member'");
            assertThat(userColumns).contains("grade", "status", "email", "name", "signup_source",
                    "approved_at", "approved_by").doesNotContain("role");

            List<String> postColumns = column(statement,
                    "SELECT column_name FROM information_schema.columns "
                            + "WHERE table_schema = 'techblog' AND table_name = 'tb_blog_post'");
            assertThat(postColumns).contains("author_id");

            List<String> commentColumns = column(statement,
                    "SELECT column_name FROM information_schema.columns "
                            + "WHERE table_schema = 'techblog' AND table_name = 'tb_blog_comment'");
            assertThat(commentColumns).contains("id", "post_id", "parent_id", "author_id", "body",
                    "created_at", "updated_at", "deleted_at");
        }
    }

    /** 운영처럼 V1 상태에서 계정·글이 이미 있는 DB 에 V2·V3 을 적용하기 위해 Flyway target 으로 V1 까지만 먼저 적용한다. 이름이 바뀐 뒤에도 데이터가 남는지 본다. */
    @Test
    void existingUserBecomesActiveAdmin() throws Exception {
        flyway("1").clean();
        flyway("1").migrate();

        try (Connection connection = DriverManager.getConnection(url, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("SET ROLE techblog_owner");
            statement.execute("INSERT INTO techblog.users (username, password_hash) VALUES ('legacy', 'x')");
            statement.execute("INSERT INTO techblog.posts (slug, title, body_md, category_id) "
                    + "VALUES ('legacy-post', 't', 'b', 'java')");
        }

        flyway("latest").migrate();

        try (Connection connection = DriverManager.getConnection(url, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("SET ROLE techblog_owner");
            try (var rs = statement.executeQuery(
                    "SELECT u.grade, u.status, u.email, u.name, u.approved_at IS NOT NULL, p.author_id = u.id "
                            + "FROM techblog.tb_blog_member u, techblog.tb_blog_post p WHERE u.username = 'legacy'")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isEqualTo(3);
                assertThat(rs.getString(2)).isEqualTo("ACTIVE");
                assertThat(rs.getString(3)).isEqualTo("legacy@local.invalid");
                assertThat(rs.getString(4)).isEqualTo("legacy");
                assertThat(rs.getBoolean(5)).isTrue();
                assertThat(rs.getBoolean(6)).isTrue();
            }
        }
    }
}
