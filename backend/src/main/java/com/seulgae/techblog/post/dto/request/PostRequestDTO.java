package com.seulgae.techblog.post.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 글 작성·수정 요청 본문을 전달한다.
 *
 * @param slug 글 주소(영소문자·숫자와 하이픈)
 * @param title 제목
 * @param summary 요약
 * @param categoryId 카테고리 식별자
 * @param tags 태그 목록
 * @param bodyMd 마크다운 본문
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see "None"
 */
public record PostRequestDTO(
        @NotBlank @Size(max = 120) @Pattern(regexp = SLUG_PATTERN, message = "영소문자·숫자와 하이픈만 쓸 수 있습니다.") String slug,
        @NotBlank @Size(max = 200) String title,
        @NotNull @Size(max = 500) String summary,
        @NotBlank @Size(max = 40) String categoryId,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 40) String> tags,
        @NotBlank String bodyMd) {

    /** 글 주소가 따라야 하는 정규식이다. */
    public static final String SLUG_PATTERN = "^[a-z0-9]+(-[a-z0-9]+)*$";
}
