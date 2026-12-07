package com.seulgae.techblog.admin.dto.response;

import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 관리자 화면의 댓글 한 건과 그 댓글이 달린 글을 전달한다.
 *
 * @param id 댓글 식별자
 * @param parentId 부모 댓글 식별자(최상위 댓글이면 null)
 * @param authorName 작성자 이름
 * @param body 본문
 * @param postSlug 글 주소
 * @param postTitle 글 제목
 * @param createdAt 작성 시각
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record AdminCommentResponseDTO(long id, Long parentId, String authorName, String body, String postSlug, String postTitle, OffsetDateTime createdAt) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 AdminCommentResponseDTO을(를) 생성한다.
     *
     * @author seulgae
     * @version 1.0, 관리자 도메인 도입
     * @see AdminCommentResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private long id;
        private Long parentId;
        private String authorName;
        private String body;
        private String postSlug;
        private String postTitle;
        private OffsetDateTime createdAt;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public AdminCommentResponseDTO build() {
            return new AdminCommentResponseDTO(id, parentId, authorName, body, postSlug, postTitle, createdAt);
        }
    }
}
