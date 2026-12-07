package com.seulgae.techblog.importer.service;

/**
 * 본문의 옛 블로그 링크를 새 주소로 바꾼다. 코드 블록·인라인 코드 안은 건드리지 않는다.
 * <pre>
 *   ](/blog/slug...) → ](/posts/slug...)
 *   ](/blog?query)   → ](/?query)
 *   ](/blog)         → ](/)
 * </pre>
 *
 * @author seulgae
 * @version 1.0, importer 를 command/service 로 분리하며 Javadoc 형식 통일
 * @see "None"
 */
public final class LinkRewriter {

    private LinkRewriter() {
    }

    /**
     * 마크다운 본문의 옛 블로그 링크를 새 주소로 바꾼다.
     *
     * @param markdown 마크다운 본문
     * @return 링크를 바꾼 본문
     */
    public static String rewrite(String markdown) {
        StringBuilder out = new StringBuilder(markdown.length());
        boolean inFence = false;
        for (String line : markdown.split("\n", -1)) {
            String trimmed = line.stripLeading();
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                inFence = !inFence;
                out.append(line);
            } else if (inFence) {
                out.append(line);
            } else {
                out.append(rewriteOutsideInlineCode(line));
            }
            out.append('\n');
        }
        out.setLength(out.length() - 1);
        return out.toString();
    }

    /**
     * 한 줄에서 인라인 코드 바깥의 링크만 바꾼다.
     *
     * @param line 한 줄
     * @return 링크를 바꾼 줄
     */
    private static String rewriteOutsideInlineCode(String line) {
        String[] parts = line.split("`", -1);
        for (int i = 0; i < parts.length; i += 2) {
            parts[i] = parts[i]
                    .replace("](/blog/", "](/posts/")
                    .replace("](/blog?", "](/?")
                    .replace("](/blog)", "](/)");
        }
        return String.join("`", parts);
    }
}
