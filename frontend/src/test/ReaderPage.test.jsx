import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { fireEvent, screen } from "@testing-library/react";
import { renderAt } from "./render";
import { mockApi, summary } from "./server";
import { loadProgress } from "../reader/progress";
import { loadSettings, saveSettings } from "../reader/settings";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";

const readerCss = readFileSync(resolve(process.cwd(), "src/styles/reader.css"), "utf8");

// jsdom 에는 PointerEvent 가 없어 좌표·pointerType 이 빠지므로 MouseEvent 로 흉내 냅니다.
if (typeof window.PointerEvent === "undefined") {
  window.PointerEvent = class extends MouseEvent {
    constructor(type, init = {}) { super(type, init); this.pointerType = init.pointerType ?? ""; }
  };
}

const code = "```js\nconsole.log(1);\n```\n";
const detail = (bodyMd, extra = {}) => ({
  ...summary("a"), bodyMd, prev: null, next: null, authorName: "슬개", canEdit: false, ...extra,
});
const setup = (bodyMd, extra) => mockApi({
  "GET /api/auth/me": { status: 401, body: {} },
  "GET /api/posts/a": detail(bodyMd, extra),
});

/** jsdom 은 배치를 계산하지 않으므로 한 쪽 1000px, 본문 4000px(4쪽)로 잽니다. */
function stubLayout() {
  const spies = [
    vi.spyOn(HTMLElement.prototype, "clientWidth", "get").mockReturnValue(1000),
    vi.spyOn(HTMLElement.prototype, "clientHeight", "get").mockReturnValue(800),
    vi.spyOn(HTMLElement.prototype, "scrollWidth", "get").mockReturnValue(4000),
  ];
  return () => spies.forEach((s) => s.mockRestore());
}

describe("PagedView growth", () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => vi.restoreAllMocks());

  it("recounts pages when content after the book grows, keeping the current page", async () => {
    let width = 4000;
    vi.spyOn(HTMLElement.prototype, "clientWidth", "get").mockReturnValue(1000);
    vi.spyOn(HTMLElement.prototype, "clientHeight", "get").mockReturnValue(800);
    vi.spyOn(HTMLElement.prototype, "scrollWidth", "get").mockImplementation(() => width);
    saveSettings({ mode: "paged" });
    mockApi({
      "GET /api/auth/me": { status: 401, body: {} },
      "GET /api/posts/a": detail("본문"),
      "GET /api/posts/a/comments": [],
    });
    const { container } = renderAt("/posts/a/read");
    await screen.findByText("1 / 4");
    fireEvent.keyDown(window, { key: "ArrowRight" });
    expect(screen.getByText("2 / 4")).toBeInTheDocument();
    width = 6000;
    container.querySelector(".paged-end").appendChild(document.createElement("p"));
    expect(await screen.findByText("2 / 6")).toBeInTheDocument();
  });
});

