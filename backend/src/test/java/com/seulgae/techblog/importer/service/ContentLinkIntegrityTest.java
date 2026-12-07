package com.seulgae.techblog.importer.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * 저장소의 backup/posts-md 106편을 실제로 읽어, 변환 후 내부 링크가 모두 있는 글을 가리키는지 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, importer 를 command/service 로 분리하며 백업 경로 반영
 * @see LinkRewriter
 */
class ContentLinkIntegrityTest {

    private static final Path CONTENT = Path.of("..", "backup", "posts-md");
    private static final Pattern POST_LINK = Pattern.compile("\\]\\(/posts/([a-z0-9-]+)");

    @Test
    void 모든_글이_파싱되고_변환된_내부_링크가_깨지지_않는다() throws Exception {
        List<Path> files;
        try (Stream<Path> stream = Files.list(CONTENT)) {
            files = stream.filter(p -> p.toString().endsWith(".md")).toList();
        }
        assertThat(files).hasSize(106);
        Set<String> slugs = files.stream().map(p -> p.getFileName().toString().replace(".md", ""))
                .collect(Collectors.toSet());

        List<String> broken = new ArrayList<>();
        int links = 0;
        for (Path file : files) {
            ParsedPost post = MarkdownPostParser.parse(file.getFileName().toString(),
                    Files.readString(file, StandardCharsets.UTF_8));
            String body = LinkRewriter.rewrite(post.bodyMd());
            assertThat(body).as(post.slug()).doesNotContain("](/blog");
            Matcher matcher = POST_LINK.matcher(body);
            while (matcher.find()) {
                links++;
                if (!slugs.contains(matcher.group(1))) broken.add(post.slug() + " -> " + matcher.group(1));
            }
        }
        assertThat(links).isEqualTo(384);
        assertThat(broken).isEmpty();
    }
}
