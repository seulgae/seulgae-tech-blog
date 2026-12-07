package com.seulgae.techblog.importer.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 옛 블로그 링크 변환 규칙을 검증하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, importer 를 command/service 로 분리하며 백업 경로 반영
 * @see LinkRewriter
 */
class LinkRewriterTest {

    @Test
    void 링크_문법의_옛_블로그_주소만_바꾼다() {
        String md = "[글](/blog/a-b) · [목록](/blog?category=java) · [홈](/blog) · [앵커](/blog/x#h2)\n"
                + "텍스트 /blog/a 는 링크가 아니다";
        assertThat(LinkRewriter.rewrite(md)).isEqualTo(
                "[글](/posts/a-b) · [목록](/?category=java) · [홈](/) · [앵커](/posts/x#h2)\n"
                        + "텍스트 /blog/a 는 링크가 아니다");
    }

    @Test
    void 코드블록과_인라인_코드_안은_그대로_둔다() {
        String md = "```md\n[글](/blog/a)\n```\n`[글](/blog/b)` 와 [글](/blog/c)\n~~~\n](/blog/d)\n~~~";
        assertThat(LinkRewriter.rewrite(md)).isEqualTo(
                "```md\n[글](/blog/a)\n```\n`[글](/blog/b)` 와 [글](/posts/c)\n~~~\n](/blog/d)\n~~~");
    }
}
