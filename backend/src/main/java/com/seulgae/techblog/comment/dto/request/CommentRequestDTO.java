package com.seulgae.techblog.comment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 댓글 작성·수정 요청 본문을 전달한다.
 *
 * @param body 댓글 본문(최대 2000자)
 * @param parentId 답글이면 부모 댓글 식별자, 최상위 댓글이면 null(수정 시에는 무시)
 * @author seulgae
 * @version 1.0, 댓글 요청 DTO 도입
 * @see "None"
 */
public record CommentRequestDTO(@NotBlank @Size(max = 2000) String body, Long parentId) {
}
