package com.seulgae.techblog.importer;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.techblog.post.repository.PostRepository;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** 테스트 DB 에 106편을 넣고, 다시 실행해도 늘지 않는지 확인합니다. */
@Tag("db")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.datasource.username=${DB_USERNAME}",
        "spring.datasource.password=${DB_PASSWORD}",
        "spring.profiles.active=import-test",
})
class PostImportDbTest {

    @Autowired PostRepository postRepository;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 두_번_실행하면_두_번째는_모두_건너뛴다() throws Exception {
        jdbc.update("DELETE FROM posts");
        PostImportCommand command = new PostImportCommand(postRepository, null);
        Path dir = Path.of("..", "content", "posts");

        assertThat(command.importDirectory(dir)).isEqualTo(new PostImportCommand.Result(106, 0));
        assertThat(command.importDirectory(dir)).isEqualTo(new PostImportCommand.Result(0, 106));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM posts", Integer.class)).isEqualTo(106);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM posts WHERE body_md LIKE '%](/blog%'", Integer.class))
                .isZero();
    }
}
