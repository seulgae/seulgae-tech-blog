package com.seulgae.techblog.post.service;

import com.seulgae.techblog.post.dto.response.PostDetailResponseDTO;
import com.seulgae.techblog.post.dto.response.PostLinkResponseDTO;
import com.seulgae.techblog.post.dto.response.PostPageResponseDTO;
import com.seulgae.techblog.post.dto.response.PostSummaryResponseDTO;
import com.seulgae.techblog.post.repository.Post;
import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 글 엔티티를 HTTP 응답 DTO로 조립한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostDetailResponseDTO
 */
public final class PostResponseAssembler {

    private PostResponseAssembler() {
    }

    /**
     * 글을 목록 항목 DTO로 바꾼다.
     *
     * @param post 글 엔티티
     * @return 목록 항목 DTO
     */
    public static PostSummaryResponseDTO toSummary(Post post) {
        return PostSummaryResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .summary(post.getSummary())
                .categoryId(post.getCategoryId())
                .tags(List.of(post.getTags()))
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .build();
    }

    /**
     * 글을 이전·다음 이동 링크 DTO로 바꾼다.
     *
     * @param post 글 엔티티
     * @return 링크 DTO
     */
    public static PostLinkResponseDTO toLink(Post post) {
        return PostLinkResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .build();
    }

    /**
     * 글과 이전·다음 링크를 상세 DTO로 조립한다.
     *
     * @param post 글 엔티티
     * @param prev 이전 글 링크(없으면 null)
     * @param next 다음 글 링크(없으면 null)
     * @param authorName 작성자 이름(없으면 빈 문자열)
     * @param canEdit 현재 회원이 수정할 수 있으면 true
     * @return 상세 DTO
     */
    public static PostDetailResponseDTO toDetail(Post post, PostLinkResponseDTO prev, PostLinkResponseDTO next,
                                                 String authorName, boolean canEdit) {
        return PostDetailResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .summary(post.getSummary())
                .categoryId(post.getCategoryId())
                .tags(List.of(post.getTags()))
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .bodyMd(post.getBodyMd())
                .authorName(authorName)
                .canEdit(canEdit)
                .prev(prev)
                .next(next)
                .build();
    }

    /**
     * 글 페이지를 목록 응답 DTO로 조립한다.
     *
     * @param result 조회한 글 페이지
     * @return 목록 응답 DTO
     */
    public static PostPageResponseDTO toPage(Page<Post> result) {
        return PostPageResponseDTO.builder()
                .items(result.map(PostResponseAssembler::toSummary).getContent())
                .page(result.getNumber())
                .size(result.getSize())
                .total(result.getTotalElements())
                .build();
    }
}
