package com.seulgae.techblog.importer;

import java.time.OffsetDateTime;
import java.util.List;

/** md 파일 하나를 읽은 결과. */
public record ParsedPost(String slug, String title, String summary, String categoryId,
                         List<String> tags, OffsetDateTime createdAt, String bodyMd) {
}
