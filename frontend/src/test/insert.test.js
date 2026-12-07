import { describe, expect, it } from "vitest";
import { insertSnippet } from "../editor/insert";
import { codeSnippet, snippetById } from "../editor/snippets";

describe("insertSnippet", () => {
  it("insertSnippet wraps selection in code fence", () => {
    const r = insertSnippet("a\nSELECT 1\nb", 2, 10, codeSnippet("sql"), { block: true });
    expect(r.text).toBe("a\n```sql\nSELECT 1\n```\nb");
    expect(r.cursor).toBe("a\n```sql\nSELECT 1".length);
  });

  it("block snippet inserted mid-line gets surrounding newlines", () => {
    const r = insertSnippet("앞 뒤", 2, 2, "> [!NOTE]\n> ", { block: true });
    expect(r.text).toBe("앞 \n> [!NOTE]\n> \n뒤");
    const inline = insertSnippet("앞", 1, 1, "![설명](URL)");
    expect(inline.text).toBe("앞![설명](URL)");
  });

  it("quote prefixes every selected line", () => {
    const r = insertSnippet("a\nb", 0, 3, snippetById("quote").text, { block: true });
    expect(r.text).toBe("> a\n> b");
  });

  it("puts cursor at $CURSOR without selection", () => {
    const r = insertSnippet("x", 1, 1, snippetById("details").text);
    expect(r.text).toBe("x<details>\n<summary>제목</summary>\n\n\n\n</details>");
    expect(r.cursor).toBe("x<details>\n<summary>제목</summary>\n\n".length);
  });

  it("keeps selected text when snippet has no $SELECTION", () => {
    const r = insertSnippet("abc", 0, 3, "> [!NOTE]\n> ");
    expect(r.text).toBe("abc> [!NOTE]\n> ");
    expect(r.cursor).toBe(r.text.length);
  });
});
