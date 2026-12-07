package com.seulgae.techblog.post.service.impl;

import com.seulgae.techblog.category.repository.CategoryRepository;
import com.seulgae.techblog.global.exception.ApiException;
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
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostService
 */
@Service
public class PostServiceImpl implements PostService {

    static final int MAX_PAGE_SIZE = 50;

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;

    /**
     * 글 처리에 필요한 저장소와 시계를 주입받는다.
     *
     * @param postRepository 글 저장소
     * @param categoryRepository 카테고리 저장소
     * @param clock 시간 기준
     */
    public PostServiceImpl(PostRepository postRepository, CategoryRepository categoryRepository, Clock clock) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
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
    public PostDetailResponseDTO get(String slug) {
        Post post = findLive(slug);
        PostLinkResponseDTO prev = postRepository.findOlder(post.getCreatedAt(), post.getId())
                .map(PostResponseAssembler::toLink).orElse(null);
        PostLinkResponseDTO next = postRepository.findNewer(post.getCreatedAt(), post.getId())
                .map(PostResponseAssembler::toLink).orElse(null);
        return PostResponseAssembler.toDetail(post, prev, next);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO create(PostRequestDTO request) {
        requireCategory(request.categoryId());
        // 삭제된 글의 slug 도 다시 쓰지 않는다 (복구 경로 보존)
        if (postRepository.existsBySlug(request.slug())) {
            throw ApiException.conflict("이미 있는 주소(slug)입니다: " + request.slug());
        }
        Post post = new Post(request.slug(), request.title().strip(), request.summary().strip(), request.bodyMd(),
                request.categoryId(), tags(request), OffsetDateTime.now(clock));
        postRepository.save(post);
        return get(post.getSlug());
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public PostDetailResponseDTO update(String slug, PostRequestDTO request) {
        if (!slug.equals(request.slug())) {
            throw ApiException.badRequest("주소(slug)는 바꿀 수 없습니다.");
        }
        requireCategory(request.categoryId());
        Post post = findLive(slug);
        post.update(request.title().strip(), request.summary().strip(), request.bodyMd(), request.categoryId(),
                tags(request), OffsetDateTime.now(clock));
        return get(slug);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void delete(String slug) {
        findLive(slug).markDeleted(OffsetDateTime.now(clock));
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
