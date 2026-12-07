package com.seulgae.techblog.comment.controller;

import com.seulgae.techblog.comment.dto.request.CommentRequestDTO;
import com.seulgae.techblog.comment.dto.response.CommentResponseDTO;
import com.seulgae.techblog.comment.service.CommentService;
import com.seulgae.techblog.global.security.MemberPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 댓글 API 를 제공하는 REST 컨트롤러이다. 조회는 누구나, 쓰기는 로그인한 회원만 가능하며 수정·삭제는 서비스가 작성자·등급을 다시 확인한다.
 *
 * @author seulgae
 * @version 1.0, 댓글 API 도입
 * @see CommentService
 */
@RestController
@RequestMapping("/api/posts/{slug}/comments")
public class CommentController {

    private final CommentService commentService;

    /**
     * 댓글 서비스를 주입받는다.
     *
     * @param commentService 댓글 서비스
     */
    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /**
     * 글의 댓글 목록을 반환한다.
     *
     * @param slug 글 주소
     * @param principal 로그인한 회원(비로그인이면 null)
     * @return 최상위 댓글과 답글
     */
    @GetMapping
    public List<CommentResponseDTO> list(@PathVariable String slug, @AuthenticationPrincipal MemberPrincipal principal) {
        return commentService.list(slug, principal);
    }

    /**
     * 댓글 또는 답글을 작성한다.
     *
     * @param slug 글 주소
     * @param request 본문과 부모 댓글
     * @param principal 로그인한 회원
     * @return 작성한 댓글
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponseDTO create(@PathVariable String slug, @Valid @RequestBody CommentRequestDTO request,
                                     @AuthenticationPrincipal MemberPrincipal principal) {
        return commentService.create(slug, request, principal);
    }

    /**
     * 댓글을 수정한다.
     *
     * @param slug 글 주소
     * @param id 댓글 식별자
     * @param request 새 본문
     * @param principal 로그인한 회원
     * @return 수정한 댓글
     */
    @PutMapping("/{id}")
    public CommentResponseDTO update(@PathVariable String slug, @PathVariable long id,
                                     @Valid @RequestBody CommentRequestDTO request,
                                     @AuthenticationPrincipal MemberPrincipal principal) {
        return commentService.update(slug, id, request, principal);
    }

    /**
     * 댓글을 삭제한다.
     *
     * @param slug 글 주소
     * @param id 댓글 식별자
     * @param principal 로그인한 회원
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug, @PathVariable long id,
                       @AuthenticationPrincipal MemberPrincipal principal) {
        commentService.delete(slug, id, principal);
    }
}