describe("ReaderPage", () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => vi.restoreAllMocks());

  it("defaults to scroll when 3+ code blocks", async () => {
    setup(`# t\n${code}${code}${code}`);
    renderAt("/posts/a/read");
    expect(await screen.findByTestId("reader")).toHaveAttribute("data-mode", "scroll");
  });

  it("remembers chosen mode", async () => {
    setup(`본문\n${code}${code}${code}`);
    const { unmount } = renderAt("/posts/a/read");
    const reader = await screen.findByTestId("reader");
    expect(reader).toHaveAttribute("data-mode", "scroll");
    fireEvent.click(screen.getByRole("button", { name: "페이지 넘김으로 보기" }));
    expect(screen.getByTestId("reader")).toHaveAttribute("data-mode", "paged");
    expect(loadSettings().mode).toBe("paged");
    unmount();
    setup(`본문\n${code}${code}${code}`);
    renderAt("/posts/a/read");
    expect(await screen.findByTestId("reader")).toHaveAttribute("data-mode", "paged");
  });

  it("arrow keys move page and save progress", async () => {
    stubLayout();
    saveSettings({ mode: "paged" });
    setup("## 하나\n본문\n## 둘\n본문");
    renderAt("/posts/a/read");
    expect(await screen.findByText("1 / 4")).toBeInTheDocument();
    fireEvent.keyDown(window, { key: "ArrowRight" });
    expect(screen.getByText("2 / 4")).toBeInTheDocument();
    expect(loadProgress("a").ratio).toBe(0.5);
    fireEvent.keyDown(window, { key: "ArrowRight" });
    fireEvent.keyDown(window, { key: "ArrowLeft" });
    expect(screen.getByText("2 / 4")).toBeInTheDocument();
    expect(screen.getByTestId("paged-columns").style.transform).toBe("translateX(-1000px)");
  });

  it("opening does not save progress", async () => {
    stubLayout();
    saveSettings({ mode: "paged" });
    setup("본문");
    renderAt("/posts/a/read");
    expect(await screen.findByText("1 / 4")).toBeInTheDocument();
    expect(loadProgress("a")).toBeNull();
  });

  it("mode switch does not save ratio 1", async () => {
    stubLayout();
    saveSettings({ mode: "paged" });
    setup("본문");
    renderAt("/posts/a/read");
    await screen.findByText("1 / 4");
    fireEvent.keyDown(window, { key: "ArrowRight" });
    fireEvent.click(screen.getByRole("button", { name: "스크롤로 보기" }));
    fireEvent.click(screen.getByRole("button", { name: "페이지 넘김으로 보기" }));
    expect(loadProgress("a").ratio).toBe(0.5);
  });

  it("swipe turns page only for touch outside code", async () => {
    stubLayout();
    saveSettings({ mode: "paged" });
    setup(`본문
${code}`);
    const { container } = renderAt("/posts/a/read");
    await screen.findByText("1 / 4");
    const viewport = container.querySelector(".paged-viewport");
    const pre = container.querySelector("pre");
    const swipe = (target, pointerType) => {
      fireEvent.pointerDown(target, { clientX: 600, clientY: 300, pointerType });
      fireEvent.pointerUp(target, { clientX: 300, clientY: 300, pointerType });
    };
    swipe(pre, "touch");
    swipe(viewport, "mouse");
    expect(screen.getByText("1 / 4")).toBeInTheDocument();
    swipe(viewport, "touch");
    expect(screen.getByText("2 / 4")).toBeInTheDocument();
  });

  it("theme switch sets data-reader-theme", async () => {
    setup("본문");
    renderAt("/posts/a/read");
    const reader = await screen.findByTestId("reader");
    expect(reader).toHaveAttribute("data-reader-theme", "white");
    fireEvent.click(screen.getByRole("button", { name: "보기 설정" }));
    fireEvent.click(screen.getByRole("radio", { name: "다크" }));
    expect(reader).toHaveAttribute("data-reader-theme", "dark");
    expect(loadSettings().theme).toBe("dark");
  });

  it("long code block is capped and scrollable", async () => {
    saveSettings({ mode: "paged" });
    setup(`본문\n\`\`\`\n${"line\n".repeat(200)}\`\`\`\n`);
    const { container } = renderAt("/posts/a/read");
    await screen.findByTestId("reader");
    const pre = container.querySelector("pre");
    expect(pre.closest(".reader-content")).not.toBeNull();
    const rule = /\.reader-content\s+:is\(pre, table, img, blockquote\)\s*\{([^}]*)\}/.exec(readerCss)?.[1] ?? "";
    expect(rule).toContain("break-inside: avoid");
    expect(rule).toContain("max-height: calc(var(--page-height) - 2rem)");
    expect(rule).toContain("overflow: auto");
  });

  it("print button calls window.print", async () => {
    window.print = vi.fn();
    setup("본문");
    renderAt("/posts/a/read");
    fireEvent.click(await screen.findByRole("button", { name: "인쇄" }));
    expect(window.print).toHaveBeenCalled();
  });

  it("font size buttons change and save setting", async () => {
    setup("본문");
    renderAt("/posts/a/read");
    await screen.findByTestId("reader");
    fireEvent.click(screen.getByRole("button", { name: "보기 설정" }));
    fireEvent.click(screen.getByRole("button", { name: "글자 크게" }));
    expect(loadSettings().fontSize).toBe(18);
    expect(screen.getByTestId("reader").style.getPropertyValue("--reader-font-size")).toBe("18px");
  });

  it("edit link only when canEdit and comment slot exists", async () => {
    setup("본문", { canEdit: true });
    const { container } = renderAt("/posts/a/read");
    expect(await screen.findByRole("link", { name: "수정" })).toHaveAttribute("href", "/write/a");
    expect(container.querySelector('[data-slot="comments"]')).not.toBeNull();
  });
});
