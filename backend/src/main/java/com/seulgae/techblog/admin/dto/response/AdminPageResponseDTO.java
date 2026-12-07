package com.seulgae.techblog.admin.dto.response;

import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 관리자 목록 한 페이지를 전달한다.
 *
 * @param <T> 항목 형식
 * @param items 페이지의 항목 목록
 * @param page 현재 페이지 번호(0부터)
 * @param size 페이지 크기
 * @param total 전체 항목 수
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record AdminPageResponseDTO<T>(List<T> items, int page, int size, long total) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @param <T> 항목 형식
     * @return 필드 값을 담을 빌더
     */
    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    /**
     * 필드 값을 모아 AdminPageResponseDTO을(를) 생성한다.
     *
     * @param <T> 항목 형식
     * @author seulgae
     * @version 1.0, 관리자 도메인 도입
     * @see AdminPageResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder<T> {

        private List<T> items;
        private int page;
        private int size;
        private long total;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public AdminPageResponseDTO<T> build() {
            return new AdminPageResponseDTO<>(items, page, size, total);
        }
    }
}
