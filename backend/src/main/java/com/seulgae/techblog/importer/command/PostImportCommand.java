package com.seulgae.techblog.importer.command;

import com.seulgae.techblog.importer.service.LinkRewriter;
import com.seulgae.techblog.importer.service.MarkdownPostParser;
import com.seulgae.techblog.importer.service.ParsedPost;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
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
 * md 글을 DB 로 옮기는 1회용 명령이다. 이미 있는 slug 는 건너뛰므로 다시 실행해도 안전하다.
 * 가져온 글의 작성자는 활성 관리자(등급 3) 중 id 가 가장 작은 회원이며, 없으면 비워 둔다.
 * <pre>
 * 실행: --spring.profiles.active=local,import --import.dir=../backup/posts-md
 * </pre>
 *
 * @author seulgae
 * @version 1.0, 백업 폴더 기준 실행 예시와 가져온 글의 작성자 기록
 * @see MarkdownPostParser
 */
@Component
@Profile("import")
public class PostImportCommand implements ApplicationRunner {

    /**
     * 가져오기 결과이다.
     *
     * @param imported 새로 넣은 글 수
     * @param skipped 이미 있어 건너뛴 글 수
     * @author seulgae
     * @version 1.0, 결과 record Javadoc 추가
     * @see PostImportCommand
     */
    public record Result(int imported, int skipped) {}

    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final ConfigurableApplicationContext context;

    /**
     * 가져오기 명령을 만든다.
     *
     * @param postRepository 글 저장소
     * @param memberRepository 회원 저장소(작성자 지정용)
     * @param context 끝난 뒤 종료할 애플리케이션 컨텍스트
     */
    public PostImportCommand(PostRepository postRepository, MemberRepository memberRepository,
                             ConfigurableApplicationContext context) {
        this.postRepository = postRepository;
        this.memberRepository = memberRepository;
        this.context = context;
    }

    /**
     * {@code --import.dir} 폴더의 md 글을 가져오고 컨텍스트를 종료한다.
     *
     * @param args 실행 인자
     * @throws IOException 폴더·파일을 읽지 못할 때
     */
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

    /**
     * 폴더의 md 파일을 읽어 없는 slug 만 저장한다.
     *
     * @param dir md 파일이 있는 폴더
     * @return 가져온 수와 건너뛴 수
     * @throws IOException 폴더·파일을 읽지 못할 때
     */
    @Transactional
    public Result importDirectory(Path dir) throws IOException {
        List<Path> files;
        try (Stream<Path> stream = Files.list(dir)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".md")).sorted().toList();
        }
        Long authorId = memberRepository
                .findFirstByGradeAndStatusOrderByIdAsc(MemberGrade.ADMIN, MemberStatus.ACTIVE)
                .map(Member::getId).orElse(null);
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
                    parsed.tags().toArray(String[]::new), parsed.createdAt(), authorId));
            imported++;
        }
        return new Result(imported, skipped);
    }
}
