import { describe, expect, it, vi } from "vitest";
import { fireEvent, screen, waitFor } from "@testing-library/react";
import { renderAt } from "./render";
import { categories, mockApi, summary } from "./server";

const detail = (extra = {}) => ({
  ...summary("hello"), bodyMd: "## 첫 장\n\n본문입니다.\n\n## 둘째 장\n\n끝.", authorName: "슬개", canEdit: false,
  prev: { slug: "old", title: "예전 글" }, next: null, ...extra,
});
const base = (me) => ({
  "GET /api/auth/me": () => (me ? { status: 200, body: me } : { status: 401, body: { message: "no" } }),
  "GET /api/categories": categories,
  "GET /api/posts/hello/comments": [],
});

describe("PostPage", () => {
  it("renders the whole body for scrolling, toc, prev link and page title", async () => {
    mockApi({ ...base(null), "GET /api/posts/hello": detail() });
    renderAt("/posts/hello");
    expect(await screen.findByRole("heading", { level: 1, name: "제목 hello" })).toBeInTheDocument();
    expect(screen.getByText("본문입니다.")).toBeInTheDocument();
    expect(screen.getByText("끝.")).toBeInTheDocument();
    expect(screen.getAllByRole("link", { name: "첫 장" }).length).toBeGreaterThan(0);
    expect(screen.getByRole("link", { name: /예전 글/ })).toHaveAttribute("href", "/posts/old");
    expect(screen.queryByRole("link", { name: "수정" })).toBeNull();
    await waitFor(() => expect(document.title).toBe("제목 hello · seulgae.log"));
  });

  it("shows edit for editors", async () => {
    mockApi({ ...base({ id: 1, username: "op", name: "운영자", grade: 2 }), "GET /api/posts/hello": detail({ canEdit: true }) });
    renderAt("/posts/hello");
    expect(await screen.findByRole("link", { name: "수정" })).toHaveAttribute("href", "/write/hello");
  });

  it("redirects the old reader url to the post", async () => {
    mockApi({ ...base(null), "GET /api/posts/hello": detail() });
    renderAt("/posts/hello/read");
    expect(await screen.findByRole("heading", { level: 1, name: "제목 hello" })).toBeInTheDocument();
  });

  it("AI review button copies a prompt with title and body for editors only", async () => {
    const writeText = vi.fn().mockResolvedValue();
    Object.defineProperty(navigator, "clipboard", { value: { writeText }, configurable: true });
    mockApi({ ...base({ id: 1, username: "op", name: "운영자", grade: 2 }), "GET /api/posts/hello": detail({ canEdit: true }) });
    renderAt("/posts/hello");
    fireEvent.click(await screen.findByRole("button", { name: "AI 검토" }));
    expect(await screen.findByRole("button", { name: "복사됨 ✓" })).toBeInTheDocument();
    const prompt = writeText.mock.calls[0][0];
    expect(prompt).toContain("제목: 제목 hello");
    expect(prompt).toContain("## 첫 장");
    expect(prompt).toContain("오탈자");
  });

  it("hides AI review for readers", async () => {
    mockApi({ ...base(null), "GET /api/posts/hello": detail() });
    renderAt("/posts/hello");
    await screen.findByRole("heading", { level: 1, name: "제목 hello" });
    expect(screen.queryByRole("button", { name: "AI 검토" })).toBeNull();
  });
});
