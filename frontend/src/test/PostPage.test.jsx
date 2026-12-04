import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { vi } from "vitest";
import { categories, mockApi, summary } from "./server";
import { renderAt } from "./render";

const detail = {
  ...summary("b"),
  bodyMd: "## 첫 장\n\n본문 [다른 글](/posts/a)\n\n```md\n## 코드 속 제목\n```\n\n### 둘째 절\n",
  prev: { slug: "a", title: "제목 a" },
  next: null,
};

describe("글 상세", () => {
  it("본문·목차·이전 글을 그리고 방문자에게는 수정·삭제를 숨긴다", async () => {
    mockApi({ "GET /api/auth/me": () => ({ status: 401 }), "GET /api/posts/b": detail });
    renderAt("/posts/b");

    expect(await screen.findByRole("heading", { level: 1, name: "제목 b" })).toBeInTheDocument();
    const toc = screen.getByRole("navigation", { name: "목차" });
    expect(toc).toHaveTextContent("첫 장");
    expect(toc).toHaveTextContent("둘째 절");
    expect(toc).not.toHaveTextContent("코드 속 제목");
    expect(screen.getByRole("heading", { level: 2, name: "첫 장" })).toHaveAttribute("id", "첫-장");
    expect(screen.getByRole("link", { name: "다른 글" })).toHaveAttribute("href", "/posts/a");
    expect(screen.getByText("이전 포스트")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "삭제" })).not.toBeInTheDocument();
  });

  it("관리자가 삭제를 확인하면 DELETE 를 CSRF 헤더와 함께 보내고 홈으로 간다", async () => {
    document.cookie = "XSRF-TOKEN=token-123";
    vi.spyOn(window, "confirm").mockReturnValue(true);
    const calls = mockApi({
      "GET /api/auth/me": { username: "seulgae" },
      "GET /api/posts/b": detail,
      "DELETE /api/posts/b": () => ({ status: 204 }),
      "GET /api/categories": categories,
      "GET /api/posts?*": { items: [], page: 0, size: 20, total: 0 },
    });
    renderAt("/posts/b");

    await userEvent.click(await screen.findByRole("button", { name: "삭제" }));
    await waitFor(() => expect(calls.find((c) => c.method === "DELETE")).toBeTruthy());
    expect(calls.find((c) => c.method === "DELETE").headers["X-XSRF-TOKEN"]).toBe("token-123");
    expect(await screen.findByText("조건에 맞는 글이 없습니다.")).toBeInTheDocument();
  });

  it("없는 글은 404 화면", async () => {
    mockApi({ "GET /api/auth/me": () => ({ status: 401 }), "GET /api/posts/zzz": () => ({ status: 404, body: { message: "없음" } }) });
    renderAt("/posts/zzz");
    expect(await screen.findByText("404")).toBeInTheDocument();
  });
});
