package com.seulgae.techblog.comment.dto.response;

import java.time.OffsetDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 댓글 한 건과 그 답글 목록을 전달한다.
 *
 * @param id 댓글 식별자
 * @param parentId 부모 댓글 식별자(최상위 댓글이면 null)
 * @param authorName 작성자 이름(삭제된 댓글이면 빈 문자열)
 * @param body 본문(삭제된 댓글이면 안내 문구)
 * @param deleted 삭제된 댓글이면 true
 * @param mine 현재 로그인한 회원이 작성한 댓글이면 true
 * @param createdAt 작성 시각
 * @param updatedAt 수정 시각
 * @param replies 답글 목록(오래된 순)
 * @author seulgae
 * @version 1.0, 댓글 응답 DTO 도입
 * @see "None"
 */
public record CommentResponseDTO(long id, Long parentId, String authorName, String body, boolean deleted, boolean mine, OffsetDateTime createdAt, OffsetDateTime updatedAt, List<CommentResponseDTO> replies) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 CommentResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 댓글 응답 DTO 도입
     * @see CommentResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private long id;
        private Long parentId;
        private String authorName;
        private String body;
        private boolean deleted;
        private boolean mine;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
        private List<CommentResponseDTO> replies;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public CommentResponseDTO build() {
            return new CommentResponseDTO(id, parentId, authorName, body, deleted, mine, createdAt, updatedAt, replies);
        }
    }
}
