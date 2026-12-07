package com.seulgae.techblog.importer;

import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * md 글을 DB 로 옮기는 1회용 명령입니다. 이미 있는 slug 는 건너뛰므로 다시 실행해도 안전합니다.
 * 실행: --spring.profiles.active=local,import --import.dir=../content/posts
 * @author seulgae
 * @version 1.0, 포트폴리오 블로그 글 이전
 */
@Component
@Profile("import")
public class PostImportCommand implements ApplicationRunner {

    public record Result(int imported, int skipped) {}

    private final PostRepository postRepository;
    private final ConfigurableApplicationContext context;

    public PostImportCommand(PostRepository postRepository, ConfigurableApplicationContext context) {
        this.postRepository = postRepository;
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        List<String> dirs = args.getOptionValues("import.dir");
        if (dirs == null || dirs.size() != 1) {
            throw new IllegalArgumentException("--import.dir=<md 폴더> 를 한 번 지정하세요.");
        }
        Result result = importDirectory(Path.of(dirs.get(0)));
        System.out.println("imported=" + result.imported() + " skipped=" + result.skipped());
        context.close();
    }

    @Transactional
    public Result importDirectory(Path dir) throws IOException {
        List<Path> files;
        try (Stream<Path> stream = Files.list(dir)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".md")).sorted().toList();
        }
        int imported = 0;
        int skipped = 0;
        for (Path file : files) {
            ParsedPost parsed = MarkdownPostParser.parse(file.getFileName().toString(),
                    Files.readString(file, StandardCharsets.UTF_8));
            if (postRepository.existsBySlug(parsed.slug())) {
                skipped++;
                continue;
            }
            postRepository.save(new Post(parsed.slug(), parsed.title(), parsed.summary(),
                    LinkRewriter.rewrite(parsed.bodyMd()), parsed.categoryId(),
                    parsed.tags().toArray(String[]::new), parsed.createdAt()));
            imported++;
        }
        return new Result(imported, skipped);
    }
}
