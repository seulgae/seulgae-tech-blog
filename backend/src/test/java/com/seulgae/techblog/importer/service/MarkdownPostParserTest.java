package com.seulgae.techblog.importer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

/**
 * md 파일 파싱 규칙을 검증하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, importer 를 command/service 로 분리하며 백업 경로 반영
 * @see MarkdownPostParser
 */
class MarkdownPostParserTest {

    @Test
    void frontmatter와_본문을_읽는다() {
        String raw = "---\r\ntitle: 제목: 부제\r\ndate: 2026-01-05\r\ncreatedAt: 2026-01-05T10:20:30+09:00\r\n"
                + "tags: Java, SSH, Java ,\r\nsummary: 요약\r\ncategory: linux-ops\r\n---\r\n\r\n본문 첫 줄\r\n";
        ParsedPost post = MarkdownPostParser.parse("jsch-to-mina-sshd.md", raw);

        assertThat(post.slug()).isEqualTo("jsch-to-mina-sshd");
        assertThat(post.title()).isEqualTo("제목: 부제");
        assertThat(post.tags()).containsExactly("Java", "SSH");
        assertThat(post.categoryId()).isEqualTo("linux-ops");
        assertThat(post.createdAt()).isEqualTo(OffsetDateTime.parse("2026-01-05T10:20:30+09:00"));
        assertThat(post.bodyMd()).isEqualTo("본문 첫 줄\n");
    }

    @Test
    void createdAt이_없으면_date의_자정_KST() {
        ParsedPost post = MarkdownPostParser.parse("a.md", "---\ntitle: t\ndate: 2026-02-03\ncategory: java\n---\nx");
        assertThat(post.createdAt()).isEqualTo(OffsetDateTime.parse("2026-02-03T00:00:00+09:00"));
        assertThat(post.tags()).isEmpty();
        assertThat(post.summary()).isEmpty();
    }

    @Test
    void 필수값이_없으면_파일_이름과_함께_실패() {
        assertThatThrownBy(() -> MarkdownPostParser.parse("b.md", "---\ntitle: t\ndate: 2026-02-03\n---\nx"))
                .hasMessageContaining("b.md").hasMessageContaining("category");
        assertThatThrownBy(() -> MarkdownPostParser.parse("c.md", "본문만"))
                .hasMessageContaining("c.md");
    }
}
