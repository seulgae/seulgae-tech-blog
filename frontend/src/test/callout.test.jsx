import { describe, expect, it } from "vitest";
import { render } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import MarkdownView from "../components/MarkdownView";

const view = (source) => render(<MemoryRouter><MarkdownView source={source} /></MemoryRouter>).container;

describe("callout", () => {
  it("callout renders aside with label", () => {
    const c = view("> [!NOTE]\n> 내용입니다");
    const aside = c.querySelector("aside.callout.callout-note");
    expect(aside).not.toBeNull();
    expect(aside.querySelector(".callout-title")).toHaveTextContent("참고");
    expect(aside).toHaveTextContent("내용입니다");
    expect(aside).not.toHaveTextContent("[!NOTE]");
    expect(c.querySelector("blockquote")).toBeNull();
  });

  it("tip and warning labels, marker only body", () => {
    expect(view("> [!TIP]\n> a").querySelector(".callout-tip .callout-title")).toHaveTextContent("팁");
    const w = view("> [!WARNING]\n> ").querySelector("aside.callout-warning");
    expect(w).toHaveTextContent("주의");
  });

  it("plain blockquote stays blockquote", () => {
    const c = view("> 그냥 인용");
    expect(c.querySelector("blockquote")).not.toBeNull();
    expect(c.querySelector("aside")).toBeNull();
  });

  it("details snippet pattern renders details and summary", () => {
    const c = view("<details>\n<summary>제목</summary>\n\n본문 **강조**\n\n</details>");
    const d = c.querySelector("details");
    expect(d).not.toBeNull();
    expect(d.querySelector("summary")).toHaveTextContent("제목");
    expect(d.querySelector("summary").attributes.length).toBe(0);
    expect(d.querySelector("strong")).toHaveTextContent("강조");
  });

  it("other raw html stays inert", () => {
    const a = view("<details onclick=\"alert(1)\">\n<summary>x</summary>\n\n본문\n\n</details>");
    expect(a.querySelector("details")).toBeNull();
    const b = view("<script>alert(1)</script>");
    expect(b.querySelector("script")).toBeNull();
    const c = view("<details>\n<summary onclick=\"x()\">t</summary>\n\n본문\n\n</details>");
    expect(c.querySelector("details")).toBeNull();
    const d = view("<details>\n<summary>t</summary>\n\n본문");
    expect(d.querySelector("details")).toBeNull();
  });
});
