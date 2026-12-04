import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { categories, mockApi, summary } from "./server";
import { renderAt } from "./render";

describe("홈", () => {
  it("카드를 그리고, 카테고리를 누르면 category 로 다시 조회한다", async () => {
    const calls = mockApi({
      "GET /api/auth/me": () => ({ status: 401 }),
      "GET /api/categories": categories,
      "GET /api/posts?*": { items: [summary("a"), summary("b")], page: 0, size: 20, total: 2 },
    });
    renderAt("/");

    expect(await screen.findByText("제목 a")).toBeInTheDocument();
    expect(screen.getAllByText("2026년 12월 5일")).toHaveLength(2);
    expect(screen.queryByRole("button", { name: /Kafka/ })).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: /Java/ }));
    await waitFor(() => expect(calls.some((c) => c.path.includes("category=java"))).toBe(true));
    expect(screen.getByRole("link", { name: "로그인" })).toBeInTheDocument();
  });

  it("검색어를 넣으면 q 로 조회하고 결과가 없으면 안내한다", async () => {
    const calls = mockApi({
      "GET /api/auth/me": () => ({ status: 401 }),
      "GET /api/categories": categories,
      "GET /api/posts?*": (req) => ({ body: { items: req.path.includes("q=") ? [] : [summary("a")], page: 0, size: 20, total: req.path.includes("q=") ? 0 : 1 } }),
    });
    renderAt("/");
    await screen.findByText("제목 a");

    await userEvent.type(screen.getByRole("searchbox", { name: "글 검색" }), "없는말{enter}");
    expect(await screen.findByText("조건에 맞는 글이 없습니다.")).toBeInTheDocument();
    expect(calls.some((c) => c.path.includes("q=%EC%97%86%EB%8A%94%EB%A7%90"))).toBe(true);
  });
});
