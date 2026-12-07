package com.seulgae.techblog.admin.dto.response;

import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 관리자 화면의 글 한 건을 전달한다.
 *
 * @param slug 글 주소
 * @param title 제목
 * @param categoryId 카테고리 식별자
 * @param authorName 작성자 이름(없으면 빈 문자열)
 * @param createdAt 작성 시각
 * @param updatedAt 수정 시각
 * @param deleted 삭제된 글이면 true
 * @param deletedAt 삭제 시각(삭제되지 않았으면 null)
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record AdminPostResponseDTO(String slug, String title, String categoryId, String authorName, OffsetDateTime createdAt, OffsetDateTime updatedAt, boolean deleted, OffsetDateTime deletedAt) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 AdminPostResponseDTO을(를) 생성한다.
     *
     * @author seulgae
     * @version 1.0, 관리자 도메인 도입
     * @see AdminPostResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private String slug;
        private String title;
        private String categoryId;
        private String authorName;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
        private boolean deleted;
        private OffsetDateTime deletedAt;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public AdminPostResponseDTO build() {
            return new AdminPostResponseDTO(slug, title, categoryId, authorName, createdAt, updatedAt, deleted, deletedAt);
        }
    }
}
