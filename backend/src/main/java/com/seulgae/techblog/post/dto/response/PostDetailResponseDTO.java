package com.seulgae.techblog.post.dto.response;

import java.time.OffsetDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 글 상세와 이전·다음 글 링크를 전달한다.
 *
 * @param slug 글 주소
 * @param title 제목
 * @param summary 요약
 * @param categoryId 카테고리 식별자
 * @param tags 태그 목록
 * @param createdAt 작성 시각
 * @param updatedAt 수정 시각
 * @param bodyMd 마크다운 본문
 * @param prev 이전(더 오래된) 글 링크, 없으면 null
 * @param next 다음(더 최신) 글 링크, 없으면 null
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostLinkResponseDTO
 */
public record PostDetailResponseDTO(String slug, String title, String summary, String categoryId, List<String> tags, OffsetDateTime createdAt, OffsetDateTime updatedAt, String bodyMd, PostLinkResponseDTO prev, PostLinkResponseDTO next) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 PostDetailResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
     * @see PostDetailResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private String slug;
        private String title;
        private String summary;
        private String categoryId;
        private List<String> tags;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
        private String bodyMd;
        private PostLinkResponseDTO prev;
        private PostLinkResponseDTO next;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public PostDetailResponseDTO build() {
            return new PostDetailResponseDTO(slug, title, summary, categoryId, tags, createdAt, updatedAt, bodyMd, prev, next);
        }
    }
}
