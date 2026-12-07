package com.seulgae.techblog.comment.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.seulgae.techblog.comment.dto.request.CommentRequestDTO;
import com.seulgae.techblog.comment.dto.response.CommentResponseDTO;
import com.seulgae.techblog.comment.repository.Comment;
import com.seulgae.techblog.comment.repository.CommentRepository;
import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.member.repository.MemberStatus;
import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 저장소를 목으로 대체해 댓글·대댓글 업무 규칙을 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 댓글 도메인 규칙 검증
 * @see CommentServiceImpl
 */
class CommentServiceImplTest {

    private static final long POST_ID = 10L;

    private CommentRepository comments;
    private PostRepository posts;
    private MemberRepository members;
    private CommentServiceImpl service;
    private final List<Comment> store = new ArrayList<>();
    private final List<Member> known = new ArrayList<>();
    private final AtomicLong ids = new AtomicLong(100);

    @BeforeEach
    void setUp() {
        comments = mock(CommentRepository.class);
        posts = mock(PostRepository.class);
        members = mock(MemberRepository.class);
        when(members.findAllById(any())).thenAnswer(inv -> {
            List<Long> wanted = new ArrayList<>();
            ((Iterable<?>) inv.getArgument(0)).forEach(x -> wanted.add((Long) x));
            return known.stream().filter(k -> wanted.contains(k.getId())).toList();
        });
        service = new CommentServiceImpl(comments, posts, members,
                Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC));
        Post post = new Post("a-post", "제목", "요약", "본문", "java", new String[] {"Java"},
                OffsetDateTime.parse("2026-12-01T00:00:00+09:00"));
        ReflectionTestUtils.setField(post, "id", POST_ID);
        when(posts.findBySlug("a-post")).thenReturn(Optional.of(post));
        when(comments.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", ids.incrementAndGet());
            store.add(c);
            return c;
        });
        when(comments.findById(any())).thenAnswer(inv -> store.stream()
                .filter(c -> c.getId().equals(inv.getArgument(0))).findFirst());
        when(comments.findByPostIdOrderByCreatedAtAscIdAsc(POST_ID)).thenAnswer(inv -> List.copyOf(store));
    }

    private MemberPrincipal member(long id, MemberGrade grade, String name) {
        Member m = Member.signup("user" + id, "x", "u" + id + "@example.com", name, "");
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "grade", grade);
        ReflectionTestUtils.setField(m, "status", MemberStatus.ACTIVE);
        when(members.findById(id)).thenReturn(Optional.of(m));
        known.add(m);
        return new MemberPrincipal(id, m.getUsername());
    }

    private static CommentRequestDTO body(String text, Long parentId) {
        return new CommentRequestDTO(text, parentId);
    }

    private static void assertStatus(Runnable action, HttpStatus status) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(status));
    }

    @Test
    void memberCanCommentAndReply() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        MemberPrincipal bob = member(2, MemberGrade.MEMBER, "밥");

        CommentResponseDTO top = service.create("a-post", body("첫 댓글", null), alice);
        CommentResponseDTO reply = service.create("a-post", body("답글", top.id()), bob);

        assertThat(reply.parentId()).isEqualTo(top.id());
        List<CommentResponseDTO> listed = service.list("a-post", alice);
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).authorName()).isEqualTo("앨리스");
        assertThat(listed.get(0).mine()).isTrue();
        assertThat(listed.get(0).replies()).hasSize(1);
        assertThat(listed.get(0).replies().get(0).authorName()).isEqualTo("밥");
        assertThat(listed.get(0).replies().get(0).mine()).isFalse();
    }

    @Test
    void replyToReplyIsRejected() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        CommentResponseDTO top = service.create("a-post", body("첫 댓글", null), alice);
        CommentResponseDTO reply = service.create("a-post", body("답글", top.id()), alice);

        assertThatThrownBy(() -> service.create("a-post", body("답글의 답글", reply.id()), alice))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getMessage()).isEqualTo("답글에는 답글을 달 수 없습니다.");
                });
    }

    @Test
    void parentFromAnotherPostIsRejected() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        Comment other = new Comment(99L, null, 1L, "다른 글 댓글", OffsetDateTime.now());
        ReflectionTestUtils.setField(other, "id", 555L);
        store.add(other);

        assertStatus(() -> service.create("a-post", body("답글", 555L), alice), HttpStatus.NOT_FOUND);
    }

    @Test
    void otherMemberCannotEditComment() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        MemberPrincipal bob = member(2, MemberGrade.MEMBER, "밥");
        CommentResponseDTO top = service.create("a-post", body("첫 댓글", null), alice);

        assertStatus(() -> service.update("a-post", top.id(), body("고침", null), bob), HttpStatus.FORBIDDEN);
        CommentResponseDTO edited = service.update("a-post", top.id(), body("고침", null), alice);
        assertThat(edited.body()).isEqualTo("고침");
    }

    @Test
    void commentOfAnotherPostCannotBeEditedOrDeletedThroughThisPost() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        Comment other = new Comment(99L, null, 1L, "다른 글 댓글", OffsetDateTime.now());
        ReflectionTestUtils.setField(other, "id", 556L);
        store.add(other);

        assertStatus(() -> service.update("a-post", 556L, body("고침", null), alice), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.delete("a-post", 556L, alice), HttpStatus.NOT_FOUND);
        assertThat(other.getBody()).isEqualTo("다른 글 댓글");
        assertThat(other.isDeleted()).isFalse();
    }

    @Test
    void onlyAuthorOrAdminCanDelete() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        MemberPrincipal bob = member(2, MemberGrade.MEMBER, "밥");
        MemberPrincipal admin = member(3, MemberGrade.ADMIN, "관리자");
        MemberPrincipal operator = member(4, MemberGrade.OPERATOR, "운영자");
        CommentResponseDTO top = service.create("a-post", body("첫 댓글", null), alice);

        assertStatus(() -> service.delete("a-post", top.id(), bob), HttpStatus.FORBIDDEN);
        assertStatus(() -> service.delete("a-post", top.id(), operator), HttpStatus.FORBIDDEN);
        service.delete("a-post", top.id(), admin);
        assertThat(service.list("a-post", alice)).isEmpty();
    }

    @Test
    void deletedParentWithRepliesShowsPlaceholder() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        MemberPrincipal bob = member(2, MemberGrade.MEMBER, "밥");
        CommentResponseDTO top = service.create("a-post", body("첫 댓글", null), alice);
        service.create("a-post", body("답글", top.id()), bob);
        CommentResponseDTO lonely = service.create("a-post", body("외톨이", null), alice);

        service.delete("a-post", top.id(), alice);
        service.delete("a-post", lonely.id(), alice);

        List<CommentResponseDTO> listed = service.list("a-post", alice);
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).deleted()).isTrue();
        assertThat(listed.get(0).body()).isEqualTo("삭제된 댓글입니다.");
        assertThat(listed.get(0).mine()).isFalse();
        assertThat(listed.get(0).replies()).hasSize(1);
    }

    @Test
    void deletedReplyIsHidden() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        CommentResponseDTO top = service.create("a-post", body("첫 댓글", null), alice);
        CommentResponseDTO reply = service.create("a-post", body("답글", top.id()), alice);

        service.delete("a-post", reply.id(), alice);

        assertThat(service.list("a-post", null).get(0).replies()).isEmpty();
    }

    @Test
    void anonymousViewerSeesNothingAsMine() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        service.create("a-post", body("첫 댓글", null), alice);

        assertThat(service.list("a-post", null).get(0).mine()).isFalse();
    }

    @Test
    void commentOnDeletedPostIs404() {
        MemberPrincipal alice = member(1, MemberGrade.MEMBER, "앨리스");
        Post gone = new Post("gone", "제목", "요약", "본문", "java", new String[] {},
                OffsetDateTime.parse("2026-12-01T00:00:00+09:00"));
        ReflectionTestUtils.setField(gone, "id", 77L);
        gone.markDeleted(OffsetDateTime.parse("2026-12-02T00:00:00+09:00"));
        when(posts.findBySlug("gone")).thenReturn(Optional.of(gone));

        assertStatus(() -> service.list("gone", null), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.create("gone", body("댓글", null), alice), HttpStatus.NOT_FOUND);
        assertStatus(() -> service.list("missing", null), HttpStatus.NOT_FOUND);
    }
}
