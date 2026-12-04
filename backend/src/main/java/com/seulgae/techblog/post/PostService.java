package com.seulgae.techblog.post;

import com.seulgae.techblog.category.CategoryRepository;
import com.seulgae.techblog.common.ApiException;
import com.seulgae.techblog.post.PostDtos.PostDetail;
import com.seulgae.techblog.post.PostDtos.PostLink;
import com.seulgae.techblog.post.PostDtos.PostPage;
import com.seulgae.techblog.post.PostDtos.PostRequest;
import com.seulgae.techblog.post.PostDtos.PostSummary;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 글 목록·상세·작성·수정·삭제를 처리합니다.
 * @author seulgae
 * @version 1.0, 글 API 업무 규칙
 */
@Service
public class PostService {

    static final int MAX_PAGE_SIZE = 50;

    private final PostRepository postRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public PostService(PostRepository postRepository, CategoryRepository categoryRepository, Clock clock) {
        this.postRepository = postRepository;
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PostPage list(String category, String tag, String q, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Post> result = postRepository.search(blankToNull(category), blankToNull(tag), blankToNull(q),
                PageRequest.of(Math.max(page, 0), safeSize));
        return new PostPage(result.map(PostSummary::of).getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PostDetail get(String slug) {
        Post post = findLive(slug);
        PostLink prev = postRepository.findOlder(post.getCreatedAt(), post.getId()).map(PostLink::of).orElse(null);
        PostLink next = postRepository.findNewer(post.getCreatedAt(), post.getId()).map(PostLink::of).orElse(null);
        return toDetail(post, prev, next);
    }

    @Transactional
    public PostDetail create(PostRequest request) {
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

    @Transactional
    public PostDetail update(String slug, PostRequest request) {
        if (!slug.equals(request.slug())) {
            throw ApiException.badRequest("주소(slug)는 바꿀 수 없습니다.");
        }
        requireCategory(request.categoryId());
        Post post = findLive(slug);
        post.update(request.title().strip(), request.summary().strip(), request.bodyMd(), request.categoryId(),
                tags(request), OffsetDateTime.now(clock));
        return get(slug);
    }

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

    private static String[] tags(PostRequest request) {
        return request.tags().stream().map(String::strip).distinct().toArray(String[]::new);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    static PostDetail toDetail(Post post, PostLink prev, PostLink next) {
        PostSummary s = PostSummary.of(post);
        return new PostDetail(s.slug(), s.title(), s.summary(), s.categoryId(), s.tags(), s.createdAt(),
                s.updatedAt(), post.getBodyMd(), prev, next);
    }
}
