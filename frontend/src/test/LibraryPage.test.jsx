import { beforeEach, describe, expect, it } from "vitest";
import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { renderAt } from "./render";
import { mockApi, summary } from "./server";
import { saveProgress } from "../reader/progress";

const cats = [
  { groupId: "backend", groupLabel: "Backend", subs: [{ id: "java", label: "Java", count: 2 }] },
  { groupId: "infra", groupLabel: "Infra", subs: [{ id: "docker", label: "Docker", count: 1 }] },
];
const items = [summary("a"), summary("b"), summary("c", { categoryId: "docker", title: "도커 입문" })];

function setup() {
  return mockApi({
    "GET /api/auth/me": { status: 401, body: {} },
    "GET /api/categories": cats,
    "GET /api/posts?*": (req) => {
      const q = new URL(req.path, "http://x").searchParams.get("q");
      const filtered = q ? items.filter((i) => i.title.includes(q)) : items;
      return { status: 200, body: { items: filtered, page: 0, size: 50, total: filtered.length } };
    },
  });
}

describe("LibraryPage", () => {
  beforeEach(() => localStorage.clear());

  it("groups books by category group", async () => {
    setup();
    renderAt("/");
    const backend = await screen.findByRole("region", { name: "Backend" });
    expect(within(backend).getByRole("link", { name: "제목 a" })).toBeInTheDocument();
    expect(within(backend).getByRole("link", { name: "제목 b" })).toBeInTheDocument();
    const infra = screen.getByRole("region", { name: "Infra" });
    expect(within(infra).getByRole("link", { name: "도커 입문" })).toBeInTheDocument();
  });

  it("continue-reading shelf shows in-progress books", async () => {
    saveProgress("b", 0.4);
    saveProgress("a", 1);
    setup();
    renderAt("/");
    const shelf = await screen.findByRole("region", { name: "이어 읽기" });
    expect(within(shelf).getByRole("link", { name: "제목 b" })).toBeInTheDocument();
    expect(within(shelf).queryByRole("link", { name: "제목 a" })).toBeNull();
    expect(within(shelf).getByText("40%")).toBeInTheDocument();
  });

  it("search filters shelf", async () => {
    const calls = setup();
    renderAt("/");
    await screen.findByRole("region", { name: "Backend" });
    await userEvent.type(screen.getByRole("searchbox", { name: "책 검색" }), "도커{enter}");
    const result = await screen.findByRole("region", { name: "검색 결과" });
    expect(within(result).getByRole("link", { name: "도커 입문" })).toBeInTheDocument();
    expect(within(result).queryByRole("link", { name: "제목 a" })).toBeNull();
    expect(calls.some((c) => c.path.includes("q=%EB%8F%84%EC%BB%A4"))).toBe(true);
  });
});
