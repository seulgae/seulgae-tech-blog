package com.seulgae.techblog.importer.command;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.techblog.importer.service.LinkRewriter;
import com.seulgae.techblog.importer.service.MarkdownPostParser;
import com.seulgae.techblog.importer.service.ParsedPost;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.post.repository.PostRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 테스트 DB 에 backup/posts-md 106편을 넣고, 재실행·본문 일치·작성자 지정을 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 백업 폴더 기준으로 바꾸고 본문 일치·작성자 단언 추가
 * @see PostImportCommand
 */
@Tag("db")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.datasource.username=${DB_USERNAME}",
        "spring.datasource.password=${DB_PASSWORD}",
        "spring.profiles.active=import-test",
})
class PostImportDbTest {

    private static final Path BACKUP = Path.of("..", "backup", "posts-md");

    @Autowired PostRepository postRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired JdbcTemplate jdbc;

    @Test
    void 두_번_실행하면_두_번째는_모두_건너뛴다() throws Exception {
        jdbc.update("DELETE FROM tb_blog_post");
        PostImportCommand command = new PostImportCommand(postRepository, memberRepository, null);

        assertThat(command.importDirectory(BACKUP)).isEqualTo(new PostImportCommand.Result(106, 0));
        assertThat(command.importDirectory(BACKUP)).isEqualTo(new PostImportCommand.Result(0, 106));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_blog_post", Integer.class)).isEqualTo(106);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_blog_post WHERE body_md LIKE '%](/blog%'", Integer.class))
                .isZero();
    }

    @Test
    void importedBodiesMatchBackup() throws Exception {
        jdbc.update("DELETE FROM tb_blog_post");
        new PostImportCommand(postRepository, memberRepository, null).importDirectory(BACKUP);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_blog_post", Integer.class)).isEqualTo(106);
        List<Path> files;
        try (Stream<Path> stream = Files.list(BACKUP)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".md")).toList();
        }
        for (Path file : files) {
            ParsedPost parsed = MarkdownPostParser.parse(file.getFileName().toString(),
                    Files.readString(file, StandardCharsets.UTF_8));
            String stored = jdbc.queryForObject("SELECT body_md FROM tb_blog_post WHERE slug = ?", String.class,
                    parsed.slug());
            assertThat(stored).as(parsed.slug()).isEqualTo(LinkRewriter.rewrite(parsed.bodyMd()));
        }
    }

    @Test
    void 가져온_글의_작성자는_첫_활성_관리자이고_없으면_비어_있다() throws Exception {
        jdbc.update("DELETE FROM tb_blog_post");
        new PostImportCommand(postRepository, memberRepository, null).importDirectory(BACKUP);

        List<Long> adminIds = jdbc.queryForList(
                "SELECT id FROM tb_blog_member WHERE grade = 3 AND status = 'ACTIVE' ORDER BY id LIMIT 1", Long.class);
        Long expected = adminIds.isEmpty() ? null : adminIds.get(0);
        List<Long> authors = jdbc.queryForList("SELECT DISTINCT author_id FROM tb_blog_post", Long.class);
        assertThat(authors).hasSize(1);
        assertThat(authors.get(0)).isEqualTo(expected);
    }
}
