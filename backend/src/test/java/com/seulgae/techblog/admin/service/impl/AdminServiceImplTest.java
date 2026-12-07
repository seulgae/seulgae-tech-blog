package com.seulgae.techblog.admin.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.seulgae.techblog.admin.dto.response.AdminCommentResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminMemberResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPageResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPostResponseDTO;
import com.seulgae.techblog.admin.dto.response.DashboardResponseDTO;
import com.seulgae.techblog.category.repository.Category;
import com.seulgae.techblog.category.repository.CategoryRepository;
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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 저장소를 목으로 대체해 관리자 보호 규칙(자기 계정·마지막 관리자)과 집계를 확인하는 테스트이다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 규칙 검증
 * @see AdminServiceImpl
 */
class AdminServiceImplTest {

    private static final MemberPrincipal ADMIN = new MemberPrincipal(1L, "admin");
    // 2026-12-31T16:00Z 는 서울 기준 2027-01-01 01:00 이라 "이번 달"은 2027년 1월이다.
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-31T16:00:00Z"), ZoneOffset.UTC);

    private MemberRepository members;
    private PostRepository posts;
    private CommentRepository comments;
    private CategoryRepository categories;
    private AdminServiceImpl service;

    @BeforeEach
    void setUp() {
        members = mock(MemberRepository.class);
        posts = mock(PostRepository.class);
        comments = mock(CommentRepository.class);
        categories = mock(CategoryRepository.class);
        service = new AdminServiceImpl(members, posts, comments, categories, CLOCK);
    }

    private Member member(long id, MemberGrade grade, MemberStatus status) {
        Member m = Member.signup("u" + id, "x", "u" + id + "@example.com", "이름" + id, "지인");
        ReflectionTestUtils.setField(m, "id", id);
        ReflectionTestUtils.setField(m, "grade", grade);
        ReflectionTestUtils.setField(m, "status", status);
        when(members.findById(id)).thenReturn(Optional.of(m));
        return m;
    }

    private Post post(long id, String slug, String category, boolean deleted) {
        Post p = new Post(slug, "제목 " + slug, "요약", "본문", category, new String[] {"Java"},
                OffsetDateTime.parse("2027-01-01T00:30:00+09:00"), 1L);
        ReflectionTestUtils.setField(p, "id", id);
        if (deleted) {
            p.markDeleted(OffsetDateTime.parse("2027-01-01T01:00:00+09:00"));
        }
        when(posts.findBySlug(slug)).thenReturn(Optional.of(p));
        return p;
    }

    private static void assertApi(Runnable call, HttpStatus status, String message) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(ApiException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(status);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }

