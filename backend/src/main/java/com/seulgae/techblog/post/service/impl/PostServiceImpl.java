package com.seulgae.techblog.post.service.impl;

import com.seulgae.techblog.category.repository.CategoryRepository;
import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.post.dto.request.PostListRequestDTO;
import com.seulgae.techblog.post.dto.request.PostRequestDTO;
import com.seulgae.techblog.post.dto.response.PostDetailResponseDTO;
import com.seulgae.techblog.post.dto.response.PostLinkResponseDTO;
import com.seulgae.techblog.post.dto.response.PostPageResponseDTO;
import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import com.seulgae.techblog.post.service.PostResponseAssembler;
import com.seulgae.techblog.post.service.PostService;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 글 목록·상세·작성·수정·삭제 업무 규칙을 처리한다.
 *
 * @author seulgae
 * @version 1.1, 작성자 기록과 등급별 수정 권한 추가
 * @see PostService
 */
@Service
public class PostServiceImpl implements PostService {

    static final int MAX_PAGE_SIZE = 50;
    private static final String NO_PERMISSION = "이 글을 수정할 권한이 없습니다.";

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    /**
     * 글 처리에 필요한 저장소와 시계를 주입받는다.
     *
     * @param postRepository 글 저장소
     * @param categoryRepository 카테고리 저장소
     * @param memberRepository 회원 저장소(작성자 이름과 현재 등급 확인)
     * @param clock 시간 기준
     */
    public PostServiceImpl(PostRepository postRepository, CategoryRepository categoryRepository,
                           MemberRepository memberRepository, Clock clock) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
        this.memberRepository = memberRepository;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public PostPageResponseDTO list(PostListRequestDTO request) {
        int safeSize = Math.min(Math.max(request.size(), 1), MAX_PAGE_SIZE);
        Page<Post> result = postRepository.search(blankToNull(request.category()), blankToNull(request.tag()),
                blankToNull(request.q()), PageRequest.of(Math.max(request.page(), 0), safeSize));
        return PostResponseAssembler.toPage(result);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public PostDetailResponseDTO get(String slug, MemberPrincipal principal) {
        Post post = findLive(slug);
        PostLinkResponseDTO prev = postRepository.findOlder(post.getCreatedAt(), post.getId())
                .map(PostResponseAssembler::toLink).orElse(null);
        PostLinkResponseDTO next = postRepository.findNewer(post.getCreatedAt(), post.getId())
                .map(PostResponseAssembler::toLink).orElse(null);
        Member viewer = principal == null ? null : memberRepository.findById(principal.id()).orElse(null);
        return PostResponseAssembler.toDetail(post, prev, next, authorName(post), viewer != null && canEdit(post, viewer));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO create(PostRequestDTO request, MemberPrincipal principal) {
        Member author = currentMember(principal);
        if (author.getGrade().code() < MemberGrade.OPERATOR.code()) {
            throw ApiException.forbidden(NO_PERMISSION);
        }
        requireCategory(request.categoryId());
        // 삭제된 글의 slug 도 다시 쓰지 않는다 (복구 경로 보존)
        if (postRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("이미 있는 주소(slug)입니다: " + request.slug());
        }
        Post post = new Post(request.slug(), request.title().strip(), request.summary().strip(), request.bodyMd(),
                request.categoryId(), tags(request), OffsetDateTime.now(clock), author.getId());
        postRepository.save(post);
        return get(post.getSlug(), principal);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO update(String slug, PostRequestDTO request, MemberPrincipal principal) {
        if (!slug.equals(request.slug())) {
            throw ApiException.badRequest("주소(slug)는 바꿀 수 없습니다.");
        }
        requireCategory(request.categoryId());
        Post post = findLive(slug);
        requireEditable(post, principal);
        post.update(request.title().strip(), request.summary().strip(), request.bodyMd(), request.categoryId(),
                tags(request), OffsetDateTime.now(clock));
        return get(slug, principal);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void delete(String slug, MemberPrincipal principal) {
        Post post = findLive(slug);
        requireEditable(post, principal);
        post.markDeleted(OffsetDateTime.now(clock));
    }

    /** 회원의 현재(DB) 등급으로 수정 가능 여부를 정한다: 운영자 이상은 본인 글, 관리자는 모든 글. */
    private static boolean canEdit(Post post, Member member) {
        MemberGrade grade = member.getGrade();
        if (grade == MemberGrade.ADMIN) {
            return true;
        }
        return grade == MemberGrade.OPERATOR && post.getAuthorId() != null && post.getAuthorId().equals(member.getId());
    }

    private void requireEditable(Post post, MemberPrincipal principal) {
        if (!canEdit(post, currentMember(principal))) {
            throw ApiException.forbidden(NO_PERMISSION);
        }
    }

    private Member currentMember(MemberPrincipal principal) {
        if (principal == null) {
            throw ApiException.forbidden(NO_PERMISSION);
        }
        return memberRepository.findById(principal.id()).orElseThrow(() -> ApiException.forbidden(NO_PERMISSION));
    }

    private String authorName(Post post) {
        if (post.getAuthorId() == null) {
            return "";
        }
        return memberRepository.findById(post.getAuthorId()).map(Member::getName).orElse("");
    }

    private Post findLive(String slug) {
        return postRepository.findBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    private void requireCategory(String categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw ApiException.badRequest("없는 카테고리입니다: " + categoryId);
        }
    }

    private static String[] tags(PostRequestDTO request) {
        return request.tags().stream().map(String::strip).distinct().toArray(String[]::new);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
