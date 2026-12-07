package com.seulgae.techblog.admin.service.impl;

import com.seulgae.techblog.admin.dto.response.AdminCommentResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminMemberResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPageResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPostResponseDTO;
import com.seulgae.techblog.admin.dto.response.CategoryCountResponseDTO;
import com.seulgae.techblog.admin.dto.response.DashboardResponseDTO;
import com.seulgae.techblog.admin.service.AdminResponseAssembler;
import com.seulgae.techblog.admin.service.AdminService;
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
import com.seulgae.techblog.post.dto.response.PostSummaryResponseDTO;
import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import com.seulgae.techblog.post.service.PostResponseAssembler;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관리자 업무 규칙(자기 계정·마지막 관리자 보호, 승인 기록, 글·댓글 삭제와 복구)과 대시보드 집계를 처리한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see AdminService
 */
@Service
public class AdminServiceImpl implements AdminService {

    static final int MAX_PAGE_SIZE = 100;
    private static final int RECENT_COUNT = 5;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String SELF_MESSAGE = "자기 계정은 바꿀 수 없습니다.";
    private static final String LAST_ADMIN_MESSAGE = "마지막 관리자는 바꿀 수 없습니다.";

    private final MemberRepository memberRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;

    /**
     * 관리자 기능에 필요한 저장소와 시계를 주입받는다.
     *
     * @param memberRepository 회원 저장소
     * @param postRepository 글 저장소
     * @param commentRepository 댓글 저장소
     * @param categoryRepository 카테고리 저장소
     * @param clock 시간 기준
     */
    public AdminServiceImpl(MemberRepository memberRepository, PostRepository postRepository,
                            CommentRepository commentRepository, CategoryRepository categoryRepository,
                            Clock clock) {
        this.memberRepository = memberRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public DashboardResponseDTO dashboard() {
        ZonedDateTime monthStart = ZonedDateTime.now(clock).withZoneSameInstant(SEOUL)
                .withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS);
        long thisMonth = postRepository.countByDeletedAtIsNullAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                monthStart.toOffsetDateTime(), monthStart.plusMonths(1).toOffsetDateTime());

        List<PostSummaryResponseDTO> recentPosts = postRepository.findTop5ByDeletedAtIsNullOrderByUpdatedAtDescIdDesc()
                .stream().map(PostResponseAssembler::toSummary).toList();

        Map<Integer, Long> byGrade = new LinkedHashMap<>();
        for (MemberGrade grade : MemberGrade.values()) {
            byGrade.put((int) grade.code(), memberRepository.countByGrade(grade));
        }
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (MemberStatus status : MemberStatus.values()) {
            byStatus.put(status.name(), memberRepository.countByStatus(status));
        }

        List<Comment> recent = commentRepository.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(
                PageRequest.of(0, RECENT_COUNT)).getContent();

