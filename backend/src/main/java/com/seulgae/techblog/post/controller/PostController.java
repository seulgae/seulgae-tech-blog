package com.seulgae.techblog.post.controller;

import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.post.dto.request.PostListRequestDTO;
import com.seulgae.techblog.post.dto.request.PostRequestDTO;
import com.seulgae.techblog.post.dto.response.PostDetailResponseDTO;
import com.seulgae.techblog.post.dto.response.PostPageResponseDTO;
import com.seulgae.techblog.post.service.PostService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 글 API 를 제공하는 REST 컨트롤러이다. 조회는 누구나, 쓰기는 운영자 이상만 가능하며 수정·삭제는 서비스가 작성자·등급을 다시 확인한다.
 *
 * @author seulgae
 * @version 1.1, 로그인 회원을 서비스에 전달
 * @see PostService
 */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    /**
     * 글 서비스를 주입받는다.
     *
     * @param postService 글 서비스
     */
    public PostController(PostService postService) {
        this.postService = postService;
    }

    /**
     * 조건에 맞는 글 목록을 반환한다.
     *
     * @param request 카테고리·태그·검색어·페이지 조건
     * @return 글 목록 페이지
     */
    @GetMapping
    public PostPageResponseDTO list(@ModelAttribute PostListRequestDTO request) {
        return postService.list(request);
    }

    /**
     * 글 상세를 반환한다.
     *
     * @param slug 글 주소
     * @param principal 로그인한 회원(비로그인이면 null)
     * @return 글 상세
     */
    @GetMapping("/{slug}")
    public PostDetailResponseDTO get(@PathVariable String slug, @AuthenticationPrincipal MemberPrincipal principal) {
        return postService.get(slug, principal);
    }

    /**
     * 새 글을 작성한다.
     *
     * @param request 글 내용
     * @param principal 로그인한 회원
     * @return 작성한 글 상세
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetailResponseDTO create(@Valid @RequestBody PostRequestDTO request,
                                        @AuthenticationPrincipal MemberPrincipal principal) {
        return postService.create(request, principal);
    }

    /**
     * 글을 수정한다.
     *
     * @param slug 수정할 글 주소
     * @param request 수정할 글 내용
     * @param principal 로그인한 회원
     * @return 수정한 글 상세
     */
    @PutMapping("/{slug}")
    public PostDetailResponseDTO update(@PathVariable String slug, @Valid @RequestBody PostRequestDTO request,
                                        @AuthenticationPrincipal MemberPrincipal principal) {
        return postService.update(slug, request, principal);
    }

    /**
     * 글을 삭제한다.
     *
     * @param slug 삭제할 글 주소
     * @param principal 로그인한 회원
     */
    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug, @AuthenticationPrincipal MemberPrincipal principal) {
        postService.delete(slug, principal);
    }
}
