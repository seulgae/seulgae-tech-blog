import { describe, expect, it } from "vitest";
import { screen, waitFor } from "@testing-library/react";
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
});
