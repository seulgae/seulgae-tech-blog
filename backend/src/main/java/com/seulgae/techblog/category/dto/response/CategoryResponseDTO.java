package com.seulgae.techblog.category.dto.response;

import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 카테고리 그룹과 하위 카테고리별 글 수를 전달한다.
 *
 * @param groupId 그룹 식별자
 * @param groupLabel 그룹 표시 이름
 * @param subs 하위 카테고리 목록
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see Sub
 */
public record CategoryResponseDTO(String groupId, String groupLabel, List<Sub> subs) {

    /**
     * 하위 카테고리 한 건과 삭제되지 않은 글 수를 전달한다.
     *
     * @param id 카테고리 식별자
     * @param label 카테고리 표시 이름
     * @param count 삭제되지 않은 글 수
     * @author seulgae
     * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
     * @see "None"
     */
    public record Sub(String id, String label, long count) {
    }

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 CategoryResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
     * @see CategoryResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private String groupId;
        private String groupLabel;
        private List<Sub> subs;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public CategoryResponseDTO build() {
            return new CategoryResponseDTO(groupId, groupLabel, subs);
        }
    }
}
