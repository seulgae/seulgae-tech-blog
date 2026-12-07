package com.seulgae.techblog.comment.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 댓글을 조회·저장한다.
 *
 * @author seulgae
 * @version 1.0, 댓글 저장소 도입
 * @see Comment
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /**
     * 글의 모든 댓글(삭제된 것 포함)을 오래된 순으로 조회한다.
     *
     * @param postId 글 식별자
     * @return 댓글 목록
     */
    List<Comment> findByPostIdOrderByCreatedAtAscIdAsc(Long postId);

    /**
     * 삭제되지 않은 모든 댓글을 최신순으로 한 페이지 조회한다(관리자용).
     *
     * @param pageable 페이지 정보
     * @return 댓글 페이지
     */
    Page<Comment> findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(Pageable pageable);
}
