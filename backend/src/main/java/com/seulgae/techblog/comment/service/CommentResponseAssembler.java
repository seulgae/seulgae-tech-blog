package com.seulgae.techblog.comment.service;

import com.seulgae.techblog.comment.dto.response.CommentResponseDTO;
import com.seulgae.techblog.comment.repository.Comment;
import java.util.List;

/**
 * 댓글 엔티티를 HTTP 응답 DTO로 조립한다.
 *
 * @author seulgae
 * @version 1.0, 댓글 응답 조립 도입
 * @see CommentResponseDTO
 */
public final class CommentResponseAssembler {

    /** 삭제된 댓글 대신 보여 주는 문구이다. */
    public static final String DELETED_BODY = "삭제된 댓글입니다.";

    private CommentResponseAssembler() {
    }

    /**
     * 댓글을 응답 DTO로 바꾼다. 삭제된 댓글은 작성자와 본문을 감춘다.
     *
     * @param comment 댓글 엔티티
     * @param authorName 작성자 이름
     * @param mine 현재 회원이 작성한 댓글이면 true
     * @param replies 답글 목록
     * @return 댓글 DTO
     */
    public static CommentResponseDTO toResponse(Comment comment, String authorName, boolean mine,
                                                List<CommentResponseDTO> replies) {
        boolean deleted = comment.isDeleted();
        return CommentResponseDTO.builder()
                .id(comment.getId())
                .parentId(comment.getParentId())
                .authorName(deleted ? "" : authorName)
                .body(deleted ? DELETED_BODY : comment.getBody())
                .deleted(deleted)
                .mine(!deleted && mine)
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .replies(replies)
                .build();
    }
}
