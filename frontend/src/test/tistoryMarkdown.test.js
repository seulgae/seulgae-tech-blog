import { describe, expect, it } from "vitest";
import { internalSlugs, toTistoryMarkdown } from "../components/tistoryMarkdown";

const titles = { "part-3": "홈서버 3편", "intro": "홈서버 1편" };

describe("toTistoryMarkdown", () => {
  it("turns internal links into bold titles and keeps external links", () => {
    const md = "[3편](/posts/part-3)에서 이어진다. [문서](https://man.openbsd.org/ssh-keygen)\n\n[전체 목차](/blog/intro) · [이전 글](/posts/part-3)";
    expect(toTistoryMarkdown(md, titles)).toBe(
      "3편(**홈서버 3편**)에서 이어진다. [문서](https://man.openbsd.org/ssh-keygen)\n\n- 전체 목차: **홈서버 1편**\n- 이전 글: **홈서버 3편**\n");
  });

  it("keeps only label when title is unknown", () => {
    expect(toTistoryMarkdown("[모름](/posts/none)", titles)).toBe("모름\n");
  });

  it("converts checklists but leaves code blocks untouched", () => {
    const md = "- [ ] 할 일\n- [x] 끝\n\n```md\n- [ ] 코드 안\n[링크](/posts/part-3)\n```";
    expect(toTistoryMarkdown(md, titles)).toBe("- ☐ 할 일\n- ☑ 끝\n\n```md\n- [ ] 코드 안\n[링크](/posts/part-3)\n```\n");
  });

  it("collects internal slugs outside code", () => {
    expect(internalSlugs("[a](/posts/part-3) [b](/blog/intro)\n```\n[c](/posts/code)\n```")).toEqual(["part-3", "intro"]);
  });
});
