package com.seulgae.techblog.comment.service;

import com.seulgae.techblog.comment.dto.request.CommentRequestDTO;
import com.seulgae.techblog.comment.dto.response.CommentResponseDTO;
import com.seulgae.techblog.global.security.MemberPrincipal;
import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 댓글과 한 단계 답글의 조회·작성·수정·삭제 기능을 정의한다.
 *
 * @author seulgae
 * @version 1.0, 댓글 서비스 도입
 * @see "None"
 */
public interface CommentService {

    /**
     * 글의 최상위 댓글과 답글을 오래된 순으로 조회한다.
     *
     * @param slug 글 주소
     * @param principal 로그인한 회원(비로그인이면 null)
     * @return 최상위 댓글 목록
     */
    List<CommentResponseDTO> list(String slug, MemberPrincipal principal);

    /**
     * 댓글 또는 답글을 작성한다.
     *
     * @param slug 글 주소
     * @param request 본문과 부모 댓글
     * @param principal 로그인한 회원
     * @return 작성한 댓글
     */
    CommentResponseDTO create(String slug, CommentRequestDTO request, MemberPrincipal principal);

    /**
     * 본인 댓글의 본문을 수정한다.
     *
     * @param slug 글 주소
     * @param id 댓글 식별자
     * @param request 새 본문
     * @param principal 로그인한 회원
     * @return 수정한 댓글
     */
    CommentResponseDTO update(String slug, long id, CommentRequestDTO request, MemberPrincipal principal);

    /**
     * 댓글을 삭제한다. 본인 또는 관리자만 할 수 있다.
     *
     * @param slug 글 주소
     * @param id 댓글 식별자
     * @param principal 로그인한 회원
     */
    void delete(String slug, long id, MemberPrincipal principal);

    /**
     * 관리자 화면용으로 삭제되지 않은 댓글을 최신순으로 한 페이지 조회한다(답글은 평평하게 포함).
     *
     * @param page 0부터 시작하는 쪽 번호
     * @param size 쪽 크기
     * @return 댓글 페이지(replies 는 비어 있음)
     */
    Page<CommentResponseDTO> listForAdmin(int page, int size);
}
