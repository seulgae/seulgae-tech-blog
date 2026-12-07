package com.seulgae.techblog.admin.dto.response;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 카테고리별 글 수를 전달한다.
 *
 * @param categoryId 카테고리 식별자
 * @param label 카테고리 표시 이름
 * @param count 삭제되지 않은 글 수
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record CategoryCountResponseDTO(String categoryId, String label, long count) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 CategoryCountResponseDTO을(를) 생성한다.
     *
     * @author seulgae
     * @version 1.0, 관리자 도메인 도입
     * @see CategoryCountResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private String categoryId;
        private String label;
        private long count;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public CategoryCountResponseDTO build() {
            return new CategoryCountResponseDTO(categoryId, label, count);
        }
    }
}