    @Test
    void approvePendingMemberRecordsApprover() {
        Member pending = member(5, MemberGrade.MEMBER, MemberStatus.PENDING);

        AdminMemberResponseDTO result = service.changeStatus(5, "ACTIVE", ADMIN);

        assertThat(pending.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(pending.getApprovedBy()).isEqualTo(1L);
        assertThat(pending.getApprovedAt()).isEqualTo(OffsetDateTime.parse("2026-12-31T16:00:00Z"));
        assertThat(result.status()).isEqualTo("ACTIVE");
    }

    @Test
    void rejectedMemberCanBeActivatedLater() {
        Member rejected = member(5, MemberGrade.MEMBER, MemberStatus.REJECTED);

        service.changeStatus(5, "ACTIVE", ADMIN);

        assertThat(rejected.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(rejected.getApprovedBy()).isEqualTo(1L);
    }

    @Test
    void cannotChangeOwnStatusOrGrade() {
        member(1, MemberGrade.ADMIN, MemberStatus.ACTIVE);

        assertApi(() -> service.changeStatus(1, "SUSPENDED", ADMIN), HttpStatus.CONFLICT, "자기 계정은 바꿀 수 없습니다.");
        assertApi(() -> service.changeGrade(1, 1, ADMIN), HttpStatus.CONFLICT, "자기 계정은 바꿀 수 없습니다.");
    }

    @Test
    void cannotSetStatusToPending() {
        Member m = member(5, MemberGrade.MEMBER, MemberStatus.ACTIVE);

        assertApi(() -> service.changeStatus(5, "PENDING", ADMIN), HttpStatus.BAD_REQUEST, "승인 대기 상태로는 바꿀 수 없습니다.");
        assertThat(m.getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    void cannotDemoteOrSuspendLastAdmin() {
        Member last = member(2, MemberGrade.ADMIN, MemberStatus.ACTIVE);
        when(members.countByGradeAndStatus(MemberGrade.ADMIN, MemberStatus.ACTIVE)).thenReturn(1L);

        assertApi(() -> service.changeGrade(2, 2, ADMIN), HttpStatus.CONFLICT, "마지막 관리자는 바꿀 수 없습니다.");
        assertApi(() -> service.changeStatus(2, "SUSPENDED", ADMIN), HttpStatus.CONFLICT, "마지막 관리자는 바꿀 수 없습니다.");
        assertThat(last.getGrade()).isEqualTo(MemberGrade.ADMIN);
        assertThat(last.getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    void canDemoteAdminWhenAnotherActiveAdminExists() {
        Member other = member(2, MemberGrade.ADMIN, MemberStatus.ACTIVE);
        when(members.countByGradeAndStatus(MemberGrade.ADMIN, MemberStatus.ACTIVE)).thenReturn(2L);

        service.changeGrade(2, 2, ADMIN);

        assertThat(other.getGrade()).isEqualTo(MemberGrade.OPERATOR);
    }

    @Test
    void promotingMemberToAdminIsAllowed() {
        Member m = member(3, MemberGrade.MEMBER, MemberStatus.ACTIVE);

        service.changeGrade(3, 3, ADMIN);

        assertThat(m.getGrade()).isEqualTo(MemberGrade.ADMIN);
    }

    @Test
    void invalidStatusGradeAndUnknownMemberAreRejected() {
        member(3, MemberGrade.MEMBER, MemberStatus.ACTIVE);
        when(members.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(3, "BOGUS", ADMIN))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> service.changeGrade(3, 9, ADMIN))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> service.changeGrade(99, 2, ADMIN))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void listMembersFiltersByStatus() {
        Member pending = member(5, MemberGrade.MEMBER, MemberStatus.PENDING);
        when(members.findByStatusOrderByCreatedAtDescIdDesc(MemberStatus.PENDING)).thenReturn(List.of(pending));

        List<AdminMemberResponseDTO> result = service.listMembers("PENDING");

        assertThat(result).extracting(AdminMemberResponseDTO::id).containsExactly(5L);
        assertThat(result.get(0).grade()).isEqualTo(1);
        assertApi(() -> service.listMembers("BOGUS"), HttpStatus.BAD_REQUEST, "알 수 없는 상태입니다: BOGUS");
    }

    @Test
    void restoreDeletedPostClearsDeletedAt() {
        Post deleted = post(10, "gone", "java", true);
        when(members.findAllById(any())).thenReturn(List.of());

        AdminPostResponseDTO result = service.restorePost("gone");

        assertThat(deleted.isDeleted()).isFalse();
        assertThat(result.deleted()).isFalse();
    }

    @Test
    void deletePostMarksDeletedAndMissingIs404() {
        Post live = post(10, "live", "java", false);
        when(posts.findBySlug("nope")).thenReturn(Optional.empty());

        service.deletePost("live");

        assertThat(live.getDeletedAt()).isEqualTo(OffsetDateTime.parse("2026-12-31T16:00:00Z"));
        assertThatThrownBy(() -> service.deletePost("nope"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteCommentMarksDeleted() {
        Comment c = new Comment(10L, null, 5L, "본문", OffsetDateTime.parse("2027-01-01T00:30:00+09:00"));
        ReflectionTestUtils.setField(c, "id", 7L);
        when(comments.findById(7L)).thenReturn(Optional.of(c));

        service.deleteComment(7);

        assertThat(c.isDeleted()).isTrue();
        when(comments.findById(8L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deleteComment(8))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void listCommentsBatchLoadsPostsAndAuthorsOnce() {
        Comment c1 = new Comment(10L, null, 5L, "첫째", OffsetDateTime.parse("2027-01-01T00:30:00+09:00"));
        Comment c2 = new Comment(11L, 1L, 5L, "둘째", OffsetDateTime.parse("2027-01-01T00:20:00+09:00"));
        ReflectionTestUtils.setField(c1, "id", 1L);
        ReflectionTestUtils.setField(c2, "id", 2L);
        when(comments.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(c1, c2), PageRequest.of(0, 20), 2));
        Post p10 = post(10, "a-post", "java", false);
        Post p11 = post(11, "b-post", "java", false);
        when(posts.findAllById(any())).thenReturn(List.of(p10, p11));
        Member author = member(5, MemberGrade.MEMBER, MemberStatus.ACTIVE);
        when(members.findAllById(any())).thenReturn(List.of(author));

        AdminPageResponseDTO<AdminCommentResponseDTO> page = service.listComments(0, 20);

        assertThat(page.total()).isEqualTo(2);
        assertThat(page.items()).extracting(AdminCommentResponseDTO::postSlug).containsExactly("a-post", "b-post");
        assertThat(page.items().get(0).postTitle()).isEqualTo("제목 a-post");
        assertThat(page.items().get(0).authorName()).isEqualTo("이름5");
        verify(posts, times(1)).findAllById(any());
        verify(members, times(1)).findAllById(any());
    }

    @Test
    void dashboardAggregatesCountsUsingSeoulMonth() {
        OffsetDateTime from = OffsetDateTime.parse("2027-01-01T00:00:00+09:00");
        OffsetDateTime to = OffsetDateTime.parse("2027-02-01T00:00:00+09:00");
        when(posts.countByDeletedAtIsNull()).thenReturn(2L);
        when(posts.countByDeletedAtIsNotNull()).thenReturn(1L);
        when(posts.countByDeletedAtIsNullAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to)).thenReturn(2L);
        Post a = post(1, "a", "java", false);
        Post b = post(2, "b", "spring", false);
        when(posts.findTop5ByDeletedAtIsNullOrderByUpdatedAtDescIdDesc()).thenReturn(List.of(a, b));
        Category java = mock(Category.class);
        when(java.getId()).thenReturn("java");
        when(java.getLabel()).thenReturn("자바");
        Category spring = mock(Category.class);
        when(spring.getId()).thenReturn("spring");
        when(spring.getLabel()).thenReturn("스프링");
        Category empty = mock(Category.class);
        when(empty.getId()).thenReturn("empty");
        when(empty.getLabel()).thenReturn("빈 카테고리");
        when(categories.findAllByOrderBySortOrder()).thenReturn(List.of(java, spring, empty));
        when(categories.countLivePostsByCategory()).thenReturn(List.of(new Object[] {"java", 1L}, new Object[] {"spring", 1L}));
        when(members.countByGrade(MemberGrade.MEMBER)).thenReturn(4L);
        when(members.countByGrade(MemberGrade.OPERATOR)).thenReturn(1L);
        when(members.countByGrade(MemberGrade.ADMIN)).thenReturn(2L);
        when(members.countByStatus(MemberStatus.PENDING)).thenReturn(3L);
        when(members.countByStatus(MemberStatus.ACTIVE)).thenReturn(4L);
        when(comments.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(eq(PageRequest.of(0, 5))))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 5), 0));

        DashboardResponseDTO dash = service.dashboard();

        assertThat(dash.totalPosts()).isEqualTo(2);
        assertThat(dash.deletedPosts()).isEqualTo(1);
        assertThat(dash.postsThisMonth()).isEqualTo(2);
        assertThat(dash.byCategory()).extracting("categoryId").containsExactly("java", "spring");
        assertThat(dash.recentPosts()).extracting("slug").containsExactly("a", "b");
        assertThat(dash.membersByGrade()).containsEntry(1, 4L).containsEntry(2, 1L).containsEntry(3, 2L);
        assertThat(dash.membersByStatus()).containsEntry("PENDING", 3L).containsEntry("ACTIVE", 4L)
                .containsEntry("REJECTED", 0L).containsEntry("SUSPENDED", 0L);
        assertThat(dash.pendingMembers()).isEqualTo(3);
        assertThat(dash.recentComments()).isEmpty();
    }
}
