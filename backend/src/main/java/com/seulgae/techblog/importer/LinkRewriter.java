package com.seulgae.techblog.importer;

/**
 * 본문의 옛 블로그 링크를 새 주소로 바꿉니다. 코드 블록·인라인 코드 안은 건드리지 않습니다.
 *   ](/blog/slug...) → ](/posts/slug...)
 *   ](/blog?query)   → ](/?query)
 *   ](/blog)         → ](/)
 * @author seulgae
 * @version 1.0, 글 이전 링크 변환
 */
public final class LinkRewriter {

    private LinkRewriter() {
    }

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
