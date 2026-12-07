import { describe, expect, it } from "vitest";
import { render } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import MarkdownView from "../reader/MarkdownView";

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
});
