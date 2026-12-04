package com.seulgae.techblog.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** 테스트 DB(TEST_DB_URL)에 마이그레이션을 처음부터 적용해 스키마를 확인합니다. */
@Tag("db")
class SchemaTest {

    @Test
    void 마이그레이션_후_테이블과_카테고리_11개가_있다() throws Exception {
        String url = System.getenv("TEST_DB_URL");
        String user = System.getenv("DB_MIGRATOR_USERNAME");
        String password = System.getenv("DB_MIGRATOR_PASSWORD");

        Flyway flyway = Flyway.configure()
                .dataSource(url, user, password)
                .schemas("techblog")
                .defaultSchema("techblog")
                .createSchemas(false)
                .initSql("SET ROLE techblog_owner")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();

        try (var connection = DriverManager.getConnection(url, user, password);
             var statement = connection.createStatement()) {
            // migrator 는 테이블 권한이 없어 information_schema 에 보이지 않으므로 소유 역할로 조회한다.
            statement.execute("SET ROLE techblog_owner");
            List<String> tables = new ArrayList<>();
            try (var rs = statement.executeQuery(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = 'techblog' ORDER BY 1")) {
                while (rs.next()) tables.add(rs.getString(1));
            }
            assertThat(tables).contains("users", "categories", "posts",
                    "techblog_session", "techblog_session_attributes");

            List<String> categories = new ArrayList<>();
            try (var rs = statement.executeQuery("SELECT id FROM techblog.categories ORDER BY sort_order")) {
                while (rs.next()) categories.add(rs.getString(1));
            }
            assertThat(categories).containsExactly("java", "spring-mybatis", "kafka-di", "sql-tuning",
                    "redis-cache", "sast-cwe", "linux-ops", "seulgae-odyssey", "seulgae-tech-lab",
                    "home-server", "project-review");
        }
    }
}
