import { beforeEach, describe, expect, it } from "vitest";
import { screen } from "@testing-library/react";
import { renderAt } from "./render";
import { categories, mockApi, summary } from "./server";
import { saveProgress } from "../reader/progress";

const detail = (extra = {}) => ({
  ...summary("a"), bodyMd: "## 시작하며\n본문\n### 세부\n```\n## 코드\n```\n## 마치며\n", prev: null, next: null,
  authorName: "슬개", canEdit: false, ...extra,
});

function setup(extra) {
  mockApi({
    "GET /api/auth/me": { status: 401, body: {} },
    "GET /api/categories": categories,
    "GET /api/posts/a": detail(extra),
  });
}

describe("BookPage", () => {
  beforeEach(() => localStorage.clear());

  it("book page shows toc and continue button with percent", async () => {
    saveProgress("a", 0.37);
    setup();
    renderAt("/posts/a");
    expect(await screen.findByRole("heading", { level: 1, name: "제목 a" })).toBeInTheDocument();
    const toc = screen.getByRole("navigation", { name: "목차" });
    expect(toc).toHaveTextContent("시작하며");
    expect(toc).toHaveTextContent("세부");
    expect(toc).toHaveTextContent("마치며");
    expect(toc).not.toHaveTextContent("코드");
    const go = screen.getByRole("link", { name: "이어 읽기 (37%)" });
    expect(go).toHaveAttribute("href", "/posts/a/read");
    expect(screen.getByText("슬개")).toBeInTheDocument();
    expect(screen.getByRole("list", { name: "태그" })).toHaveTextContent("Java");
  });

  it("start button without progress", async () => {
    setup();
    renderAt("/posts/a");
    expect(await screen.findByRole("link", { name: "읽기 시작" })).toHaveAttribute("href", "/posts/a/read");
  });

  it("edit button only when canEdit", async () => {
    setup({ canEdit: false });
    const { unmount } = renderAt("/posts/a");
    await screen.findByRole("heading", { level: 1 });
    expect(screen.queryByRole("link", { name: "수정" })).toBeNull();
    unmount();
    setup({ canEdit: true });
    renderAt("/posts/a");
    expect(await screen.findByRole("link", { name: "수정" })).toHaveAttribute("href", "/write/a");
  });
});
