import { describe, expect, it } from "vitest";
import { insertSnippet } from "../editor/insert";
import { codeSnippet, snippetById } from "../editor/snippets";

describe("insertSnippet", () => {
  it("insertSnippet wraps selection in code fence", () => {
    const r = insertSnippet("a SELECT 1 b", 2, 10, codeSnippet("sql"));
    expect(r.text).toBe("a ```sql\nSELECT 1\n``` b");
    expect(r.cursor).toBe("a ```sql\nSELECT 1".length);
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
