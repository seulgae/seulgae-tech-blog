package com.seulgae.techblog.post.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.seulgae.techblog.category.repository.CategoryRepository;
import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import com.seulgae.techblog.post.dto.request.PostRequestDTO;
import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 저장소를 목으로 대체해 글 작성자 기록과 등급별 수정 권한 규칙을 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 글 작성자와 수정 권한 규칙 검증
 * @see PostServiceImpl
 */
class PostServiceImplTest {

    private PostRepository posts;
    private MemberRepository members;
    private PostServiceImpl service;

    @BeforeEach
    void setUp() {
        posts = mock(PostRepository.class);
        members = mock(MemberRepository.class);
        CategoryRepository categories = mock(CategoryRepository.class);
        when(categories.existsById(any())).thenReturn(true);
        service = new PostServiceImpl(posts, categories, members,
                Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC));
    }

    private MemberPrincipal member(long id, MemberGrade grade, String name) {
        Member m = Member.signup("user" + id, "x", "u" + id + "@example.com", name, "");
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "grade", grade);
        ReflectionTestUtils.setField(m, "status", MemberStatus.ACTIVE);
        when(members.findById(id)).thenReturn(Optional.of(m));
        return new MemberPrincipal(id, m.getUsername());
    }

    private Post post(Long authorId) {
        Post p = new Post("a-post", "제목", "요약", "본문", "java", new String[] {"Java"},
                OffsetDateTime.parse("2026-12-01T00:00:00+09:00"), authorId);
        when(posts.findBySlug("a-post")).thenReturn(Optional.of(p));
        return p;
    }

    private static PostRequestDTO request() {
        return new PostRequestDTO("a-post", "새 제목", "새 요약", "java", List.of("Java"), "새 본문");
    }

    private static void assertForbidden(Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(e.getMessage()).isEqualTo("이 글을 수정할 권한이 없습니다.");
        });
    }

    @Test
    void 운영자가_쓰면_작성자가_저장된다() {
        MemberPrincipal op = member(2, MemberGrade.OPERATOR, "운영자");
        when(posts.existsBySlug("a-post")).thenReturn(false);
        when(posts.findBySlug("a-post")).thenAnswer(inv -> Optional.empty());
        // save 로 넘어온 글을 잡아 이후 조회가 같은 글을 돌려주게 한다.
        when(posts.save(any(Post.class))).thenAnswer(inv -> {
            Post saved = inv.getArgument(0);
            when(posts.findBySlug("a-post")).thenReturn(Optional.of(saved));
            return saved;
        });

        var created = service.create(request(), op);

        assertThat(created.authorName()).isEqualTo("운영자");
        assertThat(created.canEdit()).isTrue();
        verify(posts).save(org.mockito.ArgumentMatchers.argThat((Post p) -> Long.valueOf(2).equals(p.getAuthorId())));
    }

    @Test
    void 일반_회원과_비로그인은_쓸_수_없다() {
        MemberPrincipal normal = member(1, MemberGrade.MEMBER, "일반");
        assertForbidden(() -> service.create(request(), normal));
        assertForbidden(() -> service.create(request(), null));
        verify(posts, never()).save(any());
    }

    @Test
    void 운영자는_자기_글을_수정하고_삭제한다() {
        MemberPrincipal op = member(2, MemberGrade.OPERATOR, "운영자");
        Post p = post(2L);
        assertThat(service.update("a-post", request(), op).bodyMd()).isEqualTo("새 본문");
        service.delete("a-post", op);
        assertThat(p.isDeleted()).isTrue();
    }

    @Test
    void 운영자는_남의_글을_수정할_수_없다() {
        MemberPrincipal op = member(2, MemberGrade.OPERATOR, "운영자");
        Post p = post(3L);
        assertForbidden(() -> service.update("a-post", request(), op));
        assertForbidden(() -> service.delete("a-post", op));
        assertThat(p.getTitle()).isEqualTo("제목");
        assertThat(p.isDeleted()).isFalse();
    }

    @Test
    void 권한_없는_수정은_slug나_카테고리_검증보다_먼저_거절된다() {
        MemberPrincipal op = member(2, MemberGrade.OPERATOR, "운영자");
        post(3L);
        PostRequestDTO other = new PostRequestDTO("other-slug", "제목", "요약", "java", List.of(), "본문");
        assertForbidden(() -> service.update("a-post", other, op));
    }

    @Test
    void 작성자_없는_글은_운영자가_수정할_수_없다() {
        MemberPrincipal op = member(2, MemberGrade.OPERATOR, "운영자");
        post(null);
        assertForbidden(() -> service.update("a-post", request(), op));
    }

    @Test
    void 관리자는_모든_글을_수정한다() {
        MemberPrincipal admin = member(9, MemberGrade.ADMIN, "관리자");
        Post p = post(3L);
        service.update("a-post", request(), admin);
        assertThat(p.getTitle()).isEqualTo("새 제목");
        service.delete("a-post", admin);
        assertThat(p.isDeleted()).isTrue();
    }

    @Test
    void 강등된_작성자는_자기_글도_수정할_수_없다() {
        // 세션 principal 은 그대로여도 DB 의 현재 등급(일반)으로 판단한다.
        MemberPrincipal demoted = member(2, MemberGrade.MEMBER, "강등됨");
        post(2L);
        assertForbidden(() -> service.update("a-post", request(), demoted));
        assertForbidden(() -> service.delete("a-post", demoted));
    }

    @Test
    void 비로그인이나_없는_회원은_수정할_수_없다() {
        post(2L);
        assertForbidden(() -> service.update("a-post", request(), null));
        assertForbidden(() -> service.delete("a-post", new MemberPrincipal(99, "ghost")));
    }

    @Test
    void 상세는_작성자_이름과_수정_가능_여부를_담는다() {
        MemberPrincipal author = member(2, MemberGrade.OPERATOR, "운영자");
        MemberPrincipal other = member(3, MemberGrade.OPERATOR, "다른 운영자");
        MemberPrincipal admin = member(9, MemberGrade.ADMIN, "관리자");
        post(2L);

        assertThat(service.get("a-post", author).canEdit()).isTrue();
        assertThat(service.get("a-post", other).canEdit()).isFalse();
        assertThat(service.get("a-post", admin).canEdit()).isTrue();
        assertThat(service.get("a-post", null).canEdit()).isFalse();
        assertThat(service.get("a-post", null).authorName()).isEqualTo("운영자");
    }

    @Test
    void 작성자가_없는_글의_작성자_이름은_빈_문자열이다() {
        post(null);
        assertThat(service.get("a-post", null).authorName()).isEmpty();
    }
}
