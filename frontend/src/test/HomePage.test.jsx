import { describe, expect, it } from "vitest";
import { fireEvent, screen } from "@testing-library/react";
import { renderAt } from "./render";
import { categories, mockApi, summary } from "./server";
import { pageNumbers } from "../components/Pagination";

const anonymous = { "GET /api/auth/me": () => ({ status: 401, body: { message: "no" } }), "GET /api/categories": categories };
const many = (from, n) => Array.from({ length: n }, (_, i) => summary(`p${from + i}`));

describe("HomePage", () => {
  it("lists posts as rows and pages by 10 with page numbers", async () => {
    const calls = mockApi({
      ...anonymous,
      "GET /api/posts?page=0&size=10": { items: many(0, 10), page: 0, size: 10, total: 23 },
      "GET /api/posts?page=1&size=10": { items: many(10, 10), page: 1, size: 10, total: 23 },
    });
    renderAt("/");
    const link = await screen.findByRole("link", { name: /제목 p0/ });
    expect(link).toHaveAttribute("href", "/posts/p0");
    expect(screen.getByText("23")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "1 페이지" })).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("button", { name: "3 페이지" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "2 페이지" }));
    expect(await screen.findByRole("link", { name: /제목 p10/ })).toBeInTheDocument();
    expect(calls.some((c) => c.path === "/api/posts?page=1&size=10")).toBe(true);
  });

  it("hides pagination when 10 or fewer posts", async () => {
    mockApi({ ...anonymous, "GET /api/posts?page=0&size=10": { items: many(0, 10), page: 0, size: 10, total: 10 } });
    renderAt("/");
    await screen.findByRole("link", { name: /제목 p0/ });
    expect(screen.queryByRole("navigation", { name: "페이지" })).toBeNull();
  });

  it("filters by category", async () => {
    const calls = mockApi({
      ...anonymous,
      "GET /api/posts?page=0&size=10": { items: [summary("a")], page: 0, size: 10, total: 1 },
      "GET /api/posts?category=java&page=0&size=10": { items: [summary("j")], page: 0, size: 10, total: 1 },
    });
    renderAt("/");
    await screen.findByRole("link", { name: /제목 a/ });
    fireEvent.click(screen.getByRole("button", { name: /Java/ }));
    expect(await screen.findByRole("link", { name: /제목 j/ })).toBeInTheDocument();
    expect(calls.some((c) => c.path.startsWith("/api/posts?category=java"))).toBe(true);
  });

  it("pageNumbers keeps first, last and neighbours", () => {
    expect(pageNumbers(0, 3)).toEqual([0, 1, 2]);
    expect(pageNumbers(5, 12)).toEqual([0, null, 3, 4, 5, 6, 7, null, 11]);
  });

  it("header search goes to home with q", async () => {
    const calls = mockApi({
      ...anonymous,
      "GET /api/posts?page=0&size=10": { items: [summary("a")], page: 0, size: 10, total: 1 },
      "GET /api/posts?q=kafka&page=0&size=10": { items: [summary("k")], page: 0, size: 10, total: 1 },
    });
    renderAt("/");
    await screen.findByRole("link", { name: /제목 a/ });
    fireEvent.change(screen.getByRole("searchbox", { name: "글 검색" }), { target: { value: "kafka" } });
    fireEvent.click(screen.getByRole("button", { name: "검색" }));
    expect(await screen.findByRole("link", { name: /제목 k/ })).toBeInTheDocument();
    expect(calls.some((c) => c.path.startsWith("/api/posts?q=kafka"))).toBe(true);
  });
});
