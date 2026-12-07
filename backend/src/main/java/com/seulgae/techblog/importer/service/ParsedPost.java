package com.seulgae.techblog.importer.service;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * md 파일 하나를 읽은 결과이다.
 *
 * @param slug 글 주소(파일명)
 * @param title 제목
 * @param summary 요약
 * @param categoryId 카테고리 식별자
 * @param tags 태그 목록
 * @param createdAt 작성 시각
 * @param bodyMd 마크다운 본문
 * @author seulgae
 * @version 1.0, importer 를 command/service 로 분리하며 Javadoc 형식 통일
 * @see MarkdownPostParser
 */
public record ParsedPost(String slug, String title, String summary, String categoryId,
                         List<String> tags, OffsetDateTime createdAt, String bodyMd) {
}
