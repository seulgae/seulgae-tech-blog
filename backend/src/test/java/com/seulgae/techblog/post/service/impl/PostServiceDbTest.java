package com.seulgae.techblog.post.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.seulgae.techblog.category.service.CategoryService;
import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.post.dto.request.PostListRequestDTO;
import com.seulgae.techblog.post.dto.request.PostRequestDTO;
import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import com.seulgae.techblog.post.service.PostService;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 테스트 DB(TEST_DB_URL)에서 글 업무 규칙을 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostServiceImpl
 */
@Tag("db")
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL}",
        "spring.datasource.username=${DB_USERNAME}",
        "spring.datasource.password=${DB_PASSWORD}",
})
class PostServiceDbTest {

    @Autowired PostService postService;
    @Autowired PostRepository postRepository;
    @Autowired CategoryService categoryService;
    @Autowired JdbcTemplate jdbc;

    private static PostRequestDTO request(String slug, String category, List<String> tags, String body) {
        return new PostRequestDTO(slug, "제목 " + slug, "요약 " + slug, category, tags, body);
    }

    private void insert(String slug, String category, String createdAt, String... tags) {
        postRepository.save(new Post(slug, "제목 " + slug, "요약", "본문 " + slug, category, tags,
                OffsetDateTime.parse(createdAt)));
    }

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM posts");
    }

    @Test
    void 목록은_최신순이고_카테고리_태그_검색으로_거른다() {
        insert("old-java", "java", "2026-01-01T00:00:00+09:00", "Java");
        insert("mid-sql", "sql-tuning", "2026-02-01T00:00:00+09:00", "SQL", "Oracle");
        insert("new-java", "java", "2026-03-01T00:00:00+09:00", "Java", "Spring");

        assertThat(postService.list(new PostListRequestDTO(null, null, null, 0, 20)).items())
                .extracting("slug").containsExactly("new-java", "mid-sql", "old-java");
        assertThat(postService.list(new PostListRequestDTO("java", null, null, 0, 20)).items())
                .extracting("slug").containsExactly("new-java", "old-java");
        assertThat(postService.list(new PostListRequestDTO(null, "Oracle", null, 0, 20)).items())
                .extracting("slug").containsExactly("mid-sql");
        assertThat(postService.list(new PostListRequestDTO(null, null, "본문 MID", 0, 20)).items())
                .extracting("slug").containsExactly("mid-sql");
        var page = postService.list(new PostListRequestDTO(null, null, null, 1, 2));
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.items()).extracting("slug").containsExactly("old-java");
    }

    @Test
    void 상세는_이전_다음_글을_붙인다() {
        insert("a", "java", "2026-01-01T00:00:00+09:00");
        insert("b", "java", "2026-02-01T00:00:00+09:00");
        insert("c", "java", "2026-03-01T00:00:00+09:00");

        var detail = postService.get("b");
        assertThat(detail.prev().slug()).isEqualTo("a");
        assertThat(detail.next().slug()).isEqualTo("c");
        assertThat(postService.get("a").prev()).isNull();
        assertThat(postService.get("c").next()).isNull();
    }

    @Test
    void 작성_수정_삭제와_삭제한_slug_재사용_금지() {
        var created = postService.create(request("my-post", "java", List.of("Java", "Java ", "JPA"), "# 처음"));
        assertThat(created.tags()).containsExactly("Java", "JPA");

        var updated = postService.update("my-post", request("my-post", "spring-mybatis", List.of("Spring"), "# 수정"));
        assertThat(updated.bodyMd()).isEqualTo("# 수정");
        assertThat(updated.categoryId()).isEqualTo("spring-mybatis");

        assertThatThrownBy(() -> postService.create(request("my-post", "java", List.of(), "x")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));

        postService.delete("my-post");
        assertThatThrownBy(() -> postService.get("my-post"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(postService.list(new PostListRequestDTO(null, null, null, 0, 20)).total()).isZero();
        assertThatThrownBy(() -> postService.create(request("my-post", "java", List.of(), "x")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM posts WHERE slug='my-post'", Integer.class)).isEqualTo(1);
    }

    @Test
    void 없는_카테고리와_slug_변경은_400() {
        assertThatThrownBy(() -> postService.create(request("x", "nope", List.of(), "x")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        postService.create(request("x", "java", List.of(), "x"));
        assertThatThrownBy(() -> postService.update("x", request("y", "java", List.of(), "x")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void 카테고리별_글_수는_삭제된_글을_빼고_센다() {
        insert("a", "java", "2026-01-01T00:00:00+09:00");
        insert("b", "java", "2026-02-01T00:00:00+09:00");
        postService.delete("b");

        var java = categoryService.categories().stream()
                .flatMap(g -> g.subs().stream()).filter(s -> s.id().equals("java")).findFirst().orElseThrow();
        assertThat(java.count()).isEqualTo(1);
    }
}
