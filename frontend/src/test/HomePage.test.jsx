import { describe, expect, it } from "vitest";
import { fireEvent, screen, waitFor } from "@testing-library/react";
import { renderAt } from "./render";
import { categories, mockApi, summary } from "./server";

const anonymous = { "GET /api/auth/me": () => ({ status: 401, body: { message: "no" } }), "GET /api/categories": categories };

describe("HomePage", () => {
  it("shows post cards linking to the post and a more button", async () => {
    const calls = mockApi({
      ...anonymous,
      "GET /api/posts?page=0&size=12": { items: [summary("a"), summary("b")], page: 0, size: 12, total: 3 },
      "GET /api/posts?page=1&size=12": { items: [summary("c")], page: 1, size: 12, total: 3 },
    });
    renderAt("/");
    const link = await screen.findByRole("link", { name: /제목 a/ });
    expect(link).toHaveAttribute("href", "/posts/a");
    expect(document.title).toBe("seulgae.log");
    fireEvent.click(screen.getByRole("button", { name: "더 보기" }));
    expect(await screen.findByRole("link", { name: /제목 c/ })).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("button", { name: "더 보기" })).toBeNull());
    expect(calls.some((c) => c.path === "/api/posts?page=1&size=12")).toBe(true);
  });

  it("filters by category chip", async () => {
    const calls = mockApi({
      ...anonymous,
      "GET /api/posts?page=0&size=12": { items: [summary("a")], page: 0, size: 12, total: 1 },
      "GET /api/posts?category=java&page=0&size=12": { items: [summary("j")], page: 0, size: 12, total: 1 },
    });
    renderAt("/");
    await screen.findByRole("link", { name: /제목 a/ });
    fireEvent.click(screen.getByRole("button", { name: /Java/ }));
    expect(await screen.findByRole("link", { name: /제목 j/ })).toBeInTheDocument();
    expect(calls.some((c) => c.path.startsWith("/api/posts?category=java"))).toBe(true);
  });
});