        return AdminResponseAssembler.toDashboard(
                postRepository.countByDeletedAtIsNull(), thisMonth, postRepository.countByDeletedAtIsNotNull(),
                categoryCounts(), recentPosts, byGrade, byStatus, toCommentDtos(recent));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<AdminMemberResponseDTO> listMembers(String status) {
        List<Member> found = status == null || status.isBlank()
                ? memberRepository.findAllByOrderByCreatedAtDescIdDesc()
                : memberRepository.findByStatusOrderByCreatedAtDescIdDesc(parseStatus(status));
        return found.stream().map(AdminResponseAssembler::toMember).toList();
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public AdminMemberResponseDTO changeStatus(long id, String status, MemberPrincipal actor) {
        MemberStatus newStatus = parseStatus(status);
        if (newStatus == MemberStatus.PENDING) {
            throw ApiException.badRequest("승인 대기 상태로는 바꿀 수 없습니다.");
        }
        Member target = findMember(id);
        guardProtected(target, actor, newStatus != MemberStatus.ACTIVE);
        target.changeStatus(newStatus, actor.id(), OffsetDateTime.now(clock));
        return AdminResponseAssembler.toMember(target);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public AdminMemberResponseDTO changeGrade(long id, int grade, MemberPrincipal actor) {
        MemberGrade newGrade;
        try {
            newGrade = MemberGrade.of(grade);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("알 수 없는 등급입니다: " + grade);
        }
        Member target = findMember(id);
        guardProtected(target, actor, newGrade != MemberGrade.ADMIN);
        target.changeGrade(newGrade);
        return AdminResponseAssembler.toMember(target);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public AdminPageResponseDTO<AdminPostResponseDTO> listPosts(boolean includeDeleted, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), clampSize(size));
        Page<Post> result = includeDeleted
                ? postRepository.findAllByOrderByCreatedAtDescIdDesc(request)
                : postRepository.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(request);
        Map<Long, String> names = memberNames(result.getContent().stream().map(Post::getAuthorId).collect(Collectors.toSet()));
        List<AdminPostResponseDTO> items = result.getContent().stream()
                .map(p -> AdminResponseAssembler.toPost(p, names.getOrDefault(p.getAuthorId(), "")))
                .toList();
        return AdminResponseAssembler.toPage(items, result);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public AdminPostResponseDTO restorePost(String slug) {
        Post post = findPost(slug);
        post.restore();
        Map<Long, String> names = memberNames(Collections.singleton(post.getAuthorId()));
        return AdminResponseAssembler.toPost(post, names.getOrDefault(post.getAuthorId(), ""));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void deletePost(String slug) {
        Post post = findPost(slug);
        if (!post.isDeleted()) {
            post.markDeleted(OffsetDateTime.now(clock));
        }
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public AdminPageResponseDTO<AdminCommentResponseDTO> listComments(int page, int size) {
        Page<Comment> result = commentRepository.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(
                PageRequest.of(Math.max(page, 0), clampSize(size)));
        return AdminResponseAssembler.toPage(toCommentDtos(result.getContent()), result);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void deleteComment(long id) {
        Comment comment = commentRepository.findById(id)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> ApiException.notFound("댓글을 찾을 수 없습니다."));
        comment.markDeleted(OffsetDateTime.now(clock));
    }

    private List<CategoryCountResponseDTO> categoryCounts() {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : categoryRepository.countLivePostsByCategory()) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        return categoryRepository.findAllByOrderBySortOrder().stream()
                .filter(c -> counts.getOrDefault(c.getId(), 0L) > 0)
                .map((Category c) -> AdminResponseAssembler.toCategoryCount(c.getId(), c.getLabel(), counts.get(c.getId())))
                .toList();
    }

    /** 댓글들의 글·작성자를 한 번씩만 조회해 관리자용 DTO 로 바꾼다. */
    private List<AdminCommentResponseDTO> toCommentDtos(List<Comment> comments) {
        if (comments.isEmpty()) {
            return List.of();
        }
        Map<Long, Post> postsById = new HashMap<>();
        for (Post p : postRepository.findAllById(comments.stream().map(Comment::getPostId).collect(Collectors.toSet()))) {
            postsById.put(p.getId(), p);
        }
        Map<Long, String> names = memberNames(comments.stream().map(Comment::getAuthorId).collect(Collectors.toSet()));
        return comments.stream()
                .map(c -> AdminResponseAssembler.toComment(c, names.getOrDefault(c.getAuthorId(), ""),
                        postsById.get(c.getPostId())))
                .toList();
    }

    private Map<Long, String> memberNames(Set<Long> ids) {
        Map<Long, String> names = new HashMap<>();
        Set<Long> known = ids.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (known.isEmpty()) {
            return names;
        }
        for (Member m : memberRepository.findAllById(known)) {
            names.put(m.getId(), m.getName());
        }
        return names;
    }

    /** 자기 계정이거나, 바꾸면 ACTIVE 관리자가 사라지는 경우 409 로 막는다. */
    private void guardProtected(Member target, MemberPrincipal actor, boolean removesAdminAccess) {
        if (target.getId().equals(actor.id())) {
            throw ApiException.conflict(SELF_MESSAGE);
        }
        boolean activeAdmin = target.getGrade() == MemberGrade.ADMIN && target.getStatus() == MemberStatus.ACTIVE;
        if (removesAdminAccess && activeAdmin
                && memberRepository.countByGradeAndStatus(MemberGrade.ADMIN, MemberStatus.ACTIVE) <= 1) {
            throw ApiException.conflict(LAST_ADMIN_MESSAGE);
        }
    }

    private static MemberStatus parseStatus(String status) {
        try {
            return MemberStatus.valueOf(status.strip());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("알 수 없는 상태입니다: " + status);
        }
    }

    private static int clampSize(int size) {
        return Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    }

    private Member findMember(long id) {
        return memberRepository.findById(id).orElseThrow(() -> ApiException.notFound("회원을 찾을 수 없습니다."));
    }

    private Post findPost(String slug) {
        return postRepository.findBySlug(slug)
                .orElseThrow(() -> ApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }
}
