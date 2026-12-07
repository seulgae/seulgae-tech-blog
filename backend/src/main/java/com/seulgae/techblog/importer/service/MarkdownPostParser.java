package com.seulgae.techblog.importer.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 포트폴리오 블로그 md 파일(frontmatter + 본문)을 글 데이터로 읽는다.
 * frontmatter 는 "key: value" 줄이며 title, date, category 가 필수이다.
 *
 * @author seulgae
 * @version 1.0, importer 를 command/service 로 분리하며 Javadoc 형식 통일
 * @see ParsedPost
 */
public final class MarkdownPostParser {

    private static final Pattern FRONTMATTER = Pattern.compile("\\A---\\r?\\n(.*?)\\r?\\n---(?:\\r?\\n|\\z)", Pattern.DOTALL);
    private static final ZoneOffset KST = ZoneOffset.ofHours(9);

    private MarkdownPostParser() {
    }

    /**
     * md 파일 한 개의 내용을 읽어 글 데이터로 만든다.
     *
     * @param fileName 파일명(확장자 .md 를 뗀 값이 slug)
     * @param raw 파일 전체 내용
     * @return 읽은 글 데이터
     * @throws IllegalArgumentException frontmatter 나 필수 항목이 없을 때
     */
    public static ParsedPost parse(String fileName, String raw) {
        String slug = fileName.replaceFirst("\\.md$", "");
        Matcher matcher = FRONTMATTER.matcher(raw);
        if (!matcher.find()) {
            throw new IllegalArgumentException(fileName + ": frontmatter 가 없습니다.");
        }
        Map<String, String> meta = new HashMap<>();
        for (String line : matcher.group(1).split("\\r?\\n")) {
            int separator = line.indexOf(':');
            if (separator > 0) {
                meta.put(line.substring(0, separator).strip(), line.substring(separator + 1).strip());
            }
        }
        String title = require(meta, "title", fileName);
        String category = require(meta, "category", fileName);
        OffsetDateTime createdAt = meta.containsKey("createdAt")
                ? OffsetDateTime.parse(meta.get("createdAt"))
                : LocalDate.parse(require(meta, "date", fileName)).atStartOfDay().atOffset(KST);
        List<String> tags = meta.getOrDefault("tags", "").isBlank() ? List.of()
                : Arrays.stream(meta.get("tags").split(",")).map(String::strip).filter(t -> !t.isEmpty())
                        .distinct().toList();
        String body = raw.substring(matcher.end()).replace("\r\n", "\n").strip() + "\n";
        return new ParsedPost(slug, title, meta.getOrDefault("summary", ""), category, tags, createdAt, body);
    }

    /**
     * 필수 frontmatter 값을 꺼낸다.
     *
     * @param meta frontmatter 값 모음
     * @param key 항목 이름
     * @param fileName 오류 메시지에 쓸 파일명
     * @return 항목 값
     */
    private static String require(Map<String, String> meta, String key, String fileName) {
        String value = meta.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fileName + ": frontmatter " + key + " 가 없습니다.");
        }
        return value;
    }
}
