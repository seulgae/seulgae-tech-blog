package com.seulgae.techblog.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

/** 글 API 요청·응답 모양. */
public final class PostDtos {

    private PostDtos() {
    }

    public static final String SLUG_PATTERN = "^[a-z0-9]+(-[a-z0-9]+)*$";

    public record PostRequest(
            @NotBlank @Size(max = 120) @Pattern(regexp = SLUG_PATTERN, message = "영소문자·숫자와 하이픈만 쓸 수 있습니다.") String slug,
            @NotBlank @Size(max = 200) String title,
            @NotNull @Size(max = 500) String summary,
            @NotBlank @Size(max = 40) String categoryId,
            @NotNull @Size(max = 20) List<@NotBlank @Size(max = 40) String> tags,
            @NotBlank String bodyMd) {
    }

    public record PostSummary(String slug, String title, String summary, String categoryId,
                              List<String> tags, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        static PostSummary of(Post post) {
            return new PostSummary(post.getSlug(), post.getTitle(), post.getSummary(), post.getCategoryId(),
                    List.of(post.getTags()), post.getCreatedAt(), post.getUpdatedAt());
        }
    }

    public record PostLink(String slug, String title) {
        static PostLink of(Post post) {
            return new PostLink(post.getSlug(), post.getTitle());
        }
    }

    public record PostDetail(String slug, String title, String summary, String categoryId, List<String> tags,
                             OffsetDateTime createdAt, OffsetDateTime updatedAt, String bodyMd,
                             PostLink prev, PostLink next) {
    }

    public record PostPage(List<PostSummary> items, int page, int size, long total) {
    }
}
